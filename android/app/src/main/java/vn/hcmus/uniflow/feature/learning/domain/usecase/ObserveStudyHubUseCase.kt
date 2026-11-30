package vn.hcmus.uniflow.feature.learning.domain.usecase

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import vn.hcmus.uniflow.feature.learning.domain.model.FlashcardSet
import vn.hcmus.uniflow.feature.learning.domain.model.LearningHistoryEntry
import vn.hcmus.uniflow.feature.learning.domain.model.QuizAttempt
import vn.hcmus.uniflow.feature.learning.domain.model.QuizSet
import vn.hcmus.uniflow.feature.learning.domain.repository.LearningRepository

data class StudyHubData(
    val flashcardSets: List<FlashcardSet>,
    val quizSets: List<QuizSet>,
    val quizAttempts: List<QuizAttempt>,
    val history: List<LearningHistoryEntry>,
)

class ObserveStudyHubUseCase(
    private val learningRepository: LearningRepository,
) {
    operator fun invoke(courseId: String): Flow<Result<StudyHubData>> = combine(
        learningRepository.observeFlashcardSets(courseId),
        learningRepository.observeQuizSets(courseId),
        learningRepository.observeQuizAttempts(courseId),
        learningRepository.observeLearningHistory(courseId),
    ) { flashcardsResult, quizzesResult, attemptsResult, historyResult ->
        val firstFailure = listOf(flashcardsResult, quizzesResult, attemptsResult, historyResult)
            .firstOrNull { it.isFailure }
            ?.exceptionOrNull()
        if (firstFailure != null) {
            Result.failure(firstFailure)
        } else {
            Result.success(
                StudyHubData(
                    flashcardSets = flashcardsResult.getOrDefault(emptyList()),
                    quizSets = quizzesResult.getOrDefault(emptyList()),
                    quizAttempts = attemptsResult.getOrDefault(emptyList()),
                    history = historyResult.getOrDefault(emptyList()),
                )
            )
        }
    }
}
