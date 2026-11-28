package vn.hcmus.uniflow.feature.learning.domain.model

object DocumentLimits {
    // TBD – chờ nhóm chốt
    const val MAX_FILE_SIZE_BYTES: Long = 25L * 1024L * 1024L
    const val MAX_FILE_NAME_LENGTH: Int = 120

    val ALLOWED_MIME_TYPES: Set<String> = setOf(
        "application/pdf",
        "image/jpeg",
        "image/png",
        "text/plain",
        "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
        "application/vnd.openxmlformats-officedocument.presentationml.presentation",
        "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
        "text/csv",
        "text/comma-separated-values",
    )
}
