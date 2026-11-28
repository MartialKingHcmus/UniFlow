package vn.hcmus.uniflow.feature.learning.domain.usecase

import java.util.Locale
import vn.hcmus.uniflow.feature.learning.domain.model.DocumentLimits
import vn.hcmus.uniflow.feature.learning.domain.model.LearningErrorCode
import vn.hcmus.uniflow.feature.learning.domain.model.LearningException

private val PDF_MAGIC = byteArrayOf(0x25, 0x50, 0x44, 0x46) // %PDF
private val PNG_MAGIC = byteArrayOf(
    0x89.toByte(),
    0x50,
    0x4E,
    0x47,
    0x0D,
    0x0A,
    0x1A,
    0x0A,
)
private val JPEG_MAGIC = byteArrayOf(0xFF.toByte(), 0xD8.toByte(), 0xFF.toByte())

fun validateUpload(
    fileName: String,
    mimeType: String,
    sizeBytes: Long,
    headBytes: ByteArray? = null,
    maxSizeBytes: Long = DocumentLimits.MAX_FILE_SIZE_BYTES,
): Result<Unit> {
    validateFileName(fileName).onFailure { return Result.failure(it) }

    val normalizedMime = mimeType.trim().lowercase(Locale.ROOT)
    if (normalizedMime !in DocumentLimits.ALLOWED_MIME_TYPES) {
        return Result.failure(
            LearningException(
                code = LearningErrorCode.INVALID_ARGUMENT,
                message = "Định dạng tệp không được hỗ trợ.",
            )
        )
    }

    if (sizeBytes <= 0L) {
        return Result.failure(
            LearningException(
                code = LearningErrorCode.INVALID_ARGUMENT,
                message = "Tệp rỗng hoặc không đọc được dung lượng.",
            )
        )
    }

    if (sizeBytes > maxSizeBytes) {
        return Result.failure(
            LearningException(
                code = LearningErrorCode.INVALID_ARGUMENT,
                message = "Dung lượng tệp vượt quá giới hạn ${formatFileSize(maxSizeBytes)}.",
            )
        )
    }

    if (headBytes != null && !matchesMagicBytes(normalizedMime, headBytes)) {
        return Result.failure(
            LearningException(
                code = LearningErrorCode.INVALID_ARGUMENT,
                message = "Nội dung tệp không khớp với định dạng khai báo ($normalizedMime).",
            )
        )
    }

    return Result.success(Unit)
}

private fun matchesMagicBytes(mimeType: String, headBytes: ByteArray): Boolean {
    return when (mimeType) {
        "application/pdf" -> startsWith(headBytes, PDF_MAGIC)
        "image/png" -> startsWith(headBytes, PNG_MAGIC)
        "image/jpeg" -> startsWith(headBytes, JPEG_MAGIC)
        else -> true
    }
}

private fun startsWith(data: ByteArray, prefix: ByteArray): Boolean {
    if (data.size < prefix.size) return false
    return prefix.indices.all { idx -> data[idx] == prefix[idx] }
}
