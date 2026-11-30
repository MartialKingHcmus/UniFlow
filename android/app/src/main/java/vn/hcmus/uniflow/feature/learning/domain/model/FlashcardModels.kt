package vn.hcmus.uniflow.feature.learning.domain.model

enum class FlashcardStatus {
    NEW,
    REVIEW,
    KNOWN,
}

data class FlashcardItem(
    val cardId: String,
    val front: String,
    val back: String,
    val status: FlashcardStatus = FlashcardStatus.NEW,
)

data class FlashcardSet(
    val setId: String,
    val ownerUid: String,
    val courseId: String,
    val documentId: String? = null,
    val title: String,
    val cards: List<FlashcardItem>,
    val createdAt: Long,
    val updatedAt: Long,
)
