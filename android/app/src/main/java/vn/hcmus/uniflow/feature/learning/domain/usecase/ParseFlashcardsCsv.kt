package vn.hcmus.uniflow.feature.learning.domain.usecase

import java.util.UUID
import vn.hcmus.uniflow.feature.learning.domain.model.FlashcardItem
import vn.hcmus.uniflow.feature.learning.domain.model.LearningErrorCode
import vn.hcmus.uniflow.feature.learning.domain.model.LearningException

/**
 * Pure CSV parser for manual P0 flashcard import (`front,back` per line).
 * Supports optional quoted fields and skips blank lines.
 */
fun parseFlashcardsCsv(
    csvText: String,
    idGenerator: () -> String = { "card_${UUID.randomUUID()}" },
): Result<List<FlashcardItem>> {
    val lines = csvText.replace("\r\n", "\n").split('\n')
    val items = mutableListOf<FlashcardItem>()

    lines.forEachIndexed { idx, rawLine ->
        val trimmed = rawLine.trim()
        if (trimmed.isEmpty()) return@forEachIndexed

        val cols = parseCsvLine(trimmed)
        if (cols.size < 2) {
            return Result.failure(
                LearningException(
                    code = LearningErrorCode.INVALID_ARGUMENT,
                    message = "Dòng ${idx + 1} không đúng định dạng CSV (cần: Mặt trước, Mặt sau).",
                )
            )
        }
        val front = cols[0].trim()
        val back = cols[1].trim()
        // Skip header line like "front,back" or "Mặt trước,Mặt sau"
        if (idx == 0 && (
                (front.equals("front", ignoreCase = true) && back.equals("back", ignoreCase = true)) ||
                    (front.equals("mặt trước", ignoreCase = true) && back.equals("mặt sau", ignoreCase = true))
                )
        ) {
            return@forEachIndexed
        }
        val card = FlashcardItem(
            cardId = idGenerator(),
            front = front,
            back = back,
        )
        val validated = validateFlashcardItem(card, index = items.size)
        if (validated.isFailure) {
            return Result.failure(validated.exceptionOrNull()!!)
        }
        items.add(validated.getOrThrow())
    }

    if (items.isEmpty()) {
        return Result.failure(
            LearningException(
                code = LearningErrorCode.INVALID_ARGUMENT,
                message = "Không tìm thấy thẻ hợp lệ nào trong nội dung CSV.",
            )
        )
    }
    return Result.success(items)
}

private fun parseCsvLine(line: String): List<String> {
    val result = mutableListOf<String>()
    val current = StringBuilder()
    var inQuotes = false
    var i = 0
    while (i < line.length) {
        val ch = line[i]
        when {
            ch == '"' -> {
                if (inQuotes && i + 1 < line.length && line[i + 1] == '"') {
                    current.append('"')
                    i++
                } else {
                    inQuotes = !inQuotes
                }
            }
            ch == ',' && !inQuotes -> {
                result.add(current.toString())
                current.clear()
            }
            else -> current.append(ch)
        }
        i++
    }
    result.add(current.toString())
    return result
}
