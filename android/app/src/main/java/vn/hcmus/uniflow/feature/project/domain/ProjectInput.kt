package vn.hcmus.uniflow.feature.project.domain

import java.math.BigDecimal
import java.text.ParsePosition
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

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
    fun titleError(value: String): String? = when {
        !hasVisibleText(value) -> "Nhập nội dung, không chỉ khoảng trắng."
        clean(value).length > TITLE_LIMIT -> "Tối đa $TITLE_LIMIT ký tự."
        !validUnicode(value) -> "Tên có ký tự không hợp lệ."
        value.any { Character.isISOControl(it) || it == '\u2028' || it == '\u2029' } -> "Không dùng ký tự điều khiển hoặc xuống dòng trong tên."
        else -> null
    }
    fun descriptionError(value: String): String? = when {
        clean(value).length > DESCRIPTION_LIMIT -> "Mô tả tối đa $DESCRIPTION_LIMIT ký tự."
        !validUnicode(value) -> "Mô tả có ký tự không hợp lệ."
        value.any { Character.isISOControl(it) && it !in "\n\r\t" } -> "Mô tả có ký tự điều khiển không hợp lệ."
        else -> null
    }
    fun hoursError(value: String): String? {
        val normalized = clean(value).replace(',', '.')
        if (normalized.length > 512) return "Số giờ quá dài. Nhập giá trị từ 0 đến 1000."
        if (!Regex("[0-9]+(?:\\.[0-9]+)?").matches(normalized)) return "Nhập số giờ từ 0 đến 1000, ví dụ 2,5."
        val number = normalized.toBigDecimalOrNull() ?: return "Số giờ không hợp lệ."
        if (number > BigDecimal(1000)) return "Số giờ tối đa là 1000."
        if (number.signum() > 0 && number.toDouble() == 0.0) return "Số giờ quá nhỏ để lưu chính xác."
        return null
    }
    fun hours(value: String): Double {
        require(hoursError(value) == null)
        return clean(value).replace(',', '.').toDouble()
    }
    fun inviteCode(value: String) = value.replace(Regex("[\\s\\p{Z}\\u200B\\uFEFF-]"), "").uppercase(Locale.ROOT)
    fun searchKey(value: String): String = java.text.Normalizer.normalize(value.lowercase(Locale.ROOT), java.text.Normalizer.Form.NFD)
        .replace(Regex("\\p{M}+"), "").replace('đ', 'd').trim().replace(Regex("[\\s\\p{Z}]+"), " ")
    fun inviteError(value: String): String? {
        val code = inviteCode(value)
        return when {
            code.isEmpty() -> "Nhập mã mời do trưởng nhóm gửi."
            code.any { it !in "0123456789ABCDEF" } -> "Mã mời chỉ gồm số 0–9 và chữ A–F."
            code.length != 16 -> "Mã mời cần đúng 16 ký tự (${code.length}/16)."
            else -> null
        }
    }
    fun checklistItemError(value: String, existing: List<ChecklistItem>): String? {
        titleError(value)?.let { return it }
        if (existing.size >= CHECKLIST_LIMIT) return "Checklist đã đủ $CHECKLIST_LIMIT mục."
        fun key(text: String) = java.text.Normalizer.normalize(clean(text), java.text.Normalizer.Form.NFC)
            .lowercase(Locale.ROOT).replace(Regex("[\\s\\p{Z}]+"), " ")
        if (existing.any { key(it.title) == key(value) }) return "Mục này đã có trong checklist."
        return null
    }
    private fun formatter(zone: TimeZone) = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.ROOT).apply { timeZone = zone; isLenient = false }
    fun deadlineText(value: Long?, zone: TimeZone = TimeZone.getDefault()) = value?.let { formatter(zone).format(Date(it)) }.orEmpty()
    fun deadlineError(value: String, zone: TimeZone = TimeZone.getDefault()): String? {
        if (clean(value).isEmpty()) return null
        if (!Regex("[0-9]{2}/[0-9]{2}/[0-9]{4} [0-9]{2}:[0-9]{2}").matches(clean(value))) return "Chọn ngày giờ hoặc nhập dd/MM/yyyy HH:mm."
        val position = ParsePosition(0)
        val date = formatter(zone).parse(clean(value), position)
        if (date == null || position.index != clean(value).length) return "Ngày hoặc giờ không tồn tại."
        if (date.time !in 0..MAX_DATE) return "Thời hạn nằm ngoài khoảng ngày hỗ trợ."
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
