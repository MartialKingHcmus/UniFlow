package vn.hcmus.uniflow.feature.learning.domain.repository

import kotlinx.coroutines.flow.Flow
import vn.hcmus.uniflow.feature.learning.domain.model.DocumentItem
import vn.hcmus.uniflow.feature.learning.domain.model.LearningErrorCode
import vn.hcmus.uniflow.feature.learning.domain.model.LearningException

interface DocumentRepository {
    fun observeReadyDocumentCount(courseId: String): Flow<Result<Int>>

    fun observeReadyDocuments(courseId: String): Flow<Result<List<DocumentItem>>>

    suspend fun get(documentId: String): Result<DocumentItem>

    suspend fun getVersion(documentId: String, versionId: String): Result<DocumentItem> =
        get(documentId).mapCatching { item ->
            if ((item.sourceVersionId ?: "v${item.version}") != versionId) {
                throw LearningException(LearningErrorCode.NOT_FOUND, "Phiên bản tài liệu nguồn không còn khả dụng.")
            }
            item
        }

    suspend fun createPending(item: DocumentItem): Result<DocumentItem>

    suspend fun markReady(documentId: String, sizeBytes: Long? = null): Result<DocumentItem>

    suspend fun markFailed(documentId: String): Result<DocumentItem>

    suspend fun rename(documentId: String, newFileName: String): Result<DocumentItem>

    suspend fun requestDelete(documentId: String): Result<DocumentItem>

    suspend fun finalizeDelete(documentId: String): Result<Unit>

    suspend fun hasExternalReferences(documentId: String): Result<Boolean>
}
