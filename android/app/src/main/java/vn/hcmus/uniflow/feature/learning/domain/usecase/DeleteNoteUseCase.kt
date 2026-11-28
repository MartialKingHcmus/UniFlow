package vn.hcmus.uniflow.feature.learning.domain.usecase

import vn.hcmus.uniflow.feature.learning.domain.model.LearningErrorCode
import vn.hcmus.uniflow.feature.learning.domain.model.LearningException
import vn.hcmus.uniflow.feature.learning.domain.repository.LearningRepository

class DeleteNoteUseCase(
    private val learningRepository: LearningRepository,
) {
    suspend operator fun invoke(noteId: String): Result<Unit> {
        if (noteId.isBlank()) {
            return Result.failure(
                LearningException(
                    code = LearningErrorCode.INVALID_ARGUMENT,
                    message = "Mã ghi chú không hợp lệ.",
                )
            )
        }
        return learningRepository.deleteNote(noteId)
    }
}
