package vn.hcmus.uniflow.feature.project

import android.app.Application
import android.content.ContentValues
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.runBlocking
import org.junit.*
import org.junit.runner.RunWith
import vn.hcmus.uniflow.R
import vn.hcmus.uniflow.core.firebase.FirebaseServices
import vn.hcmus.uniflow.feature.project.data.FirebaseProjectRepository
import vn.hcmus.uniflow.feature.project.ui.ProjectFilesViewModel
import java.util.UUID

/** Actual Android URI input and SDK upload, private download and delete; AVD only. */
@RunWith(AndroidJUnit4::class)
@androidx.test.filters.SdkSuppress(minSdkVersion = 29)
class ProjectFilesSdkTest {
    private val instrumentation get() = InstrumentationRegistry.getInstrumentation()
    private val application get() = instrumentation.targetContext.applicationContext as Application
    private val resolver get() = application.contentResolver
    private val store = ViewModelStore()
    private val generated = mutableListOf<Uri>()
    private fun file(name: String, bytes: ByteArray): Uri {
        val uri = requireNotNull(resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, name)
            put(MediaStore.MediaColumns.MIME_TYPE, "application/pdf")
            put(MediaStore.MediaColumns.RELATIVE_PATH, "Download/UniFlow-test")
        }))
        generated += uri
        resolver.openOutputStream(uri)!!.use { it.write(bytes) }
        return uri
    }
    private fun waitUntil(predicate: () -> Boolean) {
        val end = System.nanoTime() + 60_000_000_000L
        while (!predicate() && System.nanoTime() < end) Thread.sleep(50)
        Assert.assertTrue("File transfer did not reach expected state", predicate())
    }
    @After fun cleanup() {
        instrumentation.runOnMainSync { store.clear() }
        generated.forEach { runCatching { resolver.delete(it, null, null) } }
    }
    @Test fun androidUriUploadDownloadAndDeleteUseTheRealLocalServices() {
        Assume.assumeTrue(Build.HARDWARE.contains("ranchu") || Build.HARDWARE.contains("goldfish"))
        Assert.assertTrue(FirebaseServices.usesEmulator)
        val auth = FirebaseServices.authRepository
        runBlocking { auth.signUp("file-sdk-${UUID.randomUUID()}@example.test", "Local-test-123!") }
        val uid = requireNotNull(auth.currentUid()); val projectId = UUID.randomUUID().toString()
        runBlocking { FirebaseProjectRepository(FirebaseServices.firestore, FirebaseServices.functions)
            .command("createProject", projectId, mapOf("title" to "File SDK test", "description" to "Synthetic local fixture"), UUID.randomUUID().toString()) }
        lateinit var vm: ProjectFilesViewModel
        instrumentation.runOnMainSync {
            vm = ViewModelProvider(store, object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST") override fun <T : androidx.lifecycle.ViewModel> create(modelClass: Class<T>): T =
                    ProjectFilesViewModel(application, uid, FirebaseServices.projectFiles(projectId, uid)) as T
            })[ProjectFilesViewModel::class.java]
        }
        val bytes = "%PDF-1.4\nAndroid SDK synthetic fixture".toByteArray()
        val source = file("sdk-${UUID.randomUUID()}.pdf", bytes)
        instrumentation.runOnMainSync { vm.upload(source) }
        waitUntil { !vm.state.value.busy }
        Assert.assertNull(vm.state.value.error)
        Assert.assertEquals(R.string.p1_file_ready, vm.state.value.message)
        waitUntil { vm.state.value.documents.any { it.status == "READY" } }
        val document = vm.state.value.documents.single()
        Assert.assertEquals(bytes.size.toLong(), document.sizeBytes)
        val destination = file("download-${UUID.randomUUID()}.pdf", byteArrayOf())
        instrumentation.runOnMainSync { vm.download(document.id, destination) }
        waitUntil { !vm.state.value.busy }
        Assert.assertNull(vm.state.value.error)
        Assert.assertArrayEquals(bytes, resolver.openInputStream(destination)!!.use { it.readBytes() })
        instrumentation.runOnMainSync { vm.delete(document) }
        waitUntil { !vm.state.value.busy && vm.state.value.documents.isEmpty() }
        Assert.assertNull(vm.state.value.error)
        val invalid = file("empty-${UUID.randomUUID()}.pdf", byteArrayOf())
        instrumentation.runOnMainSync { vm.upload(invalid) }
        waitUntil { !vm.state.value.busy }
        Assert.assertEquals(R.string.p1_file_invalid, vm.state.value.error)
        Assert.assertTrue(vm.state.value.documents.isEmpty())
    }
}
