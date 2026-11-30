package vn.hcmus.uniflow.feature.learning.domain.usecase

import java.util.UUID
import vn.hcmus.uniflow.feature.learning.domain.model.QuizAttempt
import vn.hcmus.uniflow.feature.learning.domain.model.QuizSet
import vn.hcmus.uniflow.feature.learning.domain.repository.LearningRepository

class SaveQuizSetUseCase(
    private val learningRepository: LearningRepository,
) {
    suspend operator fun invoke(quizSet: QuizSet): Result<QuizSet> {
        val validated = QuizValidator.validateQuizSet(quizSet.title, quizSet.questions)
        if (validated.isFailure) {
            return Result.failure(validated.exceptionOrNull()!!)
        }
        val (cleanTitle, cleanQuestions) = validated.getOrThrow()
        return learningRepository.upsertQuizSet(
            quizSet.copy(
                title = cleanTitle,
                questions = cleanQuestions,
            )
        )
    }
}

class DeleteQuizSetUseCase(
    private val learningRepository: LearningRepository,
) {
    suspend operator fun invoke(quizId: String): Result<Unit> =
        learningRepository.deleteQuizSet(quizId)
}

class SubmitQuizAttemptUseCase(
    private val learningRepository: LearningRepository,
    private val clock: () -> Long = { System.currentTimeMillis() },
    private val idGenerator: () -> String = { "attempt_${UUID.randomUUID()}" },
) {
    suspend operator fun invoke(
        quizSet: QuizSet,
        answers: Map<String, String>,
        durationSeconds: Long,
        requestId: String = "req_quiz_${UUID.randomUUID()}",
    ): Result<QuizAttempt> {
        val score = QuizScoreCalculator.calculate(
            questions = quizSet.questions,
            answers = answers,
        )
        val attempt = QuizAttempt(
            attemptId = idGenerator(),
            requestId = requestId,
            ownerUid = quizSet.ownerUid,
            courseId = quizSet.courseId,
            quizId = quizSet.quizId,
            quizTitle = quizSet.title,
            answers = answers,
            correctCount = score.correctCount,
            wrongCount = score.wrongCount,
            unansweredCount = score.unansweredCount,
            totalQuestions = score.totalQuestions,
            scorePercent = score.scorePercent,
            durationSeconds = durationSeconds.coerceAtLeast(0L),
            completedAt = clock(),
        )
        return learningRepository.submitQuizAttempt(attempt)
    }
}
