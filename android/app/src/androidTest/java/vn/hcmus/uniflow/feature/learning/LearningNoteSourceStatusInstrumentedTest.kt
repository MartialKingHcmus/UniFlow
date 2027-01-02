package vn.hcmus.uniflow.feature.learning

import android.graphics.Bitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.ComposeTimeoutException
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextReplacement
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
import vn.hcmus.uniflow.feature.learning.domain.model.NoteUnderstanding
import vn.hcmus.uniflow.feature.learning.domain.model.SourceNote
import vn.hcmus.uniflow.feature.learning.domain.model.SourceNoteConflictException
import vn.hcmus.uniflow.feature.learning.domain.model.SourceNoteDraft
import vn.hcmus.uniflow.feature.learning.domain.model.visibleSourceNotes
import vn.hcmus.uniflow.feature.learning.ui.screen.SourceNotesScreen

@RunWith(AndroidJUnit4::class)
class LearningNoteSourceStatusInstrumentedTest {
    @get:Rule
    val ui = createComposeRule()

    // Exercise real Auth, Rules and snapshot listeners with disposable emulator-only
    // server metadata; this mounts the real SourceNotesScreen in the standard Compose
    // test Activity. It does not claim MainActivity navigation or Storage acceptance.
    @Test
    fun completesPinnedNoteWorkflowWithQueueOfflineEditAndSourceWarnings() = runBlocking {
        withTimeout(240_000) {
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
                fun versionFields() = mapOf(
                    "ownerUid" to string(uid), "provider" to string("SUPABASE"),
                    "status" to string("READY"), "mimeType" to string("application/pdf"),
                )
                writeFixture(docPath, docFields("READY", "v1"))
                writeFixture("$docPath/versions/v1", versionFields())
                val repository = FirestoreSourceNotesRepository(db, uid) { auth.currentUser?.uid }
                suspend fun awaitNotes(predicate: (List<SourceNote>) -> Boolean): List<SourceNote> =
                    repository.observe(courseId).first { it.getOrNull()?.let(predicate) == true }.getOrThrow()
                suspend fun awaitNote(id: String, predicate: (SourceNote) -> Boolean): SourceNote =
                    awaitNotes { rows -> rows.any { it.id == id && predicate(it) } }.first { it.id == id }

                var openedSource: NoteSource? = null
                val restoration = StateRestorationTester(ui)
                restoration.setContent {
                    UniFlowTheme(darkTheme = false) {
                        SourceNotesScreen(repository, courseId, source, onBack = {}, onOpenSource = { openedSource = it })
                    }
                }

                // Create through the actual editor, not a seeded note; the anchor is immutable.
                replaceText("source-note-title", "Đồ thị liên thông")
                replaceText("source-note-topic", "Đồ thị")
                replaceText("source-note-body", "Ghi chú luôn giữ nguồn v1.")
                clickStatus("source-note-status-REVIEW_NEEDED")
                restoration.emulateSavedInstanceStateRestore()
                reveal("source-note-title")
                ui.onNodeWithTag("source-note-title").assertTextContains("Đồ thị liên thông")
                reveal("source-note-topic")
                ui.onNodeWithTag("source-note-topic").assertTextContains("Đồ thị")
                reveal("source-note-body")
                ui.onNodeWithTag("source-note-body").assertTextContains("Ghi chú luôn giữ nguồn v1.")
                reveal("source-note-status-options")
                ui.onNodeWithTag("source-note-status-REVIEW_NEEDED").assertIsSelected()
                clickStatus("source-note-status-UNRESOLVED")
                top()
                capture("tv2-source-note-editor.png")
                click("source-note-save")
                val created = awaitNotes { it.any { note -> note.title == "Đồ thị liên thông" && !note.pendingSync } }
                    .single { it.title == "Đồ thị liên thông" }
                assertEquals(source, created.source)
                assertEquals(1L, created.version)
                assertEquals("Đồ thị", created.topic)
                assertEquals(NoteUnderstanding.UNRESOLVED, created.understanding)
                // Stable draft ID replay must not duplicate a committed note.
                repository.create(courseId, source, created.toDraft(), created.id).getOrThrow()
                assertEquals(1, awaitNotes { it.any { note -> note.id == created.id } }.size)
                top()
                awaitText("Đã lưu ghi chú.")

                repository.create(courseId, NoteSource(docId, "v1", 1),
                    SourceNoteDraft("Xem lại cây", "Ôn định nghĩa cây.", "Cây", NoteUnderstanding.REVIEW_NEEDED), "review-note").getOrThrow()
                repository.create(courseId, NoteSource(docId, "v1", 1),
                    SourceNoteDraft("Đã rõ bài", "Đã nắm khái niệm.", "Ôn tập", NoteUnderstanding.CLARIFIED), "clarified-note").getOrThrow()
                val all = awaitNotes { it.size == 3 && it.none(SourceNote::pendingSync) }
                assertEquals(listOf(created.id, "review-note"), visibleSourceNotes(all, true, null).map { it.id })

                click("source-note-filter-queue")
                awaitText("Xem lại cây")
                top()
                capture("tv2-source-note-clarification-queue.png")
                topicFilter("source-note-filter-topic-Cây")
                awaitText("Xem lại cây")
                ui.onNodeWithText("Đồ thị liên thông").assertDoesNotExist()
                topicFilter("source-note-filter-topic-Đồ thị")
                awaitText("Đồ thị liên thông")
                ui.onNodeWithText("Xem lại cây").assertDoesNotExist()

                // Offline editing queues the same optimistic mutation. The UI must not
                // advertise success or accept a second save while acknowledgement is pending.
                click("source-note-edit-${created.id}")
                replaceText("source-note-body", "Ghi chú đã sửa khi mất mạng.")
                clickStatus("source-note-status-CLARIFIED")
                db.disableNetwork().awaitLearning()
                top()
                awaitText("Đang dùng dữ liệu lưu trên máy. Thao tác lưu sẽ chờ kết nối; xóa cần mạng.")
                click("source-note-save")
                awaitNote(created.id) { it.pendingSync && it.version == 2L }
                reveal("source-note-save")
                ui.onNodeWithTag("source-note-save").assertIsNotEnabled()
                top()
                capture("tv2-source-note-offline-pending.png")
                db.enableNetwork().awaitLearning()
                val edited = awaitNote(created.id) { it.version == 2L && !it.pendingSync }
                assertEquals(source, edited.source)
                assertEquals(NoteUnderstanding.CLARIFIED, edited.understanding)
                assertEquals("Ghi chú đã sửa khi mất mạng.", edited.body)
                top()
                awaitText("Đã lưu ghi chú.")
                awaitText("Không có ghi chú phù hợp.")

                click("source-note-filter-all")
                awaitText("Đồ thị liên thông")
                val stale = repository.update(created.id, 1L, SourceNoteDraft("Bản ghi cũ", "Không được ghi đè"))
                assertTrue(stale.exceptionOrNull() is SourceNoteConflictException)
                assertEquals(edited.body, awaitNote(created.id) { !it.pendingSync }.body)

                // Concurrent revision while the editor is open keeps the typed draft.
                click("source-note-edit-${created.id}")
                replaceText("source-note-body", "Bản nháp chưa gửi.")
                repository.update(created.id, 2L, edited.toDraft().copy(body = "Nội dung từ thiết bị khác.")).getOrThrow()
                val remote = awaitNote(created.id) { it.version == 3L && !it.pendingSync }
                ui.waitForIdle()
                reveal("source-note-reload")
                awaitText("Có bản ghi mới hơn. Nội dung đang chỉnh vẫn được giữ.")
                reveal("source-note-body")
                ui.onNodeWithTag("source-note-body").assertTextContains("Bản nháp chưa gửi.")
                reveal("source-note-save")
                ui.onNodeWithTag("source-note-save").assertIsNotEnabled()
                click("source-note-reload")
                ui.onNodeWithTag("source-note-discard-confirm").performClick()
                reveal("source-note-body")
                ui.onNodeWithTag("source-note-body").assertTextContains(remote.body)
                ui.onNodeWithText("Đóng form").performScrollTo().performClick()
                ui.onNodeWithTag("source-note-discard-confirm").performClick()

                // A stale delete cannot silently remove a newer note.
                assertTrue(repository.delete(created.id, 2L).isFailure)
                assertEquals(3L, awaitNote(created.id) { !it.pendingSync }.version)

                // Source state updates retain the note and exact anchor.
                db.disableNetwork().awaitLearning()
                awaitNote(created.id) { it.sourceStatus == NoteSourceStatus.UNKNOWN }
                awaitText("Chưa xác minh được nguồn tài liệu.")
                reveal("source-note-open-${created.id}")
                ui.onNodeWithTag("source-note-open-${created.id}").assertIsEnabled()
                db.enableNetwork().awaitLearning()
                awaitNote(created.id) { it.sourceStatus == NoteSourceStatus.CURRENT }
                writeFixture("$docPath/versions/v2", versionFields())
                writeFixture(docPath, docFields("READY", "v2"))
                val pinned = awaitNote(created.id) { it.sourceStatus == NoteSourceStatus.NEWER_VERSION }
                assertEquals(source, pinned.source)
                awaitText("Có phiên bản mới (v2). Ghi chú vẫn mở v1.")
                reveal("source-note-open-${created.id}")
                ui.onNodeWithTag("source-note-open-${created.id}").assertIsEnabled()
                capture("tv2-source-note-newer-version.png")
                click("source-note-open-${created.id}")
                ui.runOnIdle { assertEquals(source, openedSource) }

                writeFixture(docPath, docFields("DELETING", "v2"))
                awaitText("Nguồn tài liệu đang được xóa. Ghi chú vẫn được lưu.")
                reveal("source-note-open-${created.id}")
                ui.onNodeWithTag("source-note-open-${created.id}").assertIsNotEnabled()
                writeFixture(docPath, docFields("DELETED", null))
                val deletedSource = awaitNote(created.id) { it.sourceStatus == NoteSourceStatus.DELETED }
                assertEquals(source, deletedSource.source)
                assertEquals(remote.body, deletedSource.body)
                awaitText("Nguồn tài liệu đã bị xóa. Ghi chú vẫn được lưu.")
                reveal("source-note-open-${created.id}")
                ui.onNodeWithTag("source-note-open-${created.id}").assertIsNotEnabled()
                capture("tv2-source-note-deleted-source.png")

                click("source-note-delete-${created.id}")
                ui.onNodeWithText("Xóa ghi chú", useUnmergedTree = false).performClick()
                awaitNotes { rows -> rows.none { it.id == created.id } && rows.size == 2 }
                assertEquals("DELETED", db.document(docPath).get().awaitLearning().getString("status"))
                auth.signOut()
                auth.createUserWithEmailAndPassword("${UUID.randomUUID()}@example.test", UUID.randomUUID().toString()).awaitLearning()
                assertTrue(repository.observe(courseId).first().isFailure)
                assertTrue(repository.update(created.id, 3L, remote.toDraft()).isFailure)
            } finally {
                db.enableNetwork().awaitLearning()
                auth.signOut()
            }
        }
    }

    private fun top() = ui.onNodeWithTag("source-note-list").performScrollToIndex(0)

    private fun reveal(tag: String) {
        ui.onNodeWithTag("source-note-list").performScrollToNode(hasTestTag(tag))
        ui.onNodeWithTag(tag).performScrollTo()
    }

    private fun replaceText(tag: String, value: String) {
        reveal(tag)
        ui.onNodeWithTag(tag).performTextReplacement(value)
    }

    private fun click(tag: String) {
        reveal(tag)
        ui.onNodeWithTag(tag).performClick()
    }

    private fun clickStatus(tag: String) {
        reveal("source-note-status-options")
        ui.onNodeWithTag("source-note-status-options").performScrollToNode(hasTestTag(tag))
        ui.onNodeWithTag(tag).performClick()
    }

    private fun topicFilter(tag: String) {
        top()
        ui.onNodeWithTag("source-note-topic-filters").performScrollToNode(hasTestTag(tag))
        ui.onNodeWithTag(tag).performClick()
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
