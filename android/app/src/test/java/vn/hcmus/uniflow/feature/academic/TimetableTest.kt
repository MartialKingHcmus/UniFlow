package vn.hcmus.uniflow.feature.academic

import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import vn.hcmus.uniflow.feature.academic.domain.model.ClassInterval
import vn.hcmus.uniflow.feature.academic.domain.model.ClassSession
import vn.hcmus.uniflow.feature.academic.domain.model.ClassSessionDraft
import vn.hcmus.uniflow.feature.academic.domain.model.LegacyClassInterval
import vn.hcmus.uniflow.feature.academic.domain.model.TimetableSnapshot
import vn.hcmus.uniflow.feature.academic.domain.usecase.DetectScheduleConflict

class TimetableTest {
    private val monday = ClassSessionDraft(
        "s1", "c1", 1, 480, 540, "A101", "2026-12-07", "2026-12-28", true, "Asia/Ho_Chi_Minh",
    )
    private val current = TimetableSnapshot(classes = listOf(ClassSession("class-1", "owner", monday)))

    @Test fun overlappingIntervalsConflict() {
        assertEquals(listOf("class-1"), DetectScheduleConflict.conflicts(monday.copy(startMinute = 510, endMinute = 600), current))
    }

    @Test fun nonOverlappingSameDayIntervalsDoNotConflict() {
        assertTrue(DetectScheduleConflict.conflicts(monday.copy(startMinute = 600, endMinute = 660), current).isEmpty())
    }

    @Test fun adjacentIntervalsDoNotConflict() {
        assertTrue(DetectScheduleConflict.conflicts(monday.copy(startMinute = 540, endMinute = 600), current).isEmpty())
    }

    @Test fun differentWeekdaysDoNotConflict() {
        assertTrue(DetectScheduleConflict.conflicts(monday.copy(weekday = 2), current).isEmpty())
    }

    @Test fun disjointEffectiveRangesDoNotConflict() {
        assertTrue(DetectScheduleConflict.conflicts(
            monday.copy(effectiveFrom = "2027-01-04", effectiveUntil = "2027-01-25"), current,
        ).isEmpty())
    }

    @Test fun oneTimeAndWeeklyConflictOnlyOnMatchingDate() {
        val date = "2026-12-14"
        val oneTime = monday.copy(effectiveFrom = date, effectiveUntil = date, repeatsWeekly = false)
        assertEquals(listOf("class-1"), DetectScheduleConflict.conflicts(oneTime, current))
        assertTrue(DetectScheduleConflict.conflicts(
            oneTime.copy(effectiveFrom = "2027-01-04", effectiveUntil = "2027-01-04"), current,
        ).isEmpty())
    }

    @Test fun sameInstantInDifferentTimezonesConflicts() {
        val tokyo = monday.copy(startMinute = 600, endMinute = 660, timezone = "Asia/Tokyo")
        assertEquals(listOf("class-1"), DetectScheduleConflict.conflicts(tokyo, current))
    }

    @Test fun legacyIntervalBlocksOnlyItsKnownOccurrence() {
        val legacy = LegacyClassInterval("old", "Legacy", null, monday.timezone,
            ClassInterval(epoch("2026-12-14 08:30"), epoch("2026-12-14 09:30")))
        val snapshot = TimetableSnapshot(legacy = listOf(legacy))
        assertEquals(listOf("old"), DetectScheduleConflict.conflicts(monday, snapshot))
        val later = monday.copy(effectiveFrom = "2026-12-21")
        assertTrue(DetectScheduleConflict.conflicts(later, snapshot).isEmpty())
    }

    @Test fun invalidTimesAndDatesAndTimezoneAreRejected() {
        assertNotNull(DetectScheduleConflict.validate(monday.copy(startMinute = 540)))
        assertNotNull(DetectScheduleConflict.validate(monday.copy(effectiveFrom = "2026-02-30")))
        assertNotNull(DetectScheduleConflict.validate(monday.copy(effectiveFrom = "2027-01-04")))
        assertNotNull(DetectScheduleConflict.validate(monday.copy(timezone = "Missing/Timezone")))
        assertNotNull(DetectScheduleConflict.validate(monday.copy(
            repeatsWeekly = false, effectiveUntil = "2026-12-07", weekday = 2,
        )))
    }

    @Test fun editingDoesNotConflictWithItself() {
        assertTrue(DetectScheduleConflict.conflicts(monday, current, editingId = "class-1").isEmpty())
    }

    @Test fun dailyProjectionRespectsEffectiveDates() {
        assertTrue(DetectScheduleConflict.occursOn(monday, "2026-12-14"))
        assertFalse(DetectScheduleConflict.occursOn(monday, "2026-12-15"))
        assertFalse(DetectScheduleConflict.occursOn(monday, "2027-01-04"))
    }

    private fun epoch(value: String): Long =
        SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.ROOT).apply {
            timeZone = TimeZone.getTimeZone(monday.timezone)
        }.parse(value)!!.time
}
