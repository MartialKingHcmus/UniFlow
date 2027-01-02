package vn.hcmus.uniflow.feature.learning

import android.graphics.Bitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.ComposeTimeoutException
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.printToString
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import java.io.File
import java.security.MessageDigest
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import vn.hcmus.uniflow.BuildConfig
import vn.hcmus.uniflow.MainActivity
import vn.hcmus.uniflow.core.auth.SessionState
import vn.hcmus.uniflow.core.firebase.FirebaseServices
import vn.hcmus.uniflow.feature.learning.data.datasource.remote.HttpLearningFilesApi
import vn.hcmus.uniflow.feature.learning.data.datasource.remote.awaitLearning
import vn.hcmus.uniflow.feature.learning.data.repository.FirestoreLearningDocumentRepository
import vn.hcmus.uniflow.feature.learning.data.repository.FirestoreSourceNotesRepository
import vn.hcmus.uniflow.feature.learning.domain.model.NoteSource

/**
 * Run only via learning-clients.integration.mjs with the same disposable owner and
 * document ID from the Chromium upload. The runner replaces v1 through File API
 * between these two real MainActivity tests; no synthetic document metadata.
 */
@RunWith(AndroidJUnit4::class)
class LearningCrossClientPdfInstrumentedTest {
    @get:Rule
    val ui = createEmptyComposeRule()

    private val args get() = InstrumentationRegistry.getArguments()
    private val context get() = InstrumentationRegistry.getInstrumentation().targetContext
    private val auth get() = FirebaseServices.auth
    private val db get() = FirebaseServices.firestore
    private val courseId = "algorithms"
    private val noteTitle = "Ghi chú từ PDF tải trên web"
    private val noteBody = "Giữ nội dung và đúng trang 2 của v1."

    @Test
    fun createsPinnedNoteFromBrowserPdf() = runBlocking {
        withTimeout(180_000) {
            requireLocalRun()
            val docId = argument("pdfDocumentId")
            val uid = signIn("A")
            try {
                val metadata = FirestoreLearningDocumentRepository(db, uid) { auth.currentUser?.uid }
                val notes = FirestoreSourceNotesRepository(db, uid) { auth.currentUser?.uid }
                val document = metadata.get(docId).getOrThrow()
                assertEquals("cross-client-pinned-v1.pdf", document.fileName)
                assertEquals("v1", document.sourceVersionId)
                ActivityScenario.launch(MainActivity::class.java).use {
                    openLibrary()
                    tapText(document.fileName)
                    awaitText("Trang 1/8")
                    awaitPage(1)
                    ui.onNode(hasSetTextAction()).performTextReplacement("2")
                    tapText("Đi")
                    awaitText("Trang 2/8")
                    awaitPage(2)
                    assertCachedPdf(uid, docId, "v1", argument("pdfShaV1"))
                    capture("tv2-cross-client-android-reader.png")

                    tapText("Ghi chú")
                    awaitText("Phiên bản v1 · Trang 2")
                    replaceNoteText("source-note-title", noteTitle)
                    replaceNoteText("source-note-topic", "Đồ thị")
                    replaceNoteText("source-note-body", noteBody)
                    clickNoteTag("source-note-save")
                    awaitText("Đã lưu ghi chú.")
                    val saved = notes.observe(courseId).first { it.getOrNull()?.any { n -> n.title == noteTitle } == true }
                        .getOrThrow().single { n -> n.title == noteTitle }
                    assertEquals(NoteSource(docId, "v1", 2), saved.source)
                    assertEquals(noteBody, saved.body)
                    capture("tv2-cross-client-android-created-note.png")
                }
            } finally {
                auth.signOut()
            }
        }
    }

    @Test
    fun reopensPinnedBytesAfterReplacementAndVerifiesDeletionAndIsolation() = runBlocking {
        withTimeout(200_000) {
            requireLocalRun()
            val docId = argument("pdfDocumentId")
            val uid = signIn("A")
            try {
                val metadata = FirestoreLearningDocumentRepository(db, uid) { auth.currentUser?.uid }
                val notes = FirestoreSourceNotesRepository(db, uid) { auth.currentUser?.uid }
                val document = metadata.get(docId).getOrThrow()
                assertEquals("v2", document.sourceVersionId)
                assertEquals("cross-client-pinned-v2.pdf", document.fileName)
                val saved = notes.observe(courseId).first { it.getOrNull()?.any { n -> n.title == noteTitle } == true }
                    .getOrThrow().single { n -> n.title == noteTitle }
                assertEquals(NoteSource(docId, "v1", 2), saved.source)

                // Remove only this test's v1 cache, not a user's files. Reopening
                // must actually download the historical PDF again, not reuse cache.
                val cachedV1 = cacheFile(uid, docId, "v1")
                assertTrue(cachedV1.isFile && cachedV1.delete())
                ActivityScenario.launch(MainActivity::class.java).use {
                    openLibrary()
                    tapText("Ghi chú")
                    awaitText("Có phiên bản mới (v2). Ghi chú vẫn mở v1.")
                    capture("tv2-cross-client-android-newer-note.png")
                    clickNoteTag("source-note-open-${saved.id}")
                    awaitText("Trang 2/8")
                    awaitPage(2)
                    assertCachedPdf(uid, docId, "v1", argument("pdfShaV1"))
                    capture("tv2-cross-client-android-pinned-reader.png")

                    // SDK offline mode: metadata from Firestore cache plus warmed
                    // owner/version bytes. The separate Edge network is not disabled.
                    tapText("←")
                    db.disableNetwork().awaitLearning()
                    awaitText("Chưa xác minh được nguồn tài liệu.")
                    clickNoteTag("source-note-open-${saved.id}")
                    awaitText("Trang 2/8")
                    awaitPage(2)
                    assertCachedPdf(uid, docId, "v1", argument("pdfShaV1"))
                    db.enableNetwork().awaitLearning()
                    tapText("←")
                    awaitText("Có phiên bản mới (v2). Ghi chú vẫn mở v1.")

                    tapText("←")
                    tapText(document.fileName)
                    awaitText("Trang 1/1")
                    awaitPage(1)
                    assertCachedPdf(uid, docId, "v2", argument("pdfShaV2"))
                    capture("tv2-cross-client-android-latest-reader.png")
                    tapText("←")
                    tapText("Ghi chú")
                    awaitText("Có phiên bản mới (v2). Ghi chú vẫn mở v1.")

                    val network = HttpLearningFilesApi(
                        endpoint = BuildConfig.LEARNING_FILES_API_URL,
                        token = { refresh -> checkNotNull(auth.currentUser?.getIdToken(refresh)?.awaitLearning()?.token) },
                        allowEmulatorHttp = true,
                    )
                    network.delete(docId, document.version, "$docId-cross-client-delete")
                    awaitText("Nguồn tài liệu đã bị xóa. Ghi chú vẫn được lưu.")
                    revealNoteTag("source-note-open-${saved.id}")
                    ui.onNodeWithTag("source-note-open-${saved.id}").assertIsNotEnabled()
                    assertTrue(metadata.getVersion(docId, "v1").isFailure)
                    assertEquals(noteBody, notes.observe(courseId).first { it.getOrNull()?.any { n -> n.id == saved.id } == true }
                        .getOrThrow().single { n -> n.id == saved.id }.body)
                    capture("tv2-cross-client-android-deleted-note.png")
                }

                val otherUid = signIn("B")
                assertTrue(uid != otherUid)
                assertTrue(metadata.get(docId).isFailure)
                assertTrue(notes.observe(courseId).first().isFailure)
                val otherDocuments = FirestoreLearningDocumentRepository(db, otherUid) { auth.currentUser?.uid }
                assertTrue(otherDocuments.get(docId).isFailure)
                ActivityScenario.launch(MainActivity::class.java).use {
                    openLibrary()
                    awaitText("Môn này chưa có tài liệu")
                    tapText("Ghi chú")
                    awaitText("Chưa có ghi chú. Mở một trang PDF để thêm ghi chú.")
                    ui.onNodeWithText(noteTitle).assertDoesNotExist()
                }
            } finally {
                db.enableNetwork().awaitLearning()
                auth.signOut()
            }
        }
    }

    private fun requireLocalRun() {
        assumeTrue("Requires real-local Chromium and File API orchestration", args.getString("crossClientPdf") == "true")
        check(FirebaseServices.usesEmulator && FirebaseServices.projectId == "demo-uniflow")
        check(BuildConfig.LEARNING_FILES_API_URL in setOf("http://10.0.2.2:8787", "http://127.0.0.1:8787"))
        check(argument("pdfDocumentId").matches(Regex("[A-Za-z0-9_-]+")))
    }

    private fun argument(name: String): String = checkNotNull(args.getString(name)) { "Missing fixture argument $name" }
    private suspend fun signIn(account: String): String {
        auth.signOut()
        val uid = checkNotNull(auth.signInWithEmailAndPassword(
            argument("email$account"), argument("password$account"),
        ).awaitLearning().user).uid
        assertEquals(argument("uid$account"), uid)
        FirebaseServices.sessionCoordinator.state.first { it is SessionState.SignedIn && it.uid == uid }
        return uid
    }

    private fun openLibrary() {
        // RootNavGraph only renders the label on the selected tab; the stable
        // tag works from the default Project route on the real app.
        await("Learning dock tab") { ui.onAllNodesWithTag("nav-learning").fetchSemanticsNodes().isNotEmpty() }
        ui.onNodeWithTag("nav-learning").performClick()
        tapText("Algorithms")
    }

    private fun cacheFile(uid: String, docId: String, version: String): File =
        File(context.cacheDir, "learning/$uid/$docId/$version/document.pdf")

    private fun assertCachedPdf(uid: String, docId: String, version: String, expected: String) {
        val file = cacheFile(uid, docId, version)
        assertTrue("Reader must use an actual downloaded PDF", file.isFile)
        val digest = MessageDigest.getInstance("SHA-256").digest(file.readBytes())
            .joinToString("") { "%02x".format(it.toInt() and 0xff) }
        assertEquals(expected, digest)
    }

    private fun await(label: String, predicate: () -> Boolean) {
        try {
            ui.waitUntil(timeoutMillis = 30_000, condition = predicate)
        } catch (timeout: ComposeTimeoutException) {
            // Do not include sign-in fields, credentials or account IDs in output.
            val screen = runCatching { ui.onRoot(useUnmergedTree = true).printToString(maxDepth = 3) }
                .getOrDefault("No active Compose window")
            val safe = listOf("A", "B").fold(screen) { text, account ->
                text.replace(argument("email$account"), "[demo email]")
                    .replace(argument("password$account"), "[demo password]")
                    .replace(argument("uid$account"), "[demo UID]")
            }
            throw AssertionError("Expected $label. Screen state:\n$safe", timeout)
        }
    }

    private fun awaitText(text: String) = await(text) { ui.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty() }
    private fun awaitPage(page: Int) = await("PDF rendered page $page") {
        ui.onAllNodesWithContentDescription("Trang $page").fetchSemanticsNodes().isNotEmpty()
    }
    private fun tapText(text: String) {
        awaitText(text)
        ui.onNodeWithText(text).performClick()
    }

    private fun revealNoteTag(tag: String) {
        ui.onNodeWithTag("source-note-list").performScrollToNode(hasTestTag(tag))
        ui.onNodeWithTag(tag).performScrollTo()
    }

    private fun clickNoteTag(tag: String) {
        revealNoteTag(tag)
        ui.onNodeWithTag(tag).performClick()
    }

    private fun replaceNoteText(tag: String, value: String) {
        revealNoteTag(tag)
        ui.onNodeWithTag(tag).performTextReplacement(value)
    }

    private fun capture(name: String) {
        if (args.getString("captureEvidence") != "true") return
        ui.waitForIdle()
        val bitmap = ui.onRoot().captureToImage().asAndroidBitmap()
        try {
            context.openFileOutput(name, 0).use { check(bitmap.compress(Bitmap.CompressFormat.PNG, 100, it)) }
        } finally {
            bitmap.recycle()
        }
    }
}
