package vn.hcmus.uniflow.feature.learning.domain.repository

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import vn.hcmus.uniflow.feature.learning.domain.model.DocumentItem
import vn.hcmus.uniflow.feature.learning.domain.model.DocumentStatus
import vn.hcmus.uniflow.feature.learning.domain.model.LearningErrorCode
import vn.hcmus.uniflow.feature.learning.domain.model.LearningException

/**
 * Reusable contract test suite for [DocumentRepository].
 * Subclasses provide a concrete repository implementation (Fake now, Firebase later).
 */
abstract class DocumentRepositoryContractTest {

    protected val primaryUid: String = "mock_uid_an"
    protected val otherUid: String = "mock_uid_other"
    protected val courseId: String = "course_csc13009"

    protected abstract fun createRepository(initialDocuments: List<DocumentItem>): DocumentRepository

    protected abstract fun setCurrentUid(uid: String)

    @After
    open fun resetSession() {
        setCurrentUid(primaryUid)
    }

    @Test
    fun `observeReadyDocuments returns only READY documents for active owner`() = runBlocking {
        val repo = createRepository(
            listOf(
                sampleDoc("doc_r1", primaryUid, DocumentStatus.READY),
                sampleDoc("doc_p1", primaryUid, DocumentStatus.PENDING),
                sampleDoc("doc_f1", primaryUid, DocumentStatus.FAILED),
                sampleDoc("doc_d1", primaryUid, DocumentStatus.DELETING),
                sampleDoc("doc_other", otherUid, DocumentStatus.READY),
            )
        )

        val docs = repo.observeReadyDocuments(courseId).first().getOrThrow()
        assertEquals(listOf("doc_r1"), docs.map { it.documentId })
        assertEquals(1, repo.observeReadyDocumentCount(courseId).first().getOrThrow())
    }

    @Test
    fun `createPending then markReady publishes document and updates READY count`() = runBlocking {
        val repo = createRepository(emptyList())
        assertEquals(0, repo.observeReadyDocumentCount(courseId).first().getOrThrow())

        val pending = sampleDoc("doc_new", primaryUid, DocumentStatus.PENDING)
        assertTrue(repo.createPending(pending).isSuccess)
        assertEquals(0, repo.observeReadyDocumentCount(courseId).first().getOrThrow())

        assertTrue(repo.markReady("doc_new", 4096L).isSuccess)
        val docs = repo.observeReadyDocuments(courseId).first().getOrThrow()
        assertEquals(1, docs.size)
        assertEquals(4096L, docs.first().sizeBytes)
        assertEquals(1, repo.observeReadyDocumentCount(courseId).first().getOrThrow())
    }

    @Test
    fun `rename updates READY document name and rejects invalid names`() = runBlocking {
        val repo = createRepository(listOf(sampleDoc("doc_1", primaryUid, DocumentStatus.READY)))

        assertTrue(repo.rename("doc_1", "   ").isFailure)
        val renamed = repo.rename("doc_1", "Ten_Moi.pdf").getOrThrow()
        assertEquals("Ten_Moi.pdf", renamed.fileName)
        assertEquals("Ten_Moi.pdf", repo.get("doc_1").getOrThrow().fileName)
    }

    @Test
    fun `requestDelete hides from READY and finalizeDelete removes record`() = runBlocking {
        val repo = createRepository(listOf(sampleDoc("doc_1", primaryUid, DocumentStatus.READY)))

        val deleting = repo.requestDelete("doc_1").getOrThrow()
        assertEquals(DocumentStatus.DELETING, deleting.status)
        assertTrue(repo.observeReadyDocuments(courseId).first().getOrThrow().isEmpty())

        assertTrue(repo.finalizeDelete("doc_1").isSuccess)
        val afterGet = repo.get("doc_1")
        assertTrue(afterGet.isFailure)
        assertEquals(LearningErrorCode.NOT_FOUND, (afterGet.exceptionOrNull() as LearningException).code)
    }

    @Test
    fun `non-owner access is rejected with PERMISSION_DENIED`() = runBlocking {
        val repo = createRepository(listOf(sampleDoc("doc_1", primaryUid, DocumentStatus.READY)))
        setCurrentUid(otherUid)

        val getResult = repo.get("doc_1")
        assertTrue(getResult.isFailure)
        assertEquals(LearningErrorCode.PERMISSION_DENIED, (getResult.exceptionOrNull() as LearningException).code)

        val renameResult = repo.rename("doc_1", "Hacked.pdf")
        assertTrue(renameResult.isFailure)
        assertEquals(LearningErrorCode.PERMISSION_DENIED, (renameResult.exceptionOrNull() as LearningException).code)

        val deleteResult = repo.requestDelete("doc_1")
        assertTrue(deleteResult.isFailure)
        assertEquals(LearningErrorCode.PERMISSION_DENIED, (deleteResult.exceptionOrNull() as LearningException).code)
    }

    private fun sampleDoc(
        id: String,
        ownerUid: String,
        status: DocumentStatus,
    ): DocumentItem = DocumentItem(
        documentId = id,
        ownerUid = ownerUid,
        courseId = courseId,
        fileName = "$id.pdf",
        storagePath = "users/$ownerUid/documents/$id/original.pdf",
        mimeType = "application/pdf",
        sizeBytes = 1024L,
        status = status,
        createdAt = 1000L,
        updatedAt = 1000L,
    )
}
