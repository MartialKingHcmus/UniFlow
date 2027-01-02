package vn.hcmus.uniflow.feature.learning.domain.model

object DocumentLimits {
    // firebase/storage.rules requires size < 20 MiB.
    const val LIMIT_MIB = 20
    const val MAX_FILE_SIZE_BYTES: Long = LIMIT_MIB * 1024L * 1024L - 1L
    const val SIZE_ERROR = "Dung lượng tệp phải nhỏ hơn $LIMIT_MIB MiB."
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
