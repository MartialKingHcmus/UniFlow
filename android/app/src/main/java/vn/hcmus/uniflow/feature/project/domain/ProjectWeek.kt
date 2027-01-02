package vn.hcmus.uniflow.feature.project.domain

import java.util.Calendar
import java.util.TimeZone

internal fun tasksDueThisWeek(
    tasks: List<ProjectTask>,
    now: Long,
    zone: TimeZone = TimeZone.getDefault()
): List<ProjectTask> {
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
    val end = monday.timeInMillis
    return tasks.filter { it.dueAt != null && it.dueAt >= start && it.dueAt < end }.sortedBy { it.dueAt }
}
