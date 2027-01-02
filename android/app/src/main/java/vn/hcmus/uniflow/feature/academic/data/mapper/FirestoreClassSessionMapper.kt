package vn.hcmus.uniflow.feature.academic.data.mapper

import com.google.firebase.Timestamp
import java.util.Date
import vn.hcmus.uniflow.feature.academic.domain.model.ClassInterval
import vn.hcmus.uniflow.feature.academic.domain.model.ClassSession
import vn.hcmus.uniflow.feature.academic.domain.model.ClassSessionDraft
import vn.hcmus.uniflow.feature.academic.domain.model.LegacyClassInterval
import vn.hcmus.uniflow.feature.academic.domain.model.TimetableSnapshot
import vn.hcmus.uniflow.feature.academic.domain.usecase.DetectScheduleConflict

object FirestoreClassSessionMapper {
    fun toData(id: String, draft: ClassSessionDraft, title: String = "Lịch học"): Map<String, Any> {
        require(DetectScheduleConflict.validate(draft) == null)
        val first = checkNotNull(DetectScheduleConflict.firstOccurrence(draft))
        val safeTitle = title.trim().ifEmpty { "Lịch học" }
        return mapOf(
            "type" to "CLASS",
            "title" to safeTitle,
            "startAt" to Timestamp(Date(first.startEpochMs)),
            "endAt" to Timestamp(Date(first.endEpochMs)),
            "timezone" to draft.timezone,
            "temporalKind" to "INTERVAL",
            "sourceType" to "TIMETABLE",
            "sourceId" to id,
            "semesterId" to draft.semesterId,
            "courseId" to draft.courseId,
            "weekday" to draft.weekday,
            "startMinute" to draft.startMinute,
            "endMinute" to draft.endMinute,
            "room" to draft.room.trim(),
            "effectiveFrom" to draft.effectiveFrom,
            "effectiveUntil" to draft.effectiveUntil,
            "repeatsWeekly" to draft.repeatsWeekly,
        )
    }

    fun fromDocuments(ownerUid: String, documents: Map<String, Map<String, Any?>>): TimetableSnapshot {
        val classes = mutableListOf<ClassSession>()
        val legacy = mutableListOf<LegacyClassInterval>()
        var unreadable = 0
        for ((id, data) in documents) {
            val interval = data.interval()
            val zone = data.text("timezone")?.takeIf(DetectScheduleConflict::isKnownTimezone)
            val title = data.text("title")
            if (data["type"] != "CLASS" || interval == null || zone == null || title == null) {
                unreadable++
                continue
            }
            val schedule = data.timetableSchedule(id, zone)
            val version = (data["version"] as? Long)?.takeIf { it in 1 until Long.MAX_VALUE }
            val validVersion = !data.containsKey("version") || version != null
            if (schedule != null && validVersion && DetectScheduleConflict.firstOccurrence(schedule) == interval) {
                classes += ClassSession(id, ownerUid, schedule, version)
            } else {
                // The stored interval remains usable. Never infer recurrence or repair on read.
                legacy += LegacyClassInterval(id, title, data.text("semesterId"), zone, interval)
            }
        }
        return TimetableSnapshot(
            classes.sortedWith(compareBy({ it.schedule.weekday }, { it.schedule.startMinute }, { it.id })),
            legacy.sortedBy { it.interval.startEpochMs },
            unreadable,
        )
    }

    private fun Map<String, Any?>.timetableSchedule(id: String, zone: String): ClassSessionDraft? {
        if (this["sourceType"] != "TIMETABLE" || this["sourceId"] != id) return null
        if (this["temporalKind"] != null && this["temporalKind"] != "INTERVAL") return null
        val result = ClassSessionDraft(
            semesterId = text("semesterId") ?: return null,
            courseId = text("courseId") ?: return null,
            weekday = integer("weekday") ?: return null,
            startMinute = integer("startMinute") ?: return null,
            endMinute = integer("endMinute") ?: return null,
            room = text("room") ?: return null,
            effectiveFrom = text("effectiveFrom") ?: return null,
            effectiveUntil = text("effectiveUntil") ?: return null,
            repeatsWeekly = this["repeatsWeekly"] as? Boolean ?: return null,
            timezone = zone,
        )
        return result.takeIf { DetectScheduleConflict.validate(it) == null }
    }

    private fun Map<String, Any?>.interval(): ClassInterval? {
        val start = (this["startAt"] as? Timestamp)?.toDate()?.time ?: return null
        val end = (this["endAt"] as? Timestamp)?.toDate()?.time ?: return null
        return if (start < end) ClassInterval(start, end) else null
    }

    private fun Map<String, Any?>.text(key: String): String? =
        (this[key] as? String)?.takeIf { it.isNotBlank() }

    private fun Map<String, Any?>.integer(key: String): Int? = when (val value = this[key]) {
        is Int -> value
        is Long -> value.takeIf { it in Int.MIN_VALUE.toLong()..Int.MAX_VALUE.toLong() }?.toInt()
        else -> null
    }
}
