package vn.hcmus.uniflow.feature.learning.domain.usecase

import java.text.Normalizer
import java.util.Locale
import vn.hcmus.uniflow.feature.learning.domain.model.CourseSummary

private val VIETNAMESE_LOCALE: Locale = Locale.forLanguageTag("vi")
private val COMBINING_MARKS_REGEX = Regex("\\p{Mn}+")

/**
 * Filters courses by matching [query] against course title or code.
 * Diacritic-sensitive queries match exact Vietnamese marks (case-insensitive);
 * unaccented queries match folded Vietnamese text so both input styles work.
 */
fun filterCourses(
    courses: List<CourseSummary>,
    query: String,
): List<CourseSummary> {
    val trimmed = query.trim()
    if (trimmed.isEmpty()) return courses

    val normalizedQuery = normalizeText(trimmed)
    val foldedQuery = foldVietnameseDiacritics(normalizedQuery)
    val queryHasDiacritics = normalizedQuery != foldedQuery

    return courses.filter { summary ->
        val normalizedTitle = normalizeText(summary.course.title)
        val normalizedCode = normalizeText(summary.course.code)
        if (queryHasDiacritics) {
            normalizedTitle.contains(normalizedQuery) || normalizedCode.contains(normalizedQuery)
        } else {
            foldVietnameseDiacritics(normalizedTitle).contains(foldedQuery) ||
                foldVietnameseDiacritics(normalizedCode).contains(foldedQuery)
        }
    }
}

private fun normalizeText(input: String): String {
    return Normalizer.normalize(input, Normalizer.Form.NFC).lowercase(VIETNAMESE_LOCALE)
}

private fun foldVietnameseDiacritics(input: String): String {
    val replacedD = input.replace('đ', 'd').replace('Đ', 'd')
    val decomposed = Normalizer.normalize(replacedD, Normalizer.Form.NFD)
    return COMBINING_MARKS_REGEX.replace(decomposed, "")
}
