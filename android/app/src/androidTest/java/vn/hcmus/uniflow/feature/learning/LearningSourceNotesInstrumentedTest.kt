package vn.hcmus.uniflow.feature.learning

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import android.os.Build
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.ComposeTimeoutException
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.printToString
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.UUID
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.last
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import vn.hcmus.uniflow.BuildConfig
import vn.hcmus.uniflow.MainActivity
import vn.hcmus.uniflow.core.firebase.FirebaseServices
import vn.hcmus.uniflow.feature.learning.data.datasource.remote.HttpLearningFilesApi
import vn.hcmus.uniflow.feature.learning.data.datasource.remote.awaitLearning
import vn.hcmus.uniflow.feature.learning.data.repository.AcademicCourseRepository
import vn.hcmus.uniflow.feature.learning.data.repository.EdgeLearningFileRepository
import vn.hcmus.uniflow.feature.learning.data.repository.FirestoreLearningDocumentRepository
import vn.hcmus.uniflow.feature.learning.data.repository.FirestoreSourceNotesRepository
import vn.hcmus.uniflow.feature.learning.di.LearningContainer
import vn.hcmus.uniflow.feature.learning.domain.model.NoteSource
import vn.hcmus.uniflow.feature.learning.domain.storage.UploadState
import vn.hcmus.uniflow.feature.learning.domain.usecase.UploadDocumentParams
import vn.hcmus.uniflow.feature.learning.ui.state.DocumentViewerUiState
import vn.hcmus.uniflow.feature.learning.ui.viewmodel.DocumentViewerViewModel

@RunWith(AndroidJUnit4::class)
class LearningSourceNotesInstrumentedTest {
    @get:Rule
    val ui = createEmptyComposeRule()

    @Test
    fun opensSavedNoteAtPinnedPdfPage() = runBlocking {
        withTimeout(120_000) {
            check(FirebaseServices.usesEmulator)
            val auth = FirebaseServices.auth
            auth.signOut()
            val email = "${UUID.randomUUID()}@example.test"
            val password = UUID.randomUUID().toString()
            val user = checkNotNull(auth.createUserWithEmailAndPassword(email, password).awaitLearning().user)
            val uid = user.uid
            val currentUid = { auth.currentUser?.uid }
            val firestore = FirebaseServices.firestore
            val owner = firestore.collection("users").document(uid)
            val courseId = "graph-theory"
            try {
                owner.collection("semesters").document("semester-1").set(mapOf("label" to "Học kỳ 1")).awaitLearning()
                owner.collection("courses").document(courseId).set(mapOf(
                    "courseCode" to "CS101", "courseName" to "Lý thuyết đồ thị", "semesterId" to "semester-1",
                )).awaitLearning()

                val courses = AcademicCourseRepository(uid, FirebaseServices.courseRepository, FirebaseServices.semesterRepository)
                val metadata = FirestoreLearningDocumentRepository(firestore, uid, currentUid)
                val notes = FirestoreSourceNotesRepository(firestore, uid, currentUid)
                val network = HttpLearningFilesApi(
                    endpoint = BuildConfig.LEARNING_FILES_API_URL,
                    token = { refresh -> checkNotNull(auth.currentUser?.getIdToken(refresh)?.awaitLearning()?.token) },
                    allowEmulatorHttp = true,
                )
                val context = InstrumentationRegistry.getInstrumentation().targetContext
                val files = EdgeLearningFileRepository(uid, currentUid, context.cacheDir, metadata, network)
                val container = LearningContainer(uid, context.cacheDir, context.assets, courses, metadata, files, sourceNotes = notes, currentUid = currentUid)
                val bytes = twoPagePdf()
                val params = UploadDocumentParams(courseId, uid, "lecture.pdf", "application/pdf", bytes.size.toLong(),
                    bytes.take(16).toByteArray(), { bytes.inputStream() })
                val upload = container.provideUploadDocumentUseCase()(params).last()
                assertTrue(upload.state.toString(), upload.state is UploadState.Success)
                val file = metadata.get(upload.documentId).getOrThrow()
                val source = NoteSource(file.documentId, checkNotNull(file.sourceVersionId), 2)
                notes.create(courseId, source, "Đồ thị liên thông", "Đọc định nghĩa và kiểm tra đường đi giữa hai đỉnh.").getOrThrow()
                val saved = notes.observe(courseId).first { it.getOrNull()?.isNotEmpty() == true }.getOrThrow().single()
                assertEquals(source, saved.source)

                val viewer = container.provideDocumentViewerViewModelFactory(saved.source.documentId,
                    saved.source.versionId, saved.source.pageNumber).create(DocumentViewerViewModel::class.java)
                val state = viewer.uiState.first { it !is DocumentViewerUiState.Loading }
                assertTrue(state.toString(), state is DocumentViewerUiState.Success)
                assertEquals(1, state.currentPage)
                assertEquals(2, state.pageCount)
                assertEquals(source.versionId, (state as DocumentViewerUiState.Success).sourceVersionId)

                val activity = ActivityScenario.launch(MainActivity::class.java)
                try {
                    ui.waitUntil(timeoutMillis = 30_000) { ui.onAllNodesWithTag("nav-learning").fetchSemanticsNodes().isNotEmpty() }
                    ui.onNodeWithTag("nav-learning").performClick()
                    tapText("Lý thuyết đồ thị")
                    tapText("Ghi chú")
                    awaitText("Mở nguồn · v1 · Trang 2")
                    capture(context, "tv2-source-note-list.png")
                    tapText("Mở nguồn · v1 · Trang 2")
                    awaitText("Trang 2/2")
                    ui.waitUntil(timeoutMillis = 30_000) {
                        ui.onAllNodesWithContentDescription("Trang 2").fetchSemanticsNodes().isNotEmpty()
                    }
                    capture(context, "tv2-source-note-viewer.png")
                } finally {
                    activity.close()
                }

                auth.signOut()
                auth.createUserWithEmailAndPassword("${UUID.randomUUID()}@example.test", password).awaitLearning()
                assertTrue(metadata.get(file.documentId).isFailure)
                assertTrue(notes.observe(courseId).first().isFailure)
            } finally {
                auth.signOut()
            }
        }
    }

    private fun awaitText(text: String) {
        try {
            ui.waitUntil(timeoutMillis = 30_000) { ui.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty() }
        } catch (timeout: ComposeTimeoutException) {
            val screen = runCatching { ui.onRoot(useUnmergedTree = true).printToString(maxDepth = 5) }
                .getOrDefault("No active Compose window")
            throw AssertionError("Expected text '$text'. Screen state:\n$screen", timeout)
        }
    }

    private fun tapText(text: String) {
        awaitText(text)
        ui.onNodeWithText(text).performClick()
    }

    private fun capture(context: Context, fileName: String) {
        if (InstrumentationRegistry.getArguments().getString("captureEvidence") != "true") return
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        ui.waitForIdle()
        val screenshot = ui.onRoot().captureToImage().asAndroidBitmap()
        try {
            File(context.filesDir, fileName).outputStream().use {
                check(screenshot.compress(Bitmap.CompressFormat.PNG, 100, it))
            }
        } finally {
            screenshot.recycle()
        }
    }

    private fun twoPagePdf(): ByteArray {
        val pdf = PdfDocument()
        try {
            for (number in 1..2) {
                val page = pdf.startPage(PdfDocument.PageInfo.Builder(100, 100, number).create())
                page.canvas.drawText("Graph theory: page $number", 12f, 38f, Paint().apply { textSize = 11f })
                pdf.finishPage(page)
            }
            return ByteArrayOutputStream().use { output ->
                pdf.writeTo(output)
                output.toByteArray()
            }
        } finally {
            pdf.close()
        }
    }
}
