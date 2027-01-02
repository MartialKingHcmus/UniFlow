package vn.hcmus.uniflow.feature.learning.domain.usecase

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import vn.hcmus.uniflow.feature.learning.domain.model.DocumentItem
import vn.hcmus.uniflow.feature.learning.domain.model.LearningErrorCode
import vn.hcmus.uniflow.feature.learning.domain.model.LearningException
import vn.hcmus.uniflow.feature.learning.domain.repository.DocumentRepository

class ObserveDocumentsUseCase(
    private val documentRepository: DocumentRepository,
) {
    operator fun invoke(courseId: String): Flow<Result<List<DocumentItem>>> {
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
        return documentRepository.observeReadyDocuments(courseId)
    }
}
