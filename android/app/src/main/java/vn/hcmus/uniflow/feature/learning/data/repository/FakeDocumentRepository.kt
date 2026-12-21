package vn.hcmus.uniflow.feature.learning.data.repository

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import vn.hcmus.uniflow.feature.learning.data.datasource.local.mock.MockSeed
import vn.hcmus.uniflow.feature.learning.data.datasource.local.mock.MockSession
import vn.hcmus.uniflow.feature.learning.domain.model.DocumentItem
import vn.hcmus.uniflow.feature.learning.domain.model.DocumentStatus
import vn.hcmus.uniflow.feature.learning.domain.model.LearningErrorCode
import vn.hcmus.uniflow.feature.learning.domain.model.LearningException
import vn.hcmus.uniflow.feature.learning.domain.repository.DocumentRepository
import vn.hcmus.uniflow.feature.learning.domain.usecase.validateFileName

class FakeDocumentRepository(
    private val behaviorProvider: () -> FakeBehavior = { FakeBehavior() },
    private val uidProvider: () -> String = { MockSession.currentUid },
    initialDocuments: List<DocumentItem> = MockSeed.documents,
    private val referencedDocumentIds: Set<String> = emptySet(),
    private val clock: () -> Long = { System.currentTimeMillis() },
    private val ownerUid: String = MockSession.DEFAULT_UID,
) : DocumentRepository {

    private val documentsState = MutableStateFlow(initialDocuments)

    override fun observeReadyDocumentCount(courseId: String): Flow<Result<Int>> {
        return observeReadyDocuments(courseId).map { result ->
            result.map { docs -> docs.size }
        }
    }

    override fun observeReadyDocuments(courseId: String): Flow<Result<List<DocumentItem>>> {
        if (courseId.isBlank()) {
            return flowOf(
                Result.failure(
                    LearningException(
                        code = LearningErrorCode.INVALID_ARGUMENT,
                        message = "Mã môn học không hợp lệ.",
                    )
                )
            )
        }
        return flow {
            val uid = uidProvider()
            val behavior = behaviorProvider()
            val accessError = simulateAndValidateAccess(behavior, uid, ownerUid)
            if (accessError != null) {
                emit(Result.failure(accessError))
                return@flow
            }
            if (behavior.forceEmpty) {
                emit(Result.success(emptyList()))
                return@flow
            }
            emitAll(
                documentsState.map { allDocs ->
                    val readyDocs = allDocs.filter {
                        it.ownerUid == uid &&
                            it.courseId == courseId &&
                            it.status == DocumentStatus.READY
                    }
                    Result.success(readyDocs)
                }
            )
        }
    }

    override suspend fun get(documentId: String): Result<DocumentItem> {
        val uid = requireAuthenticatedUid().getOrElse { return Result.failure(it) }
        if (documentId.isBlank()) {
            return invalidArgument("Mã tài liệu không hợp lệ.")
        }
        val item = documentsState.value.firstOrNull { it.documentId == documentId }
            ?: return notFound()
        if (item.ownerUid != uid) {
            return permissionDenied()
        }
        return Result.success(item)
    }

    override suspend fun createPending(item: DocumentItem): Result<DocumentItem> {
        val uid = requireAuthenticatedUid().getOrElse { return Result.failure(it) }
        if (item.documentId.isBlank() || item.courseId.isBlank()) {
            return invalidArgument("Thông tin tài liệu không hợp lệ.")
        }
        if (item.ownerUid != uid) {
            return permissionDenied()
        }
        val now = clock()
        val pendingItem = item.copy(
            status = DocumentStatus.PENDING,
            updatedAt = now,
        )
        var forbidden = false
        documentsState.update { current ->
            val existing = current.firstOrNull { it.documentId == pendingItem.documentId }
            if (existing != null && existing.ownerUid != uid) {
                forbidden = true
                current
            } else if (existing != null) {
                current.map { if (it.documentId == pendingItem.documentId) pendingItem else it }
            } else {
                current + pendingItem
            }
        }
        return if (forbidden) permissionDenied() else Result.success(pendingItem)
    }

    override suspend fun markReady(documentId: String, sizeBytes: Long?): Result<DocumentItem> {
        val uid = requireAuthenticatedUid().getOrElse { return Result.failure(it) }
        if (documentId.isBlank()) return invalidArgument("Mã tài liệu không hợp lệ.")
        val existing = documentsState.value.firstOrNull { it.documentId == documentId }
            ?: return notFound()
        if (existing.ownerUid != uid) return permissionDenied()

        if (behaviorProvider().failMetadataAfterUpload) {
            val failedItem = existing.copy(
                status = DocumentStatus.FAILED,
                updatedAt = clock(),
            )
            replaceDocument(failedItem)
            return Result.failure(
                LearningException(
                    code = LearningErrorCode.UNAVAILABLE,
                    message = "Tệp đã tải lên nhưng chưa lưu được thông tin. Vui lòng thử lại.",
                )
            )
        }

        val readyItem = existing.copy(
            status = DocumentStatus.READY,
            sizeBytes = sizeBytes ?: existing.sizeBytes,
            updatedAt = clock(),
        )
        replaceDocument(readyItem)
        return Result.success(readyItem)
    }

    override suspend fun markFailed(documentId: String): Result<DocumentItem> {
        val uid = requireAuthenticatedUid().getOrElse { return Result.failure(it) }
        if (documentId.isBlank()) return invalidArgument("Mã tài liệu không hợp lệ.")
        val existing = documentsState.value.firstOrNull { it.documentId == documentId }
            ?: return notFound()
        if (existing.ownerUid != uid) return permissionDenied()

        val failedItem = existing.copy(
            status = DocumentStatus.FAILED,
            updatedAt = clock(),
        )
        replaceDocument(failedItem)
        return Result.success(failedItem)
    }

    override suspend fun rename(documentId: String, newFileName: String): Result<DocumentItem> {
        val uid = requireAuthenticatedUid().getOrElse { return Result.failure(it) }
        if (documentId.isBlank()) return invalidArgument("Mã tài liệu không hợp lệ.")
        val validName = validateFileName(newFileName).getOrElse { return Result.failure(it) }
        val existing = documentsState.value.firstOrNull { it.documentId == documentId }
            ?: return notFound()
        if (existing.ownerUid != uid) return permissionDenied()

        val renamed = existing.copy(
            fileName = validName,
            updatedAt = clock(),
        )
        replaceDocument(renamed)
        return Result.success(renamed)
    }

    override suspend fun requestDelete(documentId: String): Result<DocumentItem> {
        val uid = requireAuthenticatedUid().getOrElse { return Result.failure(it) }
        if (documentId.isBlank()) return invalidArgument("Mã tài liệu không hợp lệ.")
        val existing = documentsState.value.firstOrNull { it.documentId == documentId }
            ?: return notFound()
        if (existing.ownerUid != uid) return permissionDenied()

        val deleting = existing.copy(
            status = DocumentStatus.DELETING,
            updatedAt = clock(),
        )
        replaceDocument(deleting)
        return Result.success(deleting)
    }

    override suspend fun finalizeDelete(documentId: String): Result<Unit> {
        val uid = requireAuthenticatedUid().getOrElse { return Result.failure(it) }
        if (documentId.isBlank()) return invalidArgument("Mã tài liệu không hợp lệ.")
        val existing = documentsState.value.firstOrNull { it.documentId == documentId }
            ?: return Result.success(Unit)
        if (existing.ownerUid != uid) return permissionDenied()

        documentsState.update { current ->
            current.filterNot { it.documentId == documentId }
        }
        return Result.success(Unit)
    }

    override suspend fun hasExternalReferences(documentId: String): Result<Boolean> {
        val uid = requireAuthenticatedUid().getOrElse { return Result.failure(it) }
        if (documentId.isBlank()) return invalidArgument("Mã tài liệu không hợp lệ.")
        val existing = documentsState.value.firstOrNull { it.documentId == documentId }
            ?: return notFound()
        if (existing.ownerUid != uid) return permissionDenied()
        return Result.success(documentId in referencedDocumentIds)
    }

    private fun replaceDocument(updated: DocumentItem) {
        documentsState.update { current ->
            current.map { if (it.documentId == updated.documentId) updated else it }
        }
    }

    private fun requireAuthenticatedUid(): Result<String> {
        val uid = uidProvider()
        return if (uid.isBlank()) {
            Result.failure(
                LearningException(
                    code = LearningErrorCode.UNAUTHENTICATED,
                    message = "Phiên đăng nhập chưa sẵn sàng.",
                )
            )
        } else if (uid != ownerUid) {
            permissionDenied()
        } else {
            Result.success(uid)
        }
    }

    private fun <T> permissionDenied(): Result<T> = Result.failure(
        LearningException(
            code = LearningErrorCode.PERMISSION_DENIED,
            message = "Bạn không có quyền thao tác trên tài liệu này.",
        )
    )

    private fun <T> notFound(): Result<T> = Result.failure(
        LearningException(
            code = LearningErrorCode.NOT_FOUND,
            message = "Không tìm thấy tài liệu.",
        )
    )

    private fun <T> invalidArgument(message: String): Result<T> = Result.failure(
        LearningException(
            code = LearningErrorCode.INVALID_ARGUMENT,
            message = message,
        )
    )
}
