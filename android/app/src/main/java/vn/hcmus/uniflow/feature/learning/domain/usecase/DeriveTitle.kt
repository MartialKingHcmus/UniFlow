package vn.hcmus.uniflow.feature.learning.domain.usecase

import vn.hcmus.uniflow.feature.learning.domain.model.NoteLimits

private val LEADING_HEADING_OR_LIST = Regex("^\\s*(?:#{1,6}\\s+|[-*+]\\s+|\\d+\\.\\s+)")

fun deriveTitle(
    title: String,
    content: String,
    maxLength: Int = NoteLimits.MAX_TITLE_LENGTH,
): String {
    val safeMax = maxLength.coerceAtLeast(1)
    val trimmedTitle = title.trim()
    if (trimmedTitle.isNotEmpty()) {
        return trimmedTitle.take(safeMax)
    }

    val firstMeaningfulLine = content.lineSequence()
        .map { it.trim() }
        .firstOrNull { it.isNotEmpty() && !it.startsWith("```") }
        .orEmpty()

    if (firstMeaningfulLine.isEmpty()) return ""

    val stripped = LEADING_HEADING_OR_LIST.replace(firstMeaningfulLine, "")
        .replace("**", "")
        .replace("__", "")
        .replace("`", "")
        .trim()
        .ifEmpty { firstMeaningfulLine }

    return stripped.take(safeMax)
}
