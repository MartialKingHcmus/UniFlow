package vn.hcmus.uniflow.feature.project.domain

import java.util.Calendar
import java.util.TimeZone

internal fun tasksDueThisWeek(
    tasks: List<ProjectTask>,
    now: Long,
    zone: TimeZone = TimeZone.getDefault()
): List<ProjectTask> {
    val (start, end) = projectWeekBounds(now, zone)
    return tasks.filter { it.dueAt != null && it.dueAt >= start && it.dueAt < end }.sortedBy { it.dueAt }
}

internal fun projectWeekBounds(now: Long, zone: TimeZone = TimeZone.getDefault()): Pair<Long, Long> {
    val monday = Calendar.getInstance(zone).apply {
        timeInMillis = now
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
        add(Calendar.DAY_OF_MONTH, -((get(Calendar.DAY_OF_WEEK) + 5) % 7))
    }
    val start = monday.timeInMillis
    monday.add(Calendar.DAY_OF_MONTH, 7)
    return start to monday.timeInMillis
}
