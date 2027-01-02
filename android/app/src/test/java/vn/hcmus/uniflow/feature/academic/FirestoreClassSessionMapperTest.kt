package vn.hcmus.uniflow.feature.academic

import com.google.firebase.Timestamp
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import vn.hcmus.uniflow.feature.academic.data.mapper.FirestoreClassSessionMapper
import vn.hcmus.uniflow.feature.academic.domain.model.ClassSessionDraft
import vn.hcmus.uniflow.feature.academic.domain.usecase.DetectScheduleConflict

class FirestoreClassSessionMapperTest {
    private val zone = "Asia/Ho_Chi_Minh"
    private val draft = ClassSessionDraft(
        "semester-1", "course-1", 1, 480, 570, "A101", "2026-12-03", "2027-01-31", true, zone,
    )
    private val complete = FirestoreClassSessionMapper.toData("class-1", draft)
    private val legacy = complete.filterKeys { it in setOf("type", "title", "startAt", "endAt", "timezone") }

    @Test fun writesApprovedFieldsAndFirstOccurrenceInStoredTimezone() {
        val format = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.ROOT).apply { timeZone = TimeZone.getTimeZone(zone) }
        assertEquals("2026-12-07 08:00", format.format((complete["startAt"] as Timestamp).toDate()))
        assertEquals("2026-12-07 09:30", format.format((complete["endAt"] as Timestamp).toDate()))
        assertEquals(zone, complete["timezone"])
        assertEquals("INTERVAL", complete["temporalKind"])
        assertEquals("class-1", complete["sourceId"])
        assertEquals(draft, mapped("class-1", complete).classes.single().schedule)
    }

    @Test fun existingManagedRecordsWithoutTemporalKindStillRoundTrip() {
        assertEquals(draft, mapped("class-1", complete - "temporalKind").classes.single().schedule)
    }

    @Test fun versionedRowsKeepTheEditVersionAndInvalidVersionsRemainReadOnly() {
        assertEquals(null, mapped("class-1", complete).classes.single().version)
        assertEquals(5L, mapped("class-1", complete + ("version" to 5L)).classes.single().version)
        val invalid = mapped("class-1", complete + ("version" to "5"))
        assertTrue(invalid.classes.isEmpty())
        assertEquals("class-1", invalid.legacy.single().id)
    }

    @Test fun intervalOnlyClassIsVisibleWithoutInferredRecurrence() {
        val result = mapped("legacy", legacy)
        assertTrue(result.classes.isEmpty())
        assertEquals("legacy", result.legacy.single().id)
        assertEquals(zone, result.legacy.single().timezone)
        assertEquals(0, result.unreadableCount)
    }

    @Test fun explicitNullRecurrenceAndIdsRemainReadable() {
        val nullable = complete + mapOf("repeatsWeekly" to null, "semesterId" to null, "courseId" to null)
        val result = mapped("class-1", nullable)
        assertTrue(result.classes.isEmpty())
        assertEquals("class-1", result.legacy.single().id)
        assertEquals(null, result.legacy.single().semesterId)
    }

    @Test fun malformedRecurrenceUsesKnownIntervalInConflictCheck() {
        val result = mapped("class-1", complete + ("weekday" to 4294967297L))
        assertTrue(result.classes.isEmpty())
        assertEquals(listOf("class-1"), DetectScheduleConflict.conflicts(draft, result))
        assertTrue(DetectScheduleConflict.conflicts(
            draft.copy(effectiveFrom = "2026-12-14"), result,
        ).isEmpty())
    }

    @Test fun malformedOrMissingRecurrenceFieldsDoNotBecomeWeekly() {
        val invalid = listOf(
            complete - "effectiveUntil",
            complete + ("effectiveFrom" to "2026-02-30"),
            complete + ("repeatsWeekly" to "true"),
            complete + ("startMinute" to 480.5),
            complete + ("endMinute" to 0),
        )
        invalid.forEach {
            val result = mapped("class-1", it)
            assertTrue(result.classes.isEmpty())
            assertEquals(1, result.legacy.size)
        }
    }

    @Test fun invalidBaseDoesNotBreakValidRowsInSameSnapshot() {
        val rows = FirestoreClassSessionMapper.fromDocuments("owner", mapOf(
            "class-1" to complete,
            "legacy" to legacy,
            "bad-time" to legacy + ("startAt" to "not a timestamp"),
            "bad-zone" to legacy + ("timezone" to "bad zone"),
            "missing-title" to legacy - "title",
        ))
        assertEquals("class-1", rows.classes.single().id)
        assertEquals("legacy", rows.legacy.single().id)
        assertEquals(3, rows.unreadableCount)
    }

    @Test fun readDoesNotFillAbsentFieldsInInput() {
        val input = legacy.toMutableMap()
        mapped("legacy", input)
        assertFalse(input.containsKey("weekday"))
        assertFalse(input.containsKey("repeatsWeekly"))
        assertEquals(legacy, input)
    }

    @Test fun mismatchedFirstOccurrenceFallsBackToLegacy() {
        val start = (complete["startAt"] as Timestamp).toDate().time
        val end = (complete["endAt"] as Timestamp).toDate().time
        val shifted = complete + mapOf(
            "startAt" to Timestamp(java.util.Date(start + 3_600_000L)),
            "endAt" to Timestamp(java.util.Date(end + 3_600_000L)),
        )
        val result = mapped("class-1", shifted)
        assertTrue(result.classes.isEmpty())
        assertEquals("class-1", result.legacy.single().id)
        assertEquals(0, result.unreadableCount)
    }

    @Test fun wrongSourceTypeOrSourceIdOrTemporalKindFallsBackToLegacy() {
        val variants = listOf(
            complete + ("sourceType" to "OTHER"),
            complete + ("sourceId" to "other-id"),
            complete + ("temporalKind" to "INSTANT"),
        )
        variants.forEach { variant ->
            val result = mapped("class-1", variant)
            assertTrue(result.classes.isEmpty())
            assertEquals("class-1", result.legacy.single().id)
        }
    }

    @Test fun nonClassTypeIsCountedAsUnreadable() {
        val result = mapped("exam-1", complete + ("type" to "EXAM"))
        assertTrue(result.classes.isEmpty())
        assertTrue(result.legacy.isEmpty())
        assertEquals(1, result.unreadableCount)
    }

    @Test fun roomIsTrimmedWhenWritingToData() {
        val data = FirestoreClassSessionMapper.toData("class-1", draft.copy(room = "  A101  "))
        assertEquals("A101", data["room"])
    }

    @Test fun titleIsTrimmedWhenProvidedAndFallsBackWhenBlank() {
        val named = FirestoreClassSessionMapper.toData("class-1", draft, title = "  Lập trình Mobile  ")
        assertEquals("Lập trình Mobile", named["title"])

        val fallback = FirestoreClassSessionMapper.toData("class-1", draft, title = "   ")
        assertEquals("Lịch học", fallback["title"])
    }

    private fun mapped(id: String, data: Map<String, Any?>) =
        FirestoreClassSessionMapper.fromDocuments("owner", mapOf(id to data))
}
