package vn.hcmus.uniflow.feature.learning.domain.usecase

import org.junit.Assert.assertEquals
import org.junit.Test
import vn.hcmus.uniflow.feature.learning.domain.model.QuizQuestion
import vn.hcmus.uniflow.feature.learning.domain.model.QuizQuestionType

class QuizScoreCalculatorTest {
    @Test
    fun `empty question list returns zero without divide by zero`() {
        val result = QuizScoreCalculator.calculate(
            questions = emptyList(),
            answers = emptyMap(),
        )
        assertEquals(0, result.totalQuestions)
        assertEquals(0, result.correctCount)
        assertEquals(0, result.wrongCount)
        assertEquals(0, result.unansweredCount)
        assertEquals(0, result.scorePercent)
    }

    @Test
    fun `calculates correct wrong and unanswered for mcq and true false`() {
        val questions = listOf(
            QuizQuestion(
                questionId = "q1",
                type = QuizQuestionType.MCQ,
                question = "1 + 1 = ?",
                options = listOf("1", "2", "3"),
                correctAnswer = "2",
                explanation = "",
                topic = "Math",
            ),
            QuizQuestion(
                questionId = "q2",
                type = QuizQuestionType.TRUE_FALSE,
                question = "Kotlin runs on JVM",
                options = listOf("Đúng", "Sai"),
                correctAnswer = "Đúng",
                explanation = "",
                topic = "Kotlin",
            ),
            QuizQuestion(
                questionId = "q3",
                type = QuizQuestionType.MCQ,
                question = "Compose is declarative?",
                options = listOf("Yes", "No"),
                correctAnswer = "Yes",
                explanation = "",
                topic = "Compose",
            ),
            QuizQuestion(
                questionId = "q4",
                type = QuizQuestionType.TRUE_FALSE,
                question = "Unanswered question",
                options = listOf("Đúng", "Sai"),
                correctAnswer = "Sai",
                explanation = "",
                topic = "General",
            ),
        )
        val answers = mapOf(
            "q1" to "2",      // correct
            "q2" to "Đúng",   // correct
            "q3" to "No",     // wrong
            // q4 omitted -> unanswered
        )

        val result = QuizScoreCalculator.calculate(questions, answers)
        assertEquals(4, result.totalQuestions)
        assertEquals(2, result.correctCount)
        assertEquals(1, result.wrongCount)
        assertEquals(1, result.unansweredCount)
        assertEquals(50, result.scorePercent)
    }
}
