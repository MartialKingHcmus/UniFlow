package vn.hcmus.uniflow.feature.learning.domain.model

enum class QuizQuestionType {
    MCQ,
    TRUE_FALSE,
}

data class QuizQuestion(
    val questionId: String,
    val type: QuizQuestionType,
    val question: String,
    val options: List<String>,
    val correctAnswer: String,
    val explanation: String,
    val topic: String,
    val sourceRef: String? = null,
)

data class QuizSet(
    val quizId: String,
    val ownerUid: String,
    val courseId: String,
    val documentId: String? = null,
    val title: String,
    val questions: List<QuizQuestion>,
    val createdAt: Long,
    val updatedAt: Long,
)

data class QuizScoreResult(
    val correctCount: Int,
    val wrongCount: Int,
    val unansweredCount: Int,
    val totalQuestions: Int,
    val scorePercent: Int,
)

data class QuizAttempt(
    val attemptId: String,
    val requestId: String,
    val ownerUid: String,
    val courseId: String,
    val quizId: String,
    val quizTitle: String,
    val answers: Map<String, String>,
    val correctCount: Int,
    val wrongCount: Int,
    val unansweredCount: Int,
    val totalQuestions: Int,
    val scorePercent: Int,
    val durationSeconds: Long,
    val completedAt: Long,
)
