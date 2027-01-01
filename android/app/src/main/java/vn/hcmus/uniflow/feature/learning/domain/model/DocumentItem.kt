package vn.hcmus.uniflow.feature.learning.domain.model

enum class DocumentVisibility {
    PRIVATE,
    PROJECT,
}

data class DocumentItem(
    val documentId: String,
    val ownerUid: String,
    val courseId: String,
    val projectId: String? = null,
    val fileName: String,
    val storagePath: String,
    val mimeType: String,
    val sizeBytes: Long,
    val visibility: DocumentVisibility = DocumentVisibility.PRIVATE,
    val status: DocumentStatus,
    val version: Int = 1,
    val createdAt: Long,
    val updatedAt: Long,
    val schemaVersion: Int = 1,
    val sourceVersionId: String? = null,
) {
    val type: DocumentType
        get() = documentTypeFromMime(mimeType)
}
