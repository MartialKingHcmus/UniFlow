package vn.hcmus.uniflow.feature.project

import android.app.Application
import android.content.ContentValues
import android.net.Uri
import android.provider.MediaStore
import android.os.Bundle
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.google.android.gms.tasks.Task
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.functions.FirebaseFunctions
import com.google.firebase.storage.FirebaseStorage
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.withContext
import kotlinx.coroutines.Dispatchers
import org.json.JSONObject
import org.junit.*
import org.junit.runner.RunWith
import vn.hcmus.uniflow.BuildConfig
import vn.hcmus.uniflow.R
import vn.hcmus.uniflow.core.firebase.FirebaseProjectFiles
import vn.hcmus.uniflow.feature.project.data.FirebaseProjectRepository
import vn.hcmus.uniflow.feature.project.ui.ProjectFilesViewModel
import java.io.File
import java.util.UUID
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/** Opt-in hosted SDK/URI regression. Uses a named app; never signs out the user's Google account or opens UI. */
@RunWith(AndroidJUnit4::class)
@androidx.test.filters.SdkSuppress(minSdkVersion = 29)
class ProjectSupabaseSdkTest {
    private val instrumentation get() = InstrumentationRegistry.getInstrumentation()
    private val application get() = instrumentation.targetContext.applicationContext as Application
    private val resolver get() = application.contentResolver
    private val store = ViewModelStore()
    private val generated = mutableListOf<Uri>()
    private var isolated: FirebaseApp? = null
    private var auth: FirebaseAuth? = null
    private var fixtureUid: String? = null
    private var lastPhase = "setup"
    private var passed = false
    private fun phase(label: String) {
        lastPhase = label
        instrumentation.sendStatus(2, Bundle().apply { putString("stream", "SDK phase: $label\n") })
    }

    private fun document(folder: String, name: String, bytes: ByteArray): Uri {
        val uri = requireNotNull(resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, name)
            put(MediaStore.MediaColumns.MIME_TYPE, "application/pdf")
            put(MediaStore.MediaColumns.RELATIVE_PATH, "Download/$folder")
        }))
        generated += uri
        resolver.openOutputStream(uri)!!.use { it.write(bytes) }
        return uri
    }

    @After fun cleanupDeviceFixture() {
        instrumentation.runOnMainSync { store.clear() }
        generated.forEach { runCatching { resolver.delete(it, null, null) } }
        auth?.signOut()
        isolated?.delete()
        File(application.filesDir, "tv3-hosted-sdk.json").delete()
        fixtureUid?.let { uid -> File(application.filesDir, "tv3-hosted-sdk-result.json").writeText(
            JSONObject().put("uid", uid).put("passed", passed).put("phase", lastPhase).put("at", System.currentTimeMillis()).toString()) }
    }

    @Test(timeout = 360000) fun standaloneProjectsAndFiveMiBPdfUseTheActualAndroidSdk() = runBlocking {
        Assume.assumeTrue(InstrumentationRegistry.getArguments().getString("uniflowHostedSdk") == "true")
        Assert.assertTrue(BuildConfig.USE_SUPABASE_PROJECT_BACKEND && !BuildConfig.USE_FIREBASE_EMULATORS)
        val input = File(application.filesDir, "tv3-hosted-sdk.json")
        Assert.assertTrue("Prepare the private hosted SDK fixture first", input.isFile)
        val fixture = JSONObject(input.readText()); input.delete()
        fixtureUid = fixture.getString("uid")
        Assert.assertEquals(BuildConfig.SUPABASE_URL, fixture.getString("projectUrl"))
        phase("Supabase HTTPS connectivity")
        val preflight = withContext(Dispatchers.IO) {
            val connection = java.net.URL("${BuildConfig.SUPABASE_URL}/functions/v1/project-api/projectCommand")
                .openConnection() as java.net.HttpURLConnection
            try {
                connection.requestMethod = "POST"; connection.doOutput = true
                connection.connectTimeout = 15000; connection.readTimeout = 15000
                connection.setRequestProperty("Content-Type", "application/json")
                connection.outputStream.use { it.write("{\"data\":{}}".toByteArray()) }
                connection.responseCode.also { connection.errorStream?.close() }
            } finally { connection.disconnect() }
        }
        Assert.assertEquals("Supabase must be reachable from the device", 401, preflight)
        phase("initialize isolated Firebase app")
        lateinit var app: FirebaseApp
        instrumentation.runOnMainSync {
            app = FirebaseApp.initializeApp(application, FirebaseApp.getInstance().options, "tv3-sdk-${UUID.randomUUID()}")
        }
        isolated = app
        Assert.assertEquals(app.options.projectId, fixture.getString("firebaseProject"))
        val identity = FirebaseAuth.getInstance(app); auth = identity
        phase("sign in synthetic account")
        withTimeout(90000) { identity.signInWithCustomToken(fixture.getString("customToken")).awaitSdk() }
        val uid = requireNotNull(identity.currentUser).uid
        Assert.assertEquals(fixture.getString("uid"), uid)
        val db = FirebaseFirestore.getInstance(app)
        val functions = FirebaseFunctions.getInstance(app, "us-central1")
        val repository = FirebaseProjectRepository(db, functions)
        val projects = fixture.getJSONArray("projectIds")
        val deadline = fixture.getLong("deadlineAt")
        val requests = fixture.getJSONArray("requestIds")
        for (index in 0..1) {
            phase(if (index == 0) "create project without course or deadline" else "create project without course, with deadline")
            val id = projects.getString(index)
            withTimeout(90000) { repository.command("createProject", id, mapOf("title" to "[TV3 SDK] Standalone ${index + 1}", "description" to "",
                "courseId" to null, "deadlineAt" to if (index == 0) null else deadline, "version" to 0), requests.getString(index)) }
            phase("read project ${index + 1} through Firestore SDK")
            val project = withTimeout(60000) { db.document("projects/$id").get().awaitSdk() }
            Assert.assertNull(project.get("courseId"))
            if (index == 0) Assert.assertNull(project.get("deadlineAt"))
            else Assert.assertEquals(deadline, project.getTimestamp("deadlineAt")!!.toDate().time)
        }
        val pid = projects.getString(1)
        val files = FirebaseProjectFiles(pid, uid, db, functions, FirebaseStorage.getInstance(app), identity,
            "${BuildConfig.SUPABASE_URL}/functions/v1/project-api/projectFileDownload", application.cacheDir,
            "${BuildConfig.SUPABASE_URL}/functions/v1/project-api/projectFileUpload")
        lateinit var vm: ProjectFilesViewModel
        instrumentation.runOnMainSync {
            vm = ViewModelProvider(store, object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST") override fun <T : androidx.lifecycle.ViewModel> create(modelClass: Class<T>): T =
                    ProjectFilesViewModel(application, uid, files) { identity.currentUser?.uid } as T
            })[ProjectFilesViewModel::class.java]
        }
        // Synthetic transfer fixture; no user's document content is read.
        val bytes = ByteArray(5 * 1024 * 1024) { 32 }
        "%PDF-1.4\n% UniFlow synthetic SDK transfer fixture\n".toByteArray().copyInto(bytes)
        "\n%%EOF\n".toByteArray().copyInto(bytes, bytes.size - 7)
        val folder = "UniFlow-sdk-${UUID.randomUUID()}"
        val source = document(folder, "2026.findings-acl.1147.pdf", bytes)
        phase("URI capture and five-MiB PDF upload")
        instrumentation.runOnMainSync { vm.upload(source) }
        withTimeout(240000) { vm.state.first { !it.busy } }
        Assert.assertNull("Five-MiB PDF upload must pass through URI capture and callable SDK", vm.state.value.error)
        Assert.assertEquals(R.string.p1_file_ready, vm.state.value.message)
        val ready = withTimeout(60000) { vm.state.first { state -> state.documents.any { it.status == "READY" } } }
        val saved = ready.documents.single { it.status == "READY" }
        Assert.assertEquals("2026.findings-acl.1147.pdf", saved.fileName)
        Assert.assertEquals(bytes.size.toLong(), saved.sizeBytes)
        val destination = document(folder, "download.pdf", byteArrayOf())
        phase("private download and byte comparison")
        instrumentation.runOnMainSync { vm.download(saved.id, destination) }
        withTimeout(180000) { vm.state.first { !it.busy } }
        Assert.assertNull("Private Android download must pass size/hash verification", vm.state.value.error)
        Assert.assertArrayEquals(bytes, resolver.openInputStream(destination)!!.use { it.readBytes() })
        phase("delete fixture file")
        instrumentation.runOnMainSync { vm.delete(saved) }
        withTimeout(60000) { vm.state.first { !it.busy && it.documents.isEmpty() } }
        Assert.assertNull(vm.state.value.error)
        passed = true
    }
}

private suspend fun <T> Task<T>.awaitSdk(): T = suspendCancellableCoroutine { continuation ->
    val direct = java.util.concurrent.Executor { it.run() }
    addOnSuccessListener(direct) { if (continuation.isActive) continuation.resume(it) }
    addOnFailureListener(direct) { if (continuation.isActive) continuation.resumeWithException(it) }
    addOnCanceledListener(direct) { continuation.cancel() }
}
