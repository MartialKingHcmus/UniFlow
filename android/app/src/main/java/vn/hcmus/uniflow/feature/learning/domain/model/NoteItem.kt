package vn.hcmus.uniflow.feature.learning.domain.model

data class NoteItem(
    val noteId: String,
    val ownerUid: String,
    val courseId: String,
    val documentId: String? = null,
    val title: String,
    val content: String,
    val syncState: SyncState = SyncState.CONFIRMED,
    val pendingDelete: Boolean = false,
    val createdAt: Long,
    val updatedAt: Long,
    val version: Int = 1,
    val schemaVersion: Int = 1,
)
