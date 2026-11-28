package vn.hcmus.uniflow.feature.learning.domain.usecase

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import vn.hcmus.uniflow.feature.learning.domain.model.LearningErrorCode
import vn.hcmus.uniflow.feature.learning.domain.model.LearningException
import vn.hcmus.uniflow.feature.learning.domain.model.NoteItem
import vn.hcmus.uniflow.feature.learning.domain.repository.LearningRepository

class ObserveNotesUseCase(
    private val learningRepository: LearningRepository,
) {
    operator fun invoke(courseId: String): Flow<Result<List<NoteItem>>> {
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
        return learningRepository.observeNotes(courseId)
    }

    fun observePendingCount(courseId: String): Flow<Result<Int>> {
        if (courseId.isBlank()) return flowOf(Result.success(0))
        return learningRepository.observePendingSyncCount(courseId)
    }
}
