package vn.hcmus.uniflow.feature.learning.domain.usecase

import vn.hcmus.uniflow.feature.learning.domain.model.QuizQuestion
import vn.hcmus.uniflow.feature.learning.domain.model.QuizScoreResult

object QuizScoreCalculator {
    fun calculate(
        questions: List<QuizQuestion>,
        answers: Map<String, String>,
    ): QuizScoreResult {
        val total = questions.size
        if (total == 0) {
            return QuizScoreResult(
                correctCount = 0,
                wrongCount = 0,
                unansweredCount = 0,
                totalQuestions = 0,
                scorePercent = 0,
            )
        }

        var correct = 0
        var wrong = 0
        var unanswered = 0

        for (question in questions) {
            val selected = answers[question.questionId]?.trim()
            when {
                selected.isNullOrEmpty() -> unanswered++
                selected == question.correctAnswer.trim() -> correct++
                else -> wrong++
            }
        }

        val percent = ((correct * 100) / total).coerceIn(0, 100)
        return QuizScoreResult(
            correctCount = correct,
            wrongCount = wrong,
            unansweredCount = unanswered,
            totalQuestions = total,
            scorePercent = percent,
        )
    }
}
