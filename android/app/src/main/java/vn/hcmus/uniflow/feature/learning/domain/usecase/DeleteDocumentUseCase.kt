package vn.hcmus.uniflow.feature.learning.domain.usecase

import vn.hcmus.uniflow.core.model.DocumentRef
import vn.hcmus.uniflow.core.model.FileScope
import vn.hcmus.uniflow.feature.learning.domain.model.DocumentStatus
import vn.hcmus.uniflow.feature.learning.domain.model.LearningErrorCode
import vn.hcmus.uniflow.feature.learning.domain.model.LearningException
import vn.hcmus.uniflow.feature.learning.domain.repository.DocumentRepository
import vn.hcmus.uniflow.feature.learning.domain.storage.LearningFileRepository
import vn.hcmus.uniflow.feature.learning.domain.storage.StorageException

class DeleteDocumentUseCase(
    private val documentRepository: DocumentRepository,
    private val fileRepository: LearningFileRepository,
) {
    suspend operator fun invoke(documentId: String): Result<Unit> {
        if (documentId.isBlank()) {
            return Result.failure(
                LearningException(
                    code = LearningErrorCode.INVALID_ARGUMENT,
                    message = "Mã tài liệu không hợp lệ.",
                )
            )
        }

        val item = documentRepository.get(documentId).getOrElse { return Result.failure(it) }
        if (fileRepository.managesMetadata) {
            val expectedVersion = if (item.status == DocumentStatus.DELETING) item.version - 1 else item.version
            return fileRepository.delete(DocumentRef(documentId, item.storagePath, FileScope.PRIVATE), expectedVersion)
        }
        val deletingItem = documentRepository.requestDelete(documentId)
            .getOrElse { return Result.failure(it) }

        val hasReferences = documentRepository.hasExternalReferences(documentId)
            .getOrElse { return Result.failure(it) }
        if (hasReferences) {
            return Result.failure(
                LearningException(
                    code = LearningErrorCode.INVALID_ARGUMENT,
                    message = "Tài liệu đang được tham chiếu ở học phần khác nên không thể xóa.",
                )
            )
        }

        val ref = DocumentRef(
            documentId = deletingItem.documentId,
            storagePath = deletingItem.storagePath,
            scope = FileScope.PRIVATE,
        )
        fileRepository.delete(ref).onFailure { error ->
            val storageCode = (error as? StorageException)?.code
            val mappedCode = when (storageCode) {
                "UNAUTHENTICATED" -> LearningErrorCode.UNAUTHENTICATED
                "PERMISSION_DENIED" -> LearningErrorCode.PERMISSION_DENIED
                "INVALID_ARGUMENT" -> LearningErrorCode.INVALID_ARGUMENT
                "NOT_FOUND" -> LearningErrorCode.NOT_FOUND
                "RESOURCE_EXHAUSTED" -> LearningErrorCode.RESOURCE_EXHAUSTED
                else -> LearningErrorCode.UNAVAILABLE
            }
            return Result.failure(
                LearningException(
                    code = mappedCode,
                    message = error.message ?: "Không thể xóa dữ liệu tệp.",
                )
            )
        }

        return documentRepository.finalizeDelete(item.documentId)
    }
}
