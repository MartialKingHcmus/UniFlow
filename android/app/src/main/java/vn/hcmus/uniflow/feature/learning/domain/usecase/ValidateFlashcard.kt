package vn.hcmus.uniflow.feature.learning.domain.usecase

import vn.hcmus.uniflow.feature.learning.domain.model.FlashcardItem
import vn.hcmus.uniflow.feature.learning.domain.model.LearningErrorCode
import vn.hcmus.uniflow.feature.learning.domain.model.LearningException
import vn.hcmus.uniflow.feature.learning.domain.model.StudyLimits

fun validateFlashcardItem(card: FlashcardItem, index: Int? = null): Result<FlashcardItem> {
    val label = if (index != null) "Thẻ #${index + 1}" else "Thẻ"
    val front = card.front.trim()
    val back = card.back.trim()
    if (front.isEmpty()) {
        return Result.failure(
            LearningException(
                code = LearningErrorCode.INVALID_ARGUMENT,
                message = "$label thiếu mặt trước.",
            )
        )
    }
    if (back.isEmpty()) {
        return Result.failure(
            LearningException(
                code = LearningErrorCode.INVALID_ARGUMENT,
                message = "$label thiếu mặt sau.",
            )
        )
    }
    if (front.length > StudyLimits.MAX_CARD_TEXT_LENGTH) {
        return Result.failure(
            LearningException(
                code = LearningErrorCode.INVALID_ARGUMENT,
                message = "$label có mặt trước vượt quá ${StudyLimits.MAX_CARD_TEXT_LENGTH} ký tự.",
            )
        )
    }
    if (back.length > StudyLimits.MAX_CARD_TEXT_LENGTH) {
        return Result.failure(
            LearningException(
                code = LearningErrorCode.INVALID_ARGUMENT,
                message = "$label có mặt sau vượt quá ${StudyLimits.MAX_CARD_TEXT_LENGTH} ký tự.",
            )
        )
    }
    return Result.success(card.copy(front = front, back = back))
}

fun validateFlashcardSet(
    title: String,
    cards: List<FlashcardItem>,
): Result<Pair<String, List<FlashcardItem>>> {
    val cleanTitle = title.trim()
    if (cleanTitle.isEmpty()) {
        return Result.failure(
            LearningException(
                code = LearningErrorCode.INVALID_ARGUMENT,
                message = "Tiêu đề bộ thẻ không được để trống.",
            )
        )
    }
    if (cleanTitle.length > StudyLimits.MAX_SET_TITLE_LENGTH) {
        return Result.failure(
            LearningException(
                code = LearningErrorCode.INVALID_ARGUMENT,
                message = "Tiêu đề bộ thẻ tối đa ${StudyLimits.MAX_SET_TITLE_LENGTH} ký tự.",
            )
        )
    }
    if (cards.isEmpty()) {
        return Result.failure(
            LearningException(
                code = LearningErrorCode.INVALID_ARGUMENT,
                message = "Bộ thẻ cần ít nhất 1 thẻ hợp lệ.",
            )
        )
    }
    val normalized = mutableListOf<FlashcardItem>()
    cards.forEachIndexed { idx, card ->
        val validated = validateFlashcardItem(card, index = idx)
        if (validated.isFailure) {
            return Result.failure(validated.exceptionOrNull()!!)
        }
        normalized.add(validated.getOrThrow())
    }
    return Result.success(cleanTitle to normalized)
}
