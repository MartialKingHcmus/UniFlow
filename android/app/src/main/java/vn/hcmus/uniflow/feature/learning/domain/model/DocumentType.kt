package vn.hcmus.uniflow.feature.learning.domain.model

import java.util.Locale

enum class DocumentType(val displayLabel: String) {
    PDF("PDF"),
    IMAGE("Ảnh"),
    TEXT("Văn bản"),
    OFFICE("Khác"),
    OTHER("Khác"),
}

fun documentTypeFromMime(mimeType: String): DocumentType {
    val normalized = mimeType.trim().lowercase(Locale.ROOT)
    return when {
        normalized == "application/pdf" -> DocumentType.PDF
        normalized.startsWith("image/") -> DocumentType.IMAGE
        normalized == "text/plain" || normalized == "text/csv" || normalized == "text/comma-separated-values" ->
            DocumentType.TEXT
        normalized in OFFICE_MIME_TYPES -> DocumentType.OFFICE
        else -> DocumentType.OTHER
    }
}

private val OFFICE_MIME_TYPES = setOf(
    "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
    "application/vnd.openxmlformats-officedocument.presentationml.presentation",
    "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
)
