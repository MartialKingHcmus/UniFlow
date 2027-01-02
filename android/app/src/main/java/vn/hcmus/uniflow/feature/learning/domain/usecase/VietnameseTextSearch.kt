package vn.hcmus.uniflow.feature.learning.domain.usecase

import java.text.Normalizer
import java.util.Locale

internal val VIETNAMESE_LOCALE: Locale = Locale.forLanguageTag("vi")
private val COMBINING_MARKS_REGEX = Regex("\\p{Mn}+")

internal fun normalizeVietnameseText(input: String): String {
    return Normalizer.normalize(input, Normalizer.Form.NFC).lowercase(VIETNAMESE_LOCALE)
}

internal fun foldVietnameseDiacritics(input: String): String {
    val replacedD = input.replace('đ', 'd').replace('Đ', 'd')
    val decomposed = Normalizer.normalize(replacedD, Normalizer.Form.NFD)
    return COMBINING_MARKS_REGEX.replace(decomposed, "")
}

/**
 * Matches [query] against any of [targets], supporting case-insensitive Vietnamese
 * matching both with diacritics and with unaccented ASCII input.
 */
internal fun matchesVietnameseQuery(
    query: String,
    vararg targets: String,
): Boolean {
    val trimmed = query.trim()
    if (trimmed.isEmpty()) return true

    val normalizedQuery = normalizeVietnameseText(trimmed)
    val foldedQuery = foldVietnameseDiacritics(normalizedQuery)
    val queryHasDiacritics = normalizedQuery != foldedQuery

    return targets.any { target ->
        val normalizedTarget = normalizeVietnameseText(target)
        val spacedTarget = normalizedTarget.replace('_', ' ').replace('-', ' ')
        if (queryHasDiacritics) {
            normalizedTarget.contains(normalizedQuery) || spacedTarget.contains(normalizedQuery)
        } else {
            foldVietnameseDiacritics(normalizedTarget).contains(foldedQuery) ||
                foldVietnameseDiacritics(spacedTarget).contains(foldedQuery)
        }
    }
}
