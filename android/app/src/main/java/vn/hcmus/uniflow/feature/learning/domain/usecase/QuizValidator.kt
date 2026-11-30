package vn.hcmus.uniflow.feature.learning.domain.usecase

import java.util.Locale
import vn.hcmus.uniflow.feature.learning.domain.model.LearningErrorCode
import vn.hcmus.uniflow.feature.learning.domain.model.LearningException
import vn.hcmus.uniflow.feature.learning.domain.model.QuizQuestion
import vn.hcmus.uniflow.feature.learning.domain.model.QuizQuestionType
import vn.hcmus.uniflow.feature.learning.domain.model.StudyLimits

object QuizValidator {
    fun validateQuestion(question: QuizQuestion, index: Int? = null): Result<QuizQuestion> {
        val label = if (index != null) "Câu #${index + 1}" else "Câu hỏi"
        val cleanQuestion = question.question.trim()
        val cleanTopic = question.topic.trim()
        val cleanExplanation = question.explanation.trim()
        val cleanCorrect = question.correctAnswer.trim()
        val cleanOptions = question.options.map { it.trim() }

        if (cleanQuestion.isEmpty()) {
            return invalid("$label: nội dung câu hỏi không được để trống.")
        }
        if (cleanQuestion.length > StudyLimits.MAX_QUESTION_TEXT_LENGTH) {
            return invalid("$label: câu hỏi tối đa ${StudyLimits.MAX_QUESTION_TEXT_LENGTH} ký tự.")
        }
        if (cleanTopic.isEmpty()) {
            return invalid("$label: chủ đề (topic) không được để trống.")
        }
        if (cleanTopic.length > StudyLimits.MAX_TOPIC_LENGTH) {
            return invalid("$label: chủ đề tối đa ${StudyLimits.MAX_TOPIC_LENGTH} ký tự.")
        }
        if (cleanExplanation.length > StudyLimits.MAX_EXPLANATION_LENGTH) {
            return invalid("$label: giải thích tối đa ${StudyLimits.MAX_EXPLANATION_LENGTH} ký tự.")
        }
        if (cleanOptions.any { it.isEmpty() }) {
            return invalid("$label: các lựa chọn không được để trống.")
        }
        if (cleanOptions.any { it.length > StudyLimits.MAX_OPTION_TEXT_LENGTH }) {
            return invalid("$label: lựa chọn tối đa ${StudyLimits.MAX_OPTION_TEXT_LENGTH} ký tự.")
        }

        when (question.type) {
            QuizQuestionType.MCQ -> {
                if (cleanOptions.size < StudyLimits.MIN_MCQ_OPTIONS || cleanOptions.size > StudyLimits.MAX_MCQ_OPTIONS) {
                    return invalid(
                        "$label: câu trắc nghiệm cần từ ${StudyLimits.MIN_MCQ_OPTIONS} đến ${StudyLimits.MAX_MCQ_OPTIONS} lựa chọn."
                    )
                }
            }
            QuizQuestionType.TRUE_FALSE -> {
                if (cleanOptions.size != StudyLimits.TRUE_FALSE_OPTION_COUNT) {
                    return invalid("$label: câu Đúng/Sai phải có đúng 2 lựa chọn.")
                }
            }
        }

        val normalizedSet = cleanOptions.map { it.lowercase(Locale.ROOT) }.toSet()
        if (normalizedSet.size != cleanOptions.size) {
            return invalid("$label: không được có các lựa chọn trùng nhau.")
        }

        if (cleanCorrect.isEmpty() || cleanOptions.none { it == cleanCorrect }) {
            return invalid("$label: đáp án đúng phải nằm trong danh sách lựa chọn.")
        }

        return Result.success(
            question.copy(
                question = cleanQuestion,
                options = cleanOptions,
                correctAnswer = cleanCorrect,
                explanation = cleanExplanation,
                topic = cleanTopic,
                sourceRef = question.sourceRef?.trim()?.ifBlank { null },
            )
        )
    }

    fun validateQuizSet(
        title: String,
        questions: List<QuizQuestion>,
    ): Result<Pair<String, List<QuizQuestion>>> {
        val cleanTitle = title.trim()
        if (cleanTitle.isEmpty()) {
            return invalid("Tiêu đề bộ quiz không được để trống.")
        }
        if (cleanTitle.length > StudyLimits.MAX_SET_TITLE_LENGTH) {
            return invalid("Tiêu đề bộ quiz tối đa ${StudyLimits.MAX_SET_TITLE_LENGTH} ký tự.")
        }
        if (questions.isEmpty()) {
            return invalid("Bộ quiz cần ít nhất 1 câu hỏi hợp lệ.")
        }
        val validatedQuestions = mutableListOf<QuizQuestion>()
        questions.forEachIndexed { idx, q ->
            val result = validateQuestion(q, index = idx)
            if (result.isFailure) {
                return Result.failure(result.exceptionOrNull()!!)
            }
            validatedQuestions.add(result.getOrThrow())
        }
        return Result.success(cleanTitle to validatedQuestions)
    }

    private fun <T> invalid(message: String): Result<T> = Result.failure(
        LearningException(
            code = LearningErrorCode.INVALID_ARGUMENT,
            message = message,
        )
    )
}
