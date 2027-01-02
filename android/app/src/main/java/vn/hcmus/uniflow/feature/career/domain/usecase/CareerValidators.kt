package vn.hcmus.uniflow.feature.career.domain.usecase

import java.net.URI
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

object CareerValidators {
    private val ISO_DATE_REGEX = Regex("""^(\d{4})-(\d{2})-(\d{2})$""")
    private val WHITESPACE_REGEX = Regex("""\s+""")
    private val VN_TIMEZONE = TimeZone.getTimeZone("Asia/Ho_Chi_Minh")

    fun isValidIsoDate(value: String): Boolean {
        val match = ISO_DATE_REGEX.matchEntire(value.trim()) ?: return false
        val year = match.groupValues[1].toIntOrNull() ?: return false
        val month = match.groupValues[2].toIntOrNull() ?: return false
        val day = match.groupValues[3].toIntOrNull() ?: return false
        if (month !in 1..12) return false
        val maxDay = when (month) {
            1, 3, 5, 7, 8, 10, 12 -> 31
            4, 6, 9, 11 -> 30
            2 -> if (isLeapYear(year)) 29 else 28
            else -> return false
        }
        return day in 1..maxDay
    }

    fun parseIsoDateStartOfDayUtcMs(value: String): Long? {
        val trimmed = value.trim()
        if (!isValidIsoDate(trimmed)) return null
        val parts = trimmed.split("-")
        val year = parts[0].toInt()
        val month = parts[1].toInt()
        val day = parts[2].toInt()
        val calendar = Calendar.getInstance(VN_TIMEZONE, Locale.ROOT).apply {
            clear()
            set(year, month - 1, day, 0, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return calendar.timeInMillis
    }

    fun isValidHttpUrl(url: String): Boolean {
        val trimmed = url.trim()
        if (trimmed.isEmpty()) return false
        return runCatching {
            val uri = URI(trimmed)
            val scheme = uri.scheme?.lowercase(Locale.ROOT)
            val host = uri.host
            (scheme == "http" || scheme == "https") && !host.isNullOrBlank()
        }.getOrDefault(false)
    }

    fun canonicalizeUrl(url: String): String {
        val trimmed = url.trim()
        return runCatching {
            val rawUri = URI(trimmed)
            val scheme = rawUri.scheme?.lowercase(Locale.ROOT) ?: return trimmed
            val host = rawUri.host?.lowercase(Locale.ROOT) ?: return trimmed
            val portPart = if (rawUri.port != -1) ":${rawUri.port}" else ""
            val rawPath = rawUri.rawPath.orEmpty()
            val normalizedPath = when {
                rawPath.isEmpty() -> ""
                rawPath == "/" -> ""
                else -> rawPath.trimEnd('/')
            }
            val queryPart = rawUri.rawQuery?.let { "?$it" }.orEmpty()
            "$scheme://$host$portPart$normalizedPath$queryPart"
        }.getOrDefault(trimmed.substringBefore('#').trimEnd('/'))
    }

    fun normalizeSkillKey(raw: String): String {
        return raw.trim()
            .lowercase(Locale.ROOT)
            .replace(WHITESPACE_REGEX, " ")
    }

    fun parseCommaSeparatedSkills(raw: String): List<String> {
        val seenKeys = mutableSetOf<String>()
        val result = mutableListOf<String>()
        raw.split(",", "\n", ";").forEach { token ->
            val cleaned = token.trim().replace(WHITESPACE_REGEX, " ")
            if (cleaned.isNotEmpty()) {
                val key = normalizeSkillKey(cleaned)
                if (seenKeys.add(key)) {
                    result.add(cleaned)
                }
            }
        }
        return result
    }

    private fun isLeapYear(year: Int): Boolean {
        return (year % 4 == 0 && year % 100 != 0) || (year % 400 == 0)
    }
}
