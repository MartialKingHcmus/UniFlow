package vn.hcmus.uniflow.feature.learning.data.repository

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import vn.hcmus.uniflow.feature.learning.data.datasource.local.mock.MockSession
import vn.hcmus.uniflow.feature.learning.domain.model.DocumentItem
import vn.hcmus.uniflow.feature.learning.domain.model.DocumentStatus
import vn.hcmus.uniflow.feature.learning.domain.model.LearningErrorCode
import vn.hcmus.uniflow.feature.learning.domain.model.LearningException
import vn.hcmus.uniflow.feature.learning.domain.repository.DocumentRepository
import vn.hcmus.uniflow.feature.learning.domain.repository.DocumentRepositoryContractTest

class FakeDocumentRepositoryTest : DocumentRepositoryContractTest() {

    private var behavior = FakeBehavior(delayMs = 0L)

    override fun createRepository(initialDocuments: List<DocumentItem>): DocumentRepository {
        return FakeDocumentRepository(
            behaviorProvider = { behavior },
            initialDocuments = initialDocuments,
        )
    }

    override fun setCurrentUid(uid: String) {
        MockSession.currentUid = uid
    }

    @Test
    fun `failLoad emits UNAVAILABLE and forceEmpty emits empty list`() = runBlocking {
        behavior = FakeBehavior(failLoad = true, delayMs = 0L)
        val failRepo = createRepository(emptyList())
        val failRes = failRepo.observeReadyDocuments(courseId).first()
        assertTrue(failRes.isFailure)
        assertEquals(LearningErrorCode.UNAVAILABLE, (failRes.exceptionOrNull() as LearningException).code)

        behavior = FakeBehavior(forceEmpty = true, delayMs = 0L)
        val emptyRepo = FakeDocumentRepository(behaviorProvider = { behavior })
        val emptyRes = emptyRepo.observeReadyDocuments(courseId).first()
        assertTrue(emptyRes.isSuccess)
        assertTrue(emptyRes.getOrThrow().isEmpty())
    }

    @Test
    fun `failMetadataAfterUpload transitions document to FAILED until retried`() = runBlocking {
        behavior = FakeBehavior(failMetadataAfterUpload = true, delayMs = 0L)
        val repo = FakeDocumentRepository(
            behaviorProvider = { behavior },
            initialDocuments = emptyList(),
        )

        val pending = DocumentItem(
            documentId = "doc_retry_1",
            ownerUid = primaryUid,
            courseId = courseId,
            fileName = "Lecture.pdf",
            storagePath = "users/$primaryUid/documents/doc_retry_1/original.pdf",
            mimeType = "application/pdf",
            sizeBytes = 2048L,
            status = DocumentStatus.PENDING,
            createdAt = 100L,
            updatedAt = 100L,
        )
        repo.createPending(pending)

        val failReady = repo.markReady("doc_retry_1")
        assertTrue(failReady.isFailure)
        assertEquals(DocumentStatus.FAILED, repo.get("doc_retry_1").getOrThrow().status)

        behavior = FakeBehavior(failMetadataAfterUpload = false, delayMs = 0L)
        assertTrue(repo.createPending(pending).isSuccess)
        assertTrue(repo.markReady("doc_retry_1").isSuccess)
        assertEquals(DocumentStatus.READY, repo.get("doc_retry_1").getOrThrow().status)
    }
}
