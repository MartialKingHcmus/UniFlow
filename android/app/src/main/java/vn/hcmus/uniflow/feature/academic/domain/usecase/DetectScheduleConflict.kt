package vn.hcmus.uniflow.feature.academic.domain.usecase

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import vn.hcmus.uniflow.feature.academic.domain.model.ClassInterval
import vn.hcmus.uniflow.feature.academic.domain.model.ClassSessionDraft
import vn.hcmus.uniflow.feature.academic.domain.model.TimetableSnapshot

/** F1.07 compares actual occurrences using half-open intervals [start, end). */
object DetectScheduleConflict {
    private const val MILLIS_PER_DAY = 86_400_000L
    private const val MAX_EFFECTIVE_SPAN_DAYS = 3660L

    private val utc = TimeZone.getTimeZone("UTC")
    private val zoneIds = TimeZone.getAvailableIDs().toSet()
    private val isoDate = Regex("[0-9]{4}-[0-9]{2}-[0-9]{2}")

    fun isKnownTimezone(id: String): Boolean = id in zoneIds

    fun validate(draft: ClassSessionDraft): String? {
        if (draft.semesterId.isBlank() || draft.courseId.isBlank()) return "Chọn học kỳ và môn học"
        if (!isKnownTimezone(draft.timezone)) return "Múi giờ không hợp lệ"
        if (draft.weekday !in 1..7) return "Thứ trong tuần không hợp lệ"
        if (draft.startMinute !in 0..1439 || draft.endMinute !in 1..1440 ||
            draft.startMinute >= draft.endMinute
        ) return "Giờ kết thúc phải sau giờ bắt đầu trong cùng ngày"
        if (draft.room.isBlank()) return "Nhập phòng học"
        val from = date(draft.effectiveFrom) ?: return "Ngày bắt đầu phải có dạng yyyy-MM-dd"
        val until = date(draft.effectiveUntil) ?: return "Ngày kết thúc phải có dạng yyyy-MM-dd"
        if (from.after(until)) return "Ngày kết thúc hiệu lực phải sau hoặc bằng ngày bắt đầu"
        if (until.timeInMillis - from.timeInMillis > MAX_EFFECTIVE_SPAN_DAYS * MILLIS_PER_DAY) {
            return "Khoảng hiệu lực không được vượt quá 10 năm"
        }
        if (!draft.repeatsWeekly && draft.effectiveFrom != draft.effectiveUntil) {
            return "Ca một lần phải có cùng ngày bắt đầu và kết thúc"
        }
        if (!draft.repeatsWeekly && isoWeekday(from) != draft.weekday) {
            return "Thứ đã chọn không khớp với ngày học"
        }
        if (firstOccurrence(draft) == null) return "Khoảng hiệu lực không có ca học hợp lệ"
        return null
    }

    fun conflicts(draft: ClassSessionDraft, snapshot: TimetableSnapshot, editingId: String? = null): List<String> {
        require(validate(draft) == null) { "Invalid class session" }
        val recurring = snapshot.classes.filter { other ->
            other.id != editingId && other.schedule.semesterId == draft.semesterId &&
                overlaps(occurrences(draft), occurrences(other.schedule))
        }.map { it.id }
        val legacy = snapshot.legacy.filter { other ->
            (other.semesterId == null || other.semesterId == draft.semesterId) &&
                overlaps(occurrences(draft), sequenceOf(other.interval))
        }.map { it.id }
        return recurring + legacy
    }

    fun occursOn(schedule: ClassSessionDraft, day: String): Boolean {
        val target = date(day) ?: return false
        val from = date(schedule.effectiveFrom) ?: return false
        val until = date(schedule.effectiveUntil) ?: return false
        if (target.before(from) || target.after(until)) return false
        if (isoWeekday(target) != schedule.weekday) return false
        return interval(target, schedule) != null
    }

    fun weekdayOf(day: String): Int? = date(day)?.let(::isoWeekday)

    fun firstOccurrence(draft: ClassSessionDraft): ClassInterval? = occurrences(draft).firstOrNull()

    fun todayIso(
        timezone: String = TimeZone.getDefault().id,
        nowEpochMs: Long = System.currentTimeMillis(),
    ): String = formatDateInZone(nowEpochMs, timezone, fallback = TimeZone.getDefault())

    fun shiftDays(isoDate: String, deltaDays: Int): String? {
        val cal = date(isoDate) ?: return null
        cal.add(Calendar.DAY_OF_MONTH, deltaDays)
        return formatUtcDate(cal)
    }

    fun weekStartMonday(isoDate: String): String? {
        val cal = date(isoDate) ?: return null
        cal.add(Calendar.DAY_OF_MONTH, -(isoWeekday(cal) - 1))
        return formatUtcDate(cal)
    }

    fun weekDays(anchorIsoDate: String): List<String> {
        val start = weekStartMonday(anchorIsoDate) ?: return emptyList()
        return (0..6).mapNotNull { shiftDays(start, it) }
    }

    fun occursInWeek(schedule: ClassSessionDraft, anchorIsoDate: String): Boolean =
        weekDays(anchorIsoDate).any { occursOn(schedule, it) }

    fun legacyDateInZone(epochMs: Long, timezone: String): String =
        formatDateInZone(epochMs, timezone, fallback = utc)

    fun legacyOccursOn(interval: ClassInterval, timezone: String, day: String): Boolean {
        if (interval.endEpochMs <= interval.startEpochMs || !isKnownTimezone(timezone)) return false
        if (date(day) == null) return false
        val startDay = legacyDateInZone(interval.startEpochMs, timezone)
        val endDay = legacyDateInZone(interval.endEpochMs - 1L, timezone)
        return day >= startDay && day <= endDay
    }

    fun legacyOccursInWeek(interval: ClassInterval, timezone: String, anchorIsoDate: String): Boolean =
        weekDays(anchorIsoDate).any { legacyOccursOn(interval, timezone, it) }

    fun legacyOccursOnWeekday(interval: ClassInterval, timezone: String, weekday: Int): Boolean {
        if (weekday !in 1..7 || interval.endEpochMs <= interval.startEpochMs || !isKnownTimezone(timezone)) return false
        val startDay = legacyDateInZone(interval.startEpochMs, timezone)
        val endDay = legacyDateInZone(interval.endEpochMs - 1L, timezone)
        var day: String? = startDay
        repeat(7) {
            val current = day ?: return false
            if (current > endDay) return false
            if (weekdayOf(current) == weekday) return true
            day = shiftDays(current, 1)
        }
        return false
    }

    private fun overlaps(first: Sequence<ClassInterval>, second: Sequence<ClassInterval>): Boolean {
        val left = first.iterator()
        val right = second.iterator()
        if (!left.hasNext() || !right.hasNext()) return false
        var a = left.next()
        var b = right.next()
        while (true) {
            if (a.overlaps(b)) return true
            if (a.endEpochMs <= b.startEpochMs) {
                if (!left.hasNext()) return false
                a = left.next()
            } else {
                if (!right.hasNext()) return false
                b = right.next()
            }
        }
    }

    private fun occurrences(schedule: ClassSessionDraft): Sequence<ClassInterval> = sequence {
        val day = date(schedule.effectiveFrom) ?: return@sequence
        val until = date(schedule.effectiveUntil) ?: return@sequence
        day.add(Calendar.DAY_OF_MONTH, (schedule.weekday - isoWeekday(day) + 7) % 7)
        while (!day.after(until)) {
            interval(day, schedule)?.let { yield(it) }
            if (!schedule.repeatsWeekly) break
            day.add(Calendar.DAY_OF_MONTH, 7)
        }
    }

    private fun interval(day: Calendar, schedule: ClassSessionDraft): ClassInterval? {
        val start = localTime(day, schedule.startMinute, schedule.timezone) ?: return null
        val end = localTime(day, schedule.endMinute, schedule.timezone) ?: return null
        return if (start < end) ClassInterval(start, end) else null
    }

    private fun localTime(day: Calendar, minutes: Int, zone: String): Long? {
        val localDay = day.clone() as Calendar
        if (minutes == 1440) localDay.add(Calendar.DAY_OF_MONTH, 1)
        val local = Calendar.getInstance(TimeZone.getTimeZone(zone), Locale.ROOT).apply {
            clear()
            isLenient = false
            set(
                localDay.get(Calendar.YEAR), localDay.get(Calendar.MONTH), localDay.get(Calendar.DAY_OF_MONTH),
                minutes / 60 % 24, minutes % 60, 0,
            )
        }
        return try {
            local.timeInMillis
        } catch (_: IllegalArgumentException) {
            // A local time in a daylight-saving gap has no occurrence.
            null
        }
    }

    private fun date(value: String): Calendar? {
        if (!isoDate.matches(value)) return null
        val format = SimpleDateFormat("yyyy-MM-dd", Locale.ROOT).apply {
            isLenient = false
            timeZone = utc
        }
        val parsed: Date = try {
            format.parse(value) ?: return null
        } catch (_: java.text.ParseException) {
            return null
        }
        return Calendar.getInstance(utc, Locale.ROOT).apply { time = parsed }
    }

    private fun formatUtcDate(calendar: Calendar): String =
        SimpleDateFormat("yyyy-MM-dd", Locale.ROOT).apply { timeZone = utc }.format(calendar.time)

    private fun formatDateInZone(epochMs: Long, timezone: String, fallback: TimeZone): String {
        val zone = if (isKnownTimezone(timezone)) TimeZone.getTimeZone(timezone) else fallback
        return SimpleDateFormat("yyyy-MM-dd", Locale.ROOT).apply { timeZone = zone }.format(Date(epochMs))
    }

    private fun isoWeekday(date: Calendar): Int = (date.get(Calendar.DAY_OF_WEEK) + 5) % 7 + 1
}
