package vn.hcmus.uniflow.feature.learning.domain.usecase

import java.io.ByteArrayInputStream
import java.io.File
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import vn.hcmus.uniflow.core.model.DocumentRef
import vn.hcmus.uniflow.core.model.FileScope
import vn.hcmus.uniflow.feature.learning.data.datasource.local.mock.MockSession
import vn.hcmus.uniflow.feature.learning.data.repository.FakeBehavior
import vn.hcmus.uniflow.feature.learning.data.repository.FakeDocumentRepository
import vn.hcmus.uniflow.feature.learning.data.repository.FakeLearningFileRepository
import vn.hcmus.uniflow.feature.learning.domain.model.DocumentStatus
import vn.hcmus.uniflow.feature.learning.domain.model.LearningErrorCode
import vn.hcmus.uniflow.feature.learning.domain.model.LearningException
import vn.hcmus.uniflow.feature.learning.domain.storage.UploadState

class UploadDocumentUseCaseTest {

    private lateinit var tempCacheDir: File
    private var behavior = FakeBehavior(delayMs = 0L, uploadStepDelayMs = 0L)

    @Before
    fun setUp() {
        tempCacheDir = createTempDirCompat("uniflow_upload_test_")
        behavior = FakeBehavior(delayMs = 0L, uploadStepDelayMs = 0L)
        MockSession.reset()
    }

    @After
    fun tearDown() {
        MockSession.reset()
        tempCacheDir.deleteRecursively()
    }

    private fun createDeps(referencedIds: Set<String> = emptySet()): Triple<FakeDocumentRepository, FakeLearningFileRepository, UploadDocumentUseCase> {
        val docRepo = FakeDocumentRepository(
            behaviorProvider = { behavior },
            initialDocuments = emptyList(),
            referencedDocumentIds = referencedIds,
        )
        val fileRepo = FakeLearningFileRepository(
            cacheRootProvider = { tempCacheDir },
            uidProvider = { MockSession.currentUid },
            failUploadProvider = { behavior.failUpload },
            failDeleteProvider = { behavior.failDelete },
            stepDelayMsProvider = { behavior.uploadStepDelayMs },
        )
        val uploadUseCase = UploadDocumentUseCase(docRepo, fileRepo)
        return Triple(docRepo, fileRepo, uploadUseCase)
    }

    @Test
    fun `upload transitions PENDING to READY and updates count`() = runBlocking {
        val (docRepo, fileRepo, uploadUseCase) = createDeps()
        val payload = "%PDF-1.4 sample content".toByteArray()

        val updates = uploadUseCase(
            UploadDocumentParams(
                courseId = "course_csc13009",
                ownerUid = MockSession.DEFAULT_UID,
                fileName = "Lecture.pdf",
                mimeType = "application/pdf",
                sizeBytes = payload.size.toLong(),
                headBytes = payload.take(8).toByteArray(),
                openInputStream = { ByteArrayInputStream(payload) },
            )
        ).toList()

        val last = updates.last()
        assertTrue(last.state is UploadState.Success)
        val saved = docRepo.get(last.documentId).getOrThrow()
        assertEquals(DocumentStatus.READY, saved.status)
        assertEquals(1, docRepo.observeReadyDocumentCount("course_csc13009").first().getOrThrow())
        assertTrue(fileRepo.download(DocumentRef(saved.documentId, saved.storagePath, FileScope.PRIVATE)).isSuccess)
    }

    @Test
    fun `failUpload and retry reuse exact same documentId to reach READY`() = runBlocking {
        behavior = behavior.copy(failUpload = true)
        val (docRepo, _, uploadUseCase) = createDeps()
        val retryUseCase = RetryUploadUseCase(uploadUseCase)
        val payload = "%PDF-1.4 retry payload".toByteArray()
        val params = UploadDocumentParams(
            courseId = "course_csc13009",
            ownerUid = MockSession.DEFAULT_UID,
            fileName = "RetryDoc.pdf",
            mimeType = "application/pdf",
            sizeBytes = payload.size.toLong(),
            headBytes = payload.take(8).toByteArray(),
            openInputStream = { ByteArrayInputStream(payload) },
        )

        val failedUpdates = uploadUseCase(params).toList()
        val failedDocId = failedUpdates.last().documentId
        assertTrue(failedUpdates.last().state is UploadState.Failed)
        assertEquals(DocumentStatus.FAILED, docRepo.get(failedDocId).getOrThrow().status)
        assertEquals(0, docRepo.observeReadyDocumentCount("course_csc13009").first().getOrThrow())

        behavior = behavior.copy(failUpload = false)
        val retryUpdates = retryUseCase(failedDocId, params).toList()
        assertEquals(failedDocId, retryUpdates.last().documentId)
        assertTrue(retryUpdates.last().state is UploadState.Success)
        assertEquals(DocumentStatus.READY, docRepo.get(failedDocId).getOrThrow().status)
        assertEquals(1, docRepo.observeReadyDocumentCount("course_csc13009").first().getOrThrow())
    }

    @Test
    fun `failMetadataAfterUpload marks FAILED and retry with same documentId succeeds`() = runBlocking {
        behavior = behavior.copy(failMetadataAfterUpload = true)
        val (docRepo, _, uploadUseCase) = createDeps()
        val retryUseCase = RetryUploadUseCase(uploadUseCase)
        val payload = "%PDF-1.4 meta fail".toByteArray()
        val params = UploadDocumentParams(
            courseId = "course_csc13009",
            ownerUid = MockSession.DEFAULT_UID,
            fileName = "MetaFail.pdf",
            mimeType = "application/pdf",
            sizeBytes = payload.size.toLong(),
            headBytes = payload.take(8).toByteArray(),
            openInputStream = { ByteArrayInputStream(payload) },
        )

        val firstRun = uploadUseCase(params).toList()
        val docId = firstRun.last().documentId
        assertTrue(firstRun.last().state is UploadState.Failed)
        assertEquals(DocumentStatus.FAILED, docRepo.get(docId).getOrThrow().status)

        behavior = behavior.copy(failMetadataAfterUpload = false)
        val retryRun = retryUseCase(docId, params.copy(openInputStream = { null })).toList()
        assertEquals(docId, retryRun.last().documentId)
        assertTrue(retryRun.last().state is UploadState.Success)
        assertEquals(DocumentStatus.READY, docRepo.get(docId).getOrThrow().status)
    }

    @Test
    fun `cancelling upload cleans up cache and metadata`() = runBlocking {
        behavior = behavior.copy(uploadStepDelayMs = 80L)
        val (docRepo, _, uploadUseCase) = createDeps()
        val payload = "%PDF-1.4 cancel".toByteArray()
        var capturedDocId: String? = null

        val job = launch {
            uploadUseCase(
                UploadDocumentParams(
                    courseId = "course_csc13009",
                    ownerUid = MockSession.DEFAULT_UID,
                    fileName = "Cancelled.pdf",
                    mimeType = "application/pdf",
                    sizeBytes = payload.size.toLong(),
                    headBytes = payload.take(8).toByteArray(),
                    openInputStream = { ByteArrayInputStream(payload) },
                )
            ).take(2).collect { update ->
                capturedDocId = update.documentId
            }
        }
        job.join()

        val docId = requireNotNull(capturedDocId)
        assertFalse(File(tempCacheDir, "documents/${MockSession.DEFAULT_UID}/$docId").exists())
        val getRes = docRepo.get(docId)
        assertTrue(getRes.isFailure)
        assertEquals(LearningErrorCode.NOT_FOUND, (getRes.exceptionOrNull() as LearningException).code)
    }

    @Test
    fun `delete transitions DELETING, removes cache and metadata, and respects references`() = runBlocking {
        val (docRepo, fileRepo, uploadUseCase) = createDeps()
        val deleteUseCase = DeleteDocumentUseCase(docRepo, fileRepo)
        val payload = "%PDF-1.4 to delete".toByteArray()

        val docId = uploadUseCase(
            UploadDocumentParams(
                courseId = "course_csc13009",
                ownerUid = MockSession.DEFAULT_UID,
                fileName = "ToDelete.pdf",
                mimeType = "application/pdf",
                sizeBytes = payload.size.toLong(),
                headBytes = payload.take(8).toByteArray(),
                openInputStream = { ByteArrayInputStream(payload) },
            )
        ).toList().last().documentId

        behavior = behavior.copy(failDelete = true)
        assertTrue(deleteUseCase(docId).isFailure)
        assertEquals(DocumentStatus.DELETING, docRepo.get(docId).getOrThrow().status)

        behavior = behavior.copy(failDelete = false)
        assertTrue(deleteUseCase(docId).isSuccess)
        assertFalse(File(tempCacheDir, "documents/${MockSession.DEFAULT_UID}/$docId").exists())
        assertTrue(docRepo.get(docId).isFailure)
        assertEquals(0, docRepo.observeReadyDocumentCount("course_csc13009").first().getOrThrow())
    }

    @Test
    fun `delete aborts when document has external references`() = runBlocking {
        val (docRepo, fileRepo, uploadUseCase) = createDeps(referencedIds = setOf("doc_ref"))
        val deleteUseCase = DeleteDocumentUseCase(docRepo, fileRepo)
        val payload = "%PDF-1.4 referenced".toByteArray()

        val docId = uploadUseCase(
            UploadDocumentParams(
                courseId = "course_csc13009",
                ownerUid = MockSession.DEFAULT_UID,
                fileName = "Referenced.pdf",
                mimeType = "application/pdf",
                sizeBytes = payload.size.toLong(),
                headBytes = payload.take(8).toByteArray(),
                openInputStream = { ByteArrayInputStream(payload) },
                existingDocumentId = "doc_ref",
            )
        ).toList().last().documentId

        val res = deleteUseCase(docId)
        assertTrue(res.isFailure)
        assertEquals(LearningErrorCode.INVALID_ARGUMENT, (res.exceptionOrNull() as LearningException).code)
    }

    @Test
    fun `upload fails with PERMISSION_DENIED when ownerUid mismatches active session`() = runBlocking {
        val (_, _, uploadUseCase) = createDeps()
        MockSession.currentUid = MockSession.OTHER_UID
        val payload = "%PDF-1.4 forbidden".toByteArray()

        val updates = uploadUseCase(
            UploadDocumentParams(
                courseId = "course_csc13009",
                ownerUid = MockSession.DEFAULT_UID,
                fileName = "Forbidden.pdf",
                mimeType = "application/pdf",
                sizeBytes = payload.size.toLong(),
                headBytes = payload.take(8).toByteArray(),
                openInputStream = { ByteArrayInputStream(payload) },
            )
        ).toList()

        val failed = updates.last().state as UploadState.Failed
        assertEquals(LearningErrorCode.PERMISSION_DENIED.name, failed.code)
    }

    private fun createTempDirCompat(prefix: String): File {
        val dir = File(System.getProperty("java.io.tmpdir"), "$prefix${System.nanoTime()}")
        dir.mkdirs()
        return dir
    }
}
