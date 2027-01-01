package vn.hcmus.uniflow.feature.learning

import android.graphics.pdf.PdfDocument
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import java.io.ByteArrayOutputStream
import java.util.UUID
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.last
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import vn.hcmus.uniflow.BuildConfig
import vn.hcmus.uniflow.core.firebase.FirebaseServices
import vn.hcmus.uniflow.feature.learning.data.datasource.remote.FileUploadIntent
import vn.hcmus.uniflow.feature.learning.data.datasource.remote.HttpLearningFilesApi
import vn.hcmus.uniflow.feature.learning.data.datasource.remote.LearningFilesApi
import vn.hcmus.uniflow.feature.learning.data.datasource.remote.awaitLearning
import vn.hcmus.uniflow.feature.learning.data.repository.AcademicCourseRepository
import vn.hcmus.uniflow.feature.learning.data.repository.EdgeLearningFileRepository
import vn.hcmus.uniflow.feature.learning.data.repository.FirestoreLearningDocumentRepository
import vn.hcmus.uniflow.feature.learning.di.LearningContainer
import vn.hcmus.uniflow.feature.learning.domain.model.ViewerContent
import vn.hcmus.uniflow.feature.learning.domain.storage.StorageException
import vn.hcmus.uniflow.feature.learning.domain.storage.UploadState
import vn.hcmus.uniflow.feature.learning.domain.usecase.UploadDocumentParams

@RunWith(AndroidJUnit4::class)
class LearningFilesInstrumentedTest {
    @Test
    fun uploadsRetriesAndOpensOwnerPdf() = runBlocking {
        withTimeout(60_000) {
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
                owner.collection("courses").document("other-semester").set(mapOf(
                    "courseCode" to "CS102", "courseName" to "Cấu trúc dữ liệu", "semesterId" to "semester-2",
                )).awaitLearning()

                val courses = AcademicCourseRepository(uid, FirebaseServices.courseRepository, FirebaseServices.semesterRepository)
                val metadata = FirestoreLearningDocumentRepository(firestore, uid, currentUid)
                val network = HttpLearningFilesApi(
                    endpoint = BuildConfig.LEARNING_FILES_API_URL,
                    token = { refresh -> checkNotNull(auth.currentUser?.getIdToken(refresh)?.awaitLearning()?.token) },
                    allowEmulatorHttp = true,
                )
                val finalizeKeys = mutableListOf<String>()
                val api = object : LearningFilesApi by network {
                    override suspend fun finalize(intent: FileUploadIntent, key: String) {
                        finalizeKeys.add(key)
                        network.finalize(intent, key)
                        if (finalizeKeys.size == 1) throw StorageException("UNAVAILABLE", "Fixture drops finalize response")
                    }
                }
                val context = InstrumentationRegistry.getInstrumentation().targetContext
                val files = EdgeLearningFileRepository(uid, currentUid, context.cacheDir, metadata, api)
                val container = LearningContainer(uid, context.cacheDir, context.assets, courses, metadata, files, currentUid = currentUid)
                val semesters = container.provideGetSemestersUseCase()().first { it.getOrNull()?.isNotEmpty() == true }.getOrThrow()
                assertEquals("Học kỳ 1", semesters.single().name)
                val summaries = container.provideGetCourseSummariesUseCase()("semester-1")
                    .first { it.getOrNull()?.isNotEmpty() == true }.getOrThrow()
                assertEquals("CS101", summaries.single().course.code)
                assertEquals(courseId, summaries.single().course.courseId)

                val bytes = twoPagePdf()
                val params = UploadDocumentParams(courseId, uid, "lecture.pdf", "application/pdf", bytes.size.toLong(),
                    bytes.take(16).toByteArray(), { bytes.inputStream() })
                val first = container.provideUploadDocumentUseCase()(params).last()
                assertTrue(first.state.toString(), first.state is UploadState.Failed)
                val retry = container.provideRetryUploadUseCase()(first.documentId, params).last()
                assertTrue(retry.state.toString(), retry.state is UploadState.Success)
                assertEquals(listOf(first.documentId + "-finalize", first.documentId + "-finalize"), finalizeKeys)
                val file = metadata.get(first.documentId).getOrThrow()
                val opened = container.providePrepareDocumentForViewingUseCase()(file.documentId).getOrThrow()
                assertEquals("v1", opened.document.sourceVersionId)
                val content = opened.content as ViewerContent.Pdf
                assertEquals(2, content.pageCount)
                assertArrayEquals(bytes, content.file.readBytes())

                auth.signOut()
                auth.createUserWithEmailAndPassword("${UUID.randomUUID()}@example.test", password).awaitLearning()
                assertTrue(metadata.get(file.documentId).isFailure)
            } finally {
                auth.signOut()
            }
        }
    }

    private fun twoPagePdf(): ByteArray {
        val pdf = PdfDocument()
        try {
            for (number in 1..2) {
                val page = pdf.startPage(PdfDocument.PageInfo.Builder(100, 100, number).create())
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
