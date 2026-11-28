package vn.hcmus.uniflow.feature.learning.domain.model

data class NoteDraft(
    val noteId: String,
    val courseId: String,
    val documentId: String? = null,
    val title: String = "",
    val content: String = "",
)
