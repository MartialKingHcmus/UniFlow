package vn.hcmus.uniflow.feature.project.domain

import java.math.BigDecimal
import java.text.ParsePosition
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

enum class InputIssue { REQUIRED, TITLE_LIMIT, TITLE_UNICODE, TITLE_CONTROL, DESCRIPTION_LIMIT, DESCRIPTION_UNICODE, DESCRIPTION_CONTROL, HOURS_LENGTH, HOURS_FORMAT, HOURS_INVALID, HOURS_LIMIT, HOURS_TINY, INVITE_REQUIRED, INVITE_CHARSET, INVITE_LENGTH, CHECKLIST_LIMIT, CHECKLIST_DUPLICATE, DATE_FORMAT, DATE_INVALID, DATE_RANGE }

/** Client feedback mirrors the callable's limits; the server still authorizes every write. */
object ProjectInput {
    const val TITLE_LIMIT = 200
    const val DESCRIPTION_LIMIT = 4000
    const val CHECKLIST_LIMIT = 30
    const val MAX_DATE = 253402300799999L
    fun clean(value: String) = value.trim { it.isWhitespace() || Character.isSpaceChar(it) || it == '\u200B' || it == '\uFEFF' }
    private fun hasVisibleText(value: String) = value.any {
        !it.isWhitespace() && !Character.isSpaceChar(it) && Character.getType(it) != Character.FORMAT.toInt()
    }
    private fun validUnicode(value: String): Boolean {
        var index = 0
        while (index < value.length) {
            val char = value[index++]
            if (Character.isHighSurrogate(char)) {
                if (index >= value.length || !Character.isLowSurrogate(value[index++])) return false
            } else if (Character.isLowSurrogate(char)) return false
        }
        return true
    }
    fun titleError(value: String): InputIssue? = when {
        !hasVisibleText(value) -> InputIssue.REQUIRED
        clean(value).length > TITLE_LIMIT -> InputIssue.TITLE_LIMIT
        !validUnicode(value) -> InputIssue.TITLE_UNICODE
        value.any { Character.isISOControl(it) || it == '\u2028' || it == '\u2029' } -> InputIssue.TITLE_CONTROL
        else -> null
    }
    fun descriptionError(value: String): InputIssue? = when {
        clean(value).length > DESCRIPTION_LIMIT -> InputIssue.DESCRIPTION_LIMIT
        !validUnicode(value) -> InputIssue.DESCRIPTION_UNICODE
        value.any { Character.isISOControl(it) && it !in "\n\r\t" } -> InputIssue.DESCRIPTION_CONTROL
        else -> null
    }
    fun hoursError(value: String): InputIssue? {
        val normalized = clean(value).replace(',', '.')
        if (normalized.length > 512) return InputIssue.HOURS_LENGTH
        if (!Regex("[0-9]+(?:\\.[0-9]+)?").matches(normalized)) return InputIssue.HOURS_FORMAT
        val number = normalized.toBigDecimalOrNull() ?: return InputIssue.HOURS_INVALID
        if (number > BigDecimal(1000)) return InputIssue.HOURS_LIMIT
        if (number.signum() > 0 && number.toDouble() == 0.0) return InputIssue.HOURS_TINY
        return null
    }
    fun hours(value: String): Double {
        require(hoursError(value) == null)
        return clean(value).replace(',', '.').toDouble()
    }
    fun inviteCode(value: String) = value.replace(Regex("[\\s\\p{Z}\\u200B\\uFEFF-]"), "").uppercase(Locale.ROOT)
    fun searchKey(value: String): String = java.text.Normalizer.normalize(value.lowercase(Locale.ROOT), java.text.Normalizer.Form.NFD)
        .replace(Regex("\\p{M}+"), "").replace('đ', 'd').trim().replace(Regex("[\\s\\p{Z}]+"), " ")
    fun inviteError(value: String): InputIssue? {
        val code = inviteCode(value)
        return when {
            code.isEmpty() -> InputIssue.INVITE_REQUIRED
            code.any { it !in "0123456789ABCDEF" } -> InputIssue.INVITE_CHARSET
            code.length != 16 -> InputIssue.INVITE_LENGTH
            else -> null
        }
    }
    fun checklistItemError(value: String, existing: List<ChecklistItem>): InputIssue? {
        titleError(value)?.let { return it }
        if (existing.size >= CHECKLIST_LIMIT) return InputIssue.CHECKLIST_LIMIT
        fun key(text: String) = java.text.Normalizer.normalize(clean(text), java.text.Normalizer.Form.NFC)
            .lowercase(Locale.ROOT).replace(Regex("[\\s\\p{Z}]+"), " ")
        if (existing.any { key(it.title) == key(value) }) return InputIssue.CHECKLIST_DUPLICATE
        return null
    }
    private fun formatter(zone: TimeZone) = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.ROOT).apply { timeZone = zone; isLenient = false }
    fun deadlineText(value: Long?, zone: TimeZone = TimeZone.getDefault()) = value?.let { formatter(zone).format(Date(it)) }.orEmpty()
    fun deadlineError(value: String, zone: TimeZone = TimeZone.getDefault()): InputIssue? {
        if (clean(value).isEmpty()) return null
        if (!Regex("[0-9]{2}/[0-9]{2}/[0-9]{4} [0-9]{2}:[0-9]{2}").matches(clean(value))) return InputIssue.DATE_FORMAT
        val position = ParsePosition(0)
        val date = formatter(zone).parse(clean(value), position)
        if (date == null || position.index != clean(value).length) return InputIssue.DATE_INVALID
        if (date.time !in 0..MAX_DATE) return InputIssue.DATE_RANGE
        return null
    }
    fun deadline(value: String, zone: TimeZone = TimeZone.getDefault()): Long? {
        require(deadlineError(value, zone) == null)
        return if (clean(value).isEmpty()) null else formatter(zone).parse(clean(value))!!.time
    }
    /** Material DatePicker returns a UTC calendar day, not an instant in the user's timezone. */
    fun pickerDay(value: Long, zone: TimeZone = TimeZone.getDefault()): Long {
        val local = Calendar.getInstance(zone).apply { timeInMillis = value }
        return Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            clear(); set(local.get(Calendar.YEAR), local.get(Calendar.MONTH), local.get(Calendar.DAY_OF_MONTH))
        }.timeInMillis
    }
    fun fromPicker(utcDay: Long, hour: Int, minute: Int, zone: TimeZone = TimeZone.getDefault()): Long {
        require(hour in 0..23 && minute in 0..59)
        val utc = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply { timeInMillis = utcDay }
        val result = Calendar.getInstance(zone).apply {
            clear(); isLenient = false
            set(utc.get(Calendar.YEAR), utc.get(Calendar.MONTH), utc.get(Calendar.DAY_OF_MONTH), hour, minute)
        }.timeInMillis
        require(result in 0..MAX_DATE)
        return result
    }
}
