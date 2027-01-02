package vn.hcmus.uniflow.feature.project.domain

import java.io.Serializable
import java.util.Calendar
import java.util.TimeZone

internal data class AvailabilityWindow(val start: Long, val end: Long, val free: Boolean) : Serializable {
    fun intersects(from: Long, to: Long) = start < to && end > from
    fun payload() = mapOf("startAt" to start, "endAt" to end, "free" to free)

    companion object {
        fun read(row: Map<String, Any?>, free: Boolean = row["free"] == true): AvailabilityWindow? {
            val start = (row["startAt"] as? Number)?.toLong() ?: return null
            val end = (row["endAt"] as? Number)?.toLong() ?: return null
            return if (end > start) AvailabilityWindow(start, end, free) else null
        }
    }
}

internal fun dayBoundary(time: Long, shift: Int = 0, zone: TimeZone = TimeZone.getDefault()): Long =
    Calendar.getInstance(zone).apply {
        timeInMillis = time
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
        add(Calendar.DATE, shift)
    }.timeInMillis

internal fun P1Record?.declaredAvailability(): List<AvailabilityWindow> {
    if (this?.flag("consented") != true) return emptyList()
    if ("windows" in values) return rows("windows").mapNotNull { AvailabilityWindow.read(it) }
    val legacy = AvailabilityWindow.read(values) ?: return emptyList()
    val free = rows("intervals").mapNotNull { AvailabilityWindow.read(it, true) }.sortedBy { it.start }
    return buildList {
        var cursor = legacy.start
        free.forEach { interval ->
            if (cursor < interval.start) add(AvailabilityWindow(cursor, interval.start, false))
            cursor = maxOf(cursor, interval.end)
        }
        if (cursor < legacy.end) add(AvailabilityWindow(cursor, legacy.end, false))
    }
}

internal class MemberAvailability(record: P1Record?, fallbackZone: TimeZone = TimeZone.getDefault()) {
    private val windows = record.declaredAvailability().sortedBy { it.start }
    private val zone = record?.text("timeZone")?.takeIf { it.isNotBlank() }?.let(TimeZone::getTimeZone) ?: fallbackZone

    fun canAttend(from: Long, to: Long): Boolean {
        if (to <= from || windows.any { !it.free && it.intersects(from, to) }) return false
        var start = from
        while (start < to) {
            val day = dayBoundary(start, zone = zone)
            val end = minOf(to, dayBoundary(start, 1, zone))
            val free = windows.filter { it.free && dayBoundary(it.start, zone = zone) == day }
            if (free.isNotEmpty()) {
                var cursor = start
                for (window in free) {
                    if (window.start > cursor) break
                    cursor = maxOf(cursor, window.end)
                    if (cursor >= end) break
                }
                if (cursor < end) return false
            }
            start = end
        }
        return true
    }

    fun segments(from: Long, to: Long): List<Pair<LongRange, Boolean>> {
        val boundaries = (listOf(from, to) + windows.flatMap { listOf(it.start, it.end) }.filter { it in (from + 1) until to })
            .toMutableSet()
        var cursor = dayBoundary(from, 1, zone)
        while (cursor < to) {
            boundaries += cursor
            cursor = dayBoundary(cursor, 1, zone)
        }
        return boundaries.sorted().zipWithNext { start, end -> (start until end) to canAttend(start, end) }
    }
}

internal fun Workspace.meetingConflicts(workspace: P1Workspace, from: Long, to: Long, meetingId: String? = null): Pair<List<Member>, Boolean> {
    val availability = workspace.availability.associateBy { it.id }
    val busy = members.filter { !MemberAvailability(availability[it.uid]).canAttend(from, to) }
    val overlap = workspace.meetings.any {
        it.id != meetingId && it.number("startAt") < to && it.number("endAt") > from
    }
    return busy to overlap
}
