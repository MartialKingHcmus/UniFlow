package vn.hcmus.uniflow.feature.learning.domain.usecase

import vn.hcmus.uniflow.feature.learning.domain.model.NoteLimits

private val LINE_PREFIX_REGEX = Regex("^\\s*(?:#{1,6}\\s+|[-*+]\\s+|\\d+\\.\\s+|>\\s+)")
private val MULTI_WHITESPACE_REGEX = Regex("\\s+")

fun makeExcerpt(
    content: String,
    maxChars: Int = NoteLimits.DEFAULT_EXCERPT_LENGTH,
): String {
    if (maxChars <= 0 || content.isBlank()) return ""

    val cleaned = content.lineSequence()
        .map { it.trim() }
        .filter { !it.startsWith("```") }
        .map { LINE_PREFIX_REGEX.replace(it, "") }
        .joinToString(" ")
        .replace("**", "")
        .replace("__", "")
        .replace("*", "")
        .replace("_", "")
        .replace("`", "")
        .let { MULTI_WHITESPACE_REGEX.replace(it, " ").trim() }

    if (cleaned.length <= maxChars) return cleaned
    if (maxChars <= 1) return cleaned.take(maxChars)
    return cleaned.take(maxChars - 1).trimEnd() + "…"
}
