package vn.hcmus.uniflow.feature.learning.domain.usecase

import vn.hcmus.uniflow.feature.learning.domain.model.LearningErrorCode
import vn.hcmus.uniflow.feature.learning.domain.model.LearningException
import vn.hcmus.uniflow.feature.learning.domain.model.NoteDraft
import vn.hcmus.uniflow.feature.learning.domain.model.NoteLimits

fun validateNote(
    draft: NoteDraft,
    maxTitleLength: Int = NoteLimits.MAX_TITLE_LENGTH,
    maxContentLength: Int = NoteLimits.MAX_CONTENT_LENGTH,
): Result<NoteDraft> {
    if (draft.courseId.isBlank() || draft.noteId.isBlank()) {
        return Result.failure(
            LearningException(
                code = LearningErrorCode.INVALID_ARGUMENT,
                message = "Thông tin ghi chú không hợp lệ.",
            )
        )
    }

    val trimmedTitle = draft.title.trim()
    val trimmedContent = draft.content.trim()

    if (trimmedTitle.isEmpty() && trimmedContent.isEmpty()) {
        return Result.failure(
            LearningException(
                code = LearningErrorCode.INVALID_ARGUMENT,
                message = "Ghi chú không được để trống cả tiêu đề và nội dung.",
            )
        )
    }

    if (trimmedTitle.length > maxTitleLength) {
        return Result.failure(
            LearningException(
                code = LearningErrorCode.INVALID_ARGUMENT,
                message = "Tiêu đề không được vượt quá $maxTitleLength ký tự.",
            )
        )
    }

    if (draft.content.length > maxContentLength) {
        return Result.failure(
            LearningException(
                code = LearningErrorCode.INVALID_ARGUMENT,
                message = "Nội dung không được vượt quá $maxContentLength ký tự.",
            )
        )
    }

    val finalTitle = deriveTitle(trimmedTitle, trimmedContent, maxTitleLength)
    return Result.success(
        draft.copy(
            title = finalTitle,
            content = draft.content.trimEnd(),
        )
    )
}
