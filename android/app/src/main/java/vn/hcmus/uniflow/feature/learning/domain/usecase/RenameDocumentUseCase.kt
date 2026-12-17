package vn.hcmus.uniflow.feature.learning.domain.usecase

import vn.hcmus.uniflow.feature.learning.domain.model.DocumentItem
import vn.hcmus.uniflow.feature.learning.domain.model.LearningErrorCode
import vn.hcmus.uniflow.feature.learning.domain.model.LearningException
import vn.hcmus.uniflow.feature.learning.domain.repository.DocumentRepository

class RenameDocumentUseCase(
    private val documentRepository: DocumentRepository,
) {
    suspend operator fun invoke(
        documentId: String,
        newFileName: String,
    ): Result<DocumentItem> {
        if (documentId.isBlank()) {
            return Result.failure(
                LearningException(
                    code = LearningErrorCode.INVALID_ARGUMENT,
                    message = "Mã tài liệu không hợp lệ.",
                )
            )
        }
        val validName = validateFileName(newFileName).getOrElse { return Result.failure(it) }
        return documentRepository.rename(documentId, validName)
    }
}
