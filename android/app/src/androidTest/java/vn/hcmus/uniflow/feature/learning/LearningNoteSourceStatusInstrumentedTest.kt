package vn.hcmus.uniflow.feature.learning

import android.graphics.Bitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.ComposeTimeoutException
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.printToString
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import java.net.HttpURLConnection
import java.net.URL
import java.util.UUID
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import vn.hcmus.uniflow.BuildConfig
import vn.hcmus.uniflow.core.designsystem.theme.UniFlowTheme
import vn.hcmus.uniflow.core.firebase.FirebaseServices
import vn.hcmus.uniflow.feature.learning.data.datasource.remote.awaitLearning
import vn.hcmus.uniflow.feature.learning.data.repository.FirestoreSourceNotesRepository
import vn.hcmus.uniflow.feature.learning.domain.model.NoteSource
import vn.hcmus.uniflow.feature.learning.domain.model.NoteSourceStatus
import vn.hcmus.uniflow.feature.learning.ui.screen.SourceNotesScreen

@RunWith(AndroidJUnit4::class)
class LearningNoteSourceStatusInstrumentedTest {
    @get:Rule
    val ui = createComposeRule()

    // Exercise real Auth, Rules and snapshot listeners with disposable emulator-only
    // server metadata; this mounts the real SourceNotesScreen in the standard Compose
    // test Activity. It does not claim MainActivity navigation or Storage acceptance.
    @Test
    fun noteKeepsAnchorAndWarnsOnNewVersionAndDeletedSource() = runBlocking {
        withTimeout(180_000) {
            check(FirebaseServices.usesEmulator && FirebaseServices.projectId == "demo-uniflow")
            val auth = FirebaseServices.auth
            val db = FirebaseServices.firestore
            auth.signOut()
            val user = checkNotNull(auth.createUserWithEmailAndPassword(
                "${UUID.randomUUID()}@example.test", UUID.randomUUID().toString(),
            ).awaitLearning().user)
            val uid = user.uid
            val courseId = "source-status-demo"
            val docId = "source-status-pdf"
            val docPath = "users/$uid/documents/$docId"
            val source = NoteSource(docId, "v1", 2)
            val owner = db.collection("users").document(uid)
            try {
                owner.collection("semesters").document("s1").set(mapOf("label" to "Học kỳ 1")).awaitLearning()
                owner.collection("courses").document(courseId).set(mapOf(
                    "courseCode" to "CS101", "courseName" to "Ghi chú nguồn demo", "semesterId" to "s1",
                )).awaitLearning()
                fun docFields(status: String, current: String?) = mapOf(
                    "ownerUid" to string(uid), "provider" to string("SUPABASE"), "courseId" to string(courseId),
                    "fileName" to string("lecture.pdf"), "mimeType" to string("application/pdf"),
                    "sizeBytes" to JSONObject().put("integerValue", "1234"),
                    "status" to string(status),
                    "currentVersionId" to if (current == null) JSONObject().put("nullValue", JSONObject.NULL) else string(current),
                )
                writeFixture(docPath, docFields("READY", "v1"))
                writeFixture("$docPath/versions/v1", mapOf(
                    "ownerUid" to string(uid), "provider" to string("SUPABASE"),
                    "status" to string("READY"), "mimeType" to string("application/pdf"),
                ))
                val repository = FirestoreSourceNotesRepository(db, uid) { auth.currentUser?.uid }
                repository.create(courseId, source, "Đồ thị liên thông", "Ghi chú luôn giữ nguồn v1.").getOrThrow()
                suspend fun assertSource(status: NoteSourceStatus) {
                    val saved = repository.observe(courseId).first {
                        it.getOrNull()?.singleOrNull()?.sourceStatus == status
                    }.getOrThrow().single()
                    assertEquals(source, saved.source)
                    assertEquals("Ghi chú luôn giữ nguồn v1.", saved.body)
                }
                assertSource(NoteSourceStatus.CURRENT)

                var openedSource: NoteSource? = null
                ui.setContent {
                    UniFlowTheme(darkTheme = false) {
                        SourceNotesScreen(
                            repository = repository, courseId = courseId, source = null,
                            onBack = {}, onOpenSource = { openedSource = it },
                        )
                    }
                }
                val link = "Mở nguồn · v1 · Trang 2"
                awaitText(link)
                ui.onNodeWithText(link).assertIsEnabled()

                // Cache-only snapshots cannot report a confirmed deletion.
                db.disableNetwork().awaitLearning()
                awaitText("Chưa xác minh được nguồn tài liệu.")
                ui.onNodeWithText(link).assertIsEnabled()
                db.enableNetwork().awaitLearning()
                assertSource(NoteSourceStatus.CURRENT)

                writeFixture("$docPath/versions/v2", mapOf(
                    "ownerUid" to string(uid), "provider" to string("SUPABASE"),
                    "status" to string("READY"), "mimeType" to string("application/pdf"),
                ))
                writeFixture(docPath, docFields("READY", "v2"))
                assertSource(NoteSourceStatus.NEWER_VERSION)
                awaitText("Có phiên bản mới. Ghi chú vẫn mở v1.")
                ui.onNodeWithText(link).assertIsEnabled()
                capture("tv2-source-note-newer-version.png")
                ui.onNodeWithText(link).performClick()
                ui.runOnIdle { assertEquals(source, openedSource) }

                writeFixture(docPath, docFields("DELETING", "v2"))
                awaitText("Nguồn tài liệu đang được xóa. Ghi chú vẫn được lưu.")
                ui.onNodeWithText(link).assertIsNotEnabled()
                writeFixture(docPath, docFields("DELETED", null))
                assertSource(NoteSourceStatus.DELETED)
                awaitText("Nguồn tài liệu đã bị xóa. Ghi chú vẫn được lưu.")
                awaitText("Ghi chú luôn giữ nguồn v1.")
                ui.onNodeWithText(link).assertIsNotEnabled()
                capture("tv2-source-note-deleted-source.png")
                auth.signOut()
                auth.createUserWithEmailAndPassword("${UUID.randomUUID()}@example.test", UUID.randomUUID().toString()).awaitLearning()
                assertTrue(repository.observe(courseId).first().isFailure)
            } finally {
                db.enableNetwork().awaitLearning()
                auth.signOut()
            }
        }
    }

    private fun string(value: String) = JSONObject().put("stringValue", value)

    // This admin credential is an emulator-only convention. Never use this client
    // for production writes; the host/project are fixed to disposable local targets.
    private fun writeFixture(path: String, fields: Map<String, JSONObject>) {
        check(FirebaseServices.usesEmulator && FirebaseServices.projectId == "demo-uniflow")
        val host = BuildConfig.FIREBASE_EMULATOR_HOST
        check(host in setOf("127.0.0.1", "10.0.2.2"))
        val root = "projects/demo-uniflow/databases/(default)/documents"
        val connection = URL("http://$host:8080/v1/$root:commit")
            .openConnection() as HttpURLConnection
        try {
            connection.requestMethod = "POST"
            connection.instanceFollowRedirects = false
            connection.connectTimeout = 10_000
            connection.readTimeout = 10_000
            connection.setRequestProperty("Authorization", "Bearer owner")
            connection.setRequestProperty("Content-Type", "application/json")
            connection.doOutput = true
            connection.outputStream.use {
                val update = JSONObject().put("name", "$root/$path").put("fields", JSONObject(fields))
                val writes = org.json.JSONArray().put(JSONObject().put("update", update))
                it.write(JSONObject().put("writes", writes).toString().toByteArray(Charsets.UTF_8))
            }
            assertEquals("Write emulator-only source metadata", 200, connection.responseCode)
        } finally {
            connection.disconnect()
        }
    }

    private fun awaitText(text: String) {
        try {
            ui.waitUntil(timeoutMillis = 30_000) { ui.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty() }
        } catch (timeout: ComposeTimeoutException) {
            val screen = runCatching { ui.onRoot(useUnmergedTree = true).printToString(maxDepth = 5) }
                .getOrDefault("No active Compose test screen")
            throw AssertionError("Expected text: " + text + ". Screen state:\n" + screen, timeout)
        }
    }

    private fun capture(name: String) {
        if (InstrumentationRegistry.getArguments().getString("captureEvidence") != "true") return
        ui.waitForIdle()
        val bitmap = ui.onRoot().captureToImage().asAndroidBitmap()
        try {
            val context = InstrumentationRegistry.getInstrumentation().targetContext
            context.openFileOutput(name, 0).use { check(bitmap.compress(Bitmap.CompressFormat.PNG, 100, it)) }
        } finally {
            bitmap.recycle()
        }
    }
}
