package vn.hcmus.uniflow.feature.learning.domain.usecase

import vn.hcmus.uniflow.feature.learning.domain.model.DocumentLimits
import vn.hcmus.uniflow.feature.learning.domain.model.LearningErrorCode
import vn.hcmus.uniflow.feature.learning.domain.model.LearningException

private val FORBIDDEN_FILE_NAME_CHARS = charArrayOf('/', '\\', ':', '*', '?', '"', '<', '>', '|', '\u0000')

fun validateFileName(name: String): Result<String> {
    val trimmed = name.trim()
    if (trimmed.isEmpty()) {
        return Result.failure(
            LearningException(
                code = LearningErrorCode.INVALID_ARGUMENT,
                message = "Tên tệp không được để trống.",
            )
        )
    }
    if (trimmed == "." || trimmed == "..") {
        return Result.failure(
            LearningException(
                code = LearningErrorCode.INVALID_ARGUMENT,
                message = "Tên tệp không hợp lệ.",
            )
        )
    }
    if (trimmed.length > DocumentLimits.MAX_FILE_NAME_LENGTH) {
        return Result.failure(
            LearningException(
                code = LearningErrorCode.INVALID_ARGUMENT,
                message = "Tên tệp không được vượt quá ${DocumentLimits.MAX_FILE_NAME_LENGTH} ký tự.",
            )
        )
    }
    if (trimmed.any { it in FORBIDDEN_FILE_NAME_CHARS || it.code < 32 }) {
        return Result.failure(
            LearningException(
                code = LearningErrorCode.INVALID_ARGUMENT,
                message = "Tên tệp chứa ký tự không hợp lệ (/ \\ : * ? \" < > |).",
            )
        )
    }
    return Result.success(trimmed)
}
