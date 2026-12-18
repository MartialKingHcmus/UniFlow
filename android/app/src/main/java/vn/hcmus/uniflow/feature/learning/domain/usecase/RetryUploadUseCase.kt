package vn.hcmus.uniflow.feature.learning.domain.usecase

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import vn.hcmus.uniflow.feature.learning.domain.model.LearningErrorCode
import vn.hcmus.uniflow.feature.learning.domain.storage.UploadState

class RetryUploadUseCase(
    private val uploadDocumentUseCase: UploadDocumentUseCase,
) {
    operator fun invoke(
        documentId: String,
        params: UploadDocumentParams,
    ): Flow<UploadDocumentUpdate> {
        if (documentId.isBlank()) {
            return flowOf(
                UploadDocumentUpdate(
                    documentId = "",
                    state = UploadState.Failed(
                        code = LearningErrorCode.INVALID_ARGUMENT.name,
                        message = "Mã tài liệu thử lại không hợp lệ.",
                    ),
                )
            )
        }
        return uploadDocumentUseCase(params.copy(existingDocumentId = documentId))
    }
}
