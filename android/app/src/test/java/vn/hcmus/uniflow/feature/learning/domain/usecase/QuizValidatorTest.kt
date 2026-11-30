package vn.hcmus.uniflow.feature.learning.domain.usecase

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import vn.hcmus.uniflow.feature.learning.domain.model.LearningErrorCode
import vn.hcmus.uniflow.feature.learning.domain.model.LearningException
import vn.hcmus.uniflow.feature.learning.domain.model.QuizQuestion
import vn.hcmus.uniflow.feature.learning.domain.model.QuizQuestionType

class QuizValidatorTest {
    @Test
    fun `rejects question when correctAnswer is not in options`() {
        val question = QuizQuestion(
            questionId = "q1",
            type = QuizQuestionType.MCQ,
            question = "Capital of Vietnam?",
            options = listOf("Hà Nội", "TP.HCM"),
            correctAnswer = "Đà Nẵng",
            explanation = "",
            topic = "Geo",
        )
        val result = QuizValidator.validateQuestion(question)
        assertTrue(result.isFailure)
        assertEquals(
            LearningErrorCode.INVALID_ARGUMENT,
            (result.exceptionOrNull() as LearningException).code,
        )
    }

    @Test
    fun `rejects duplicate options ignoring case and whitespace`() {
        val question = QuizQuestion(
            questionId = "q1",
            type = QuizQuestionType.MCQ,
            question = "Duplicate test",
            options = listOf("Compose", " compose "),
            correctAnswer = "Compose",
            explanation = "",
            topic = "UI",
        )
        val result = QuizValidator.validateQuestion(question)
        assertTrue(result.isFailure)
    }

    @Test
    fun `rejects missing required fields and wrong option count`() {
        val blankTopic = QuizQuestion(
            questionId = "q1",
            type = QuizQuestionType.TRUE_FALSE,
            question = "Valid question",
            options = listOf("Đúng", "Sai"),
            correctAnswer = "Đúng",
            explanation = "",
            topic = "   ",
        )
        assertTrue(QuizValidator.validateQuestion(blankTopic).isFailure)

        val wrongTrueFalseCount = blankTopic.copy(
            topic = "Topic",
            options = listOf("Đúng", "Sai", "Khác"),
        )
        assertTrue(QuizValidator.validateQuestion(wrongTrueFalseCount).isFailure)

        assertTrue(QuizValidator.validateQuizSet("Quiz", emptyList()).isFailure)
    }

    @Test
    fun `accepts valid mcq and true false quiz set`() {
        val questions = listOf(
            QuizQuestion(
                questionId = "q1",
                type = QuizQuestionType.MCQ,
                question = "  UDF là gì?  ",
                options = listOf(" Một chiều ", " Hai chiều "),
                correctAnswer = "Một chiều",
                explanation = "  Giải thích  ",
                topic = "  Compose ",
            ),
            QuizQuestion(
                questionId = "q2",
                type = QuizQuestionType.TRUE_FALSE,
                question = "Kotlin null-safe?",
                options = listOf("Đúng", "Sai"),
                correctAnswer = "Đúng",
                explanation = "",
                topic = "Kotlin",
            ),
        )
        val result = QuizValidator.validateQuizSet("  Bộ quiz 1  ", questions)
        assertTrue(result.isSuccess)
        val (cleanTitle, cleanQuestions) = result.getOrThrow()
        assertEquals("Bộ quiz 1", cleanTitle)
        assertEquals("UDF là gì?", cleanQuestions[0].question)
        assertEquals("Compose", cleanQuestions[0].topic)
    }
}
