package vn.hcmus.uniflow.feature.academic.domain.model

import java.util.TimeZone

data class ClassSession(
    val id: String,
    val ownerUid: String,
    val schedule: ClassSessionDraft,
    val version: Long? = null,
)

/** ISO weekday (Monday = 1) and wall-clock minutes in the stored timezone. */
data class ClassSessionDraft(
    val semesterId: String,
    val courseId: String,
    val weekday: Int,
    val startMinute: Int,
    val endMinute: Int,
    val room: String,
    val effectiveFrom: String,
    val effectiveUntil: String,
    val repeatsWeekly: Boolean,
    val timezone: String = TimeZone.getDefault().id,
)

data class ClassInterval(val startEpochMs: Long, val endEpochMs: Long) {
    fun overlaps(other: ClassInterval): Boolean =
        startEpochMs < other.endEpochMs && other.startEpochMs < endEpochMs
}

/** Existing CLASS with a known interval and no usable Timetable recurrence. */
data class LegacyClassInterval(
    val id: String,
    val title: String,
    val semesterId: String?,
    val timezone: String,
    val interval: ClassInterval,
)

data class TimetableSnapshot(
    val classes: List<ClassSession> = emptyList(),
    val legacy: List<LegacyClassInterval> = emptyList(),
    val unreadableCount: Int = 0,
    val fromCache: Boolean = false,
)
