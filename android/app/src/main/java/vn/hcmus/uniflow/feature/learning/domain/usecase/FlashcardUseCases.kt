package vn.hcmus.uniflow.feature.learning.domain.usecase

import vn.hcmus.uniflow.feature.learning.domain.model.FlashcardSet
import vn.hcmus.uniflow.feature.learning.domain.model.FlashcardStatus
import vn.hcmus.uniflow.feature.learning.domain.repository.LearningRepository

class SaveFlashcardSetUseCase(
    private val learningRepository: LearningRepository,
) {
    suspend operator fun invoke(set: FlashcardSet): Result<FlashcardSet> {
        val validated = validateFlashcardSet(set.title, set.cards)
        if (validated.isFailure) {
            return Result.failure(validated.exceptionOrNull()!!)
        }
        val (cleanTitle, cleanCards) = validated.getOrThrow()
        return learningRepository.upsertFlashcardSet(
            set.copy(
                title = cleanTitle,
                cards = cleanCards,
            )
        )
    }
}

class UpdateFlashcardStatusUseCase(
    private val learningRepository: LearningRepository,
) {
    suspend operator fun invoke(
        setId: String,
        cardId: String,
        status: FlashcardStatus,
    ): Result<FlashcardSet> = learningRepository.updateFlashcardStatus(
        setId = setId,
        cardId = cardId,
        status = status,
    )
}

class DeleteFlashcardSetUseCase(
    private val learningRepository: LearningRepository,
) {
    suspend operator fun invoke(setId: String): Result<Unit> =
        learningRepository.deleteFlashcardSet(setId)
}
