package vn.hcmus.uniflow.feature.learning.domain.model

enum class LearningHistoryType {
    NOTE_CREATED,
    NOTE_UPDATED,
    QUIZ_COMPLETED,
    FLASHCARD_REVIEWED,
}

data class LearningHistoryEntry(
    val entryId: String,
    val requestId: String,
    val ownerUid: String,
    val courseId: String,
    val type: LearningHistoryType,
    val title: String,
    val summary: String,
    val scorePercent: Int? = null,
    val createdAt: Long,
)
