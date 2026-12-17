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

    @Test fun midnightEndIsAllowedAndInvalidMidnightBoundariesAreRejected() {
        assertEquals(null, DetectScheduleConflict.validate(monday.copy(startMinute = 1380, endMinute = 1440)))
        assertNotNull(DetectScheduleConflict.validate(monday.copy(startMinute = 1440, endMinute = 1440)))
        assertNotNull(DetectScheduleConflict.validate(monday.copy(startMinute = 0, endMinute = 0)))
        assertNotNull(DetectScheduleConflict.validate(monday.copy(startMinute = 1380, endMinute = 1441)))
    }

    @Test fun crossMidnightTimezoneBoundaryConflictsOnExactInstant() {
        val afternoonIct = monday.copy(startMinute = 780, endMinute = 840)
        val afternoonSnapshot = TimetableSnapshot(classes = listOf(ClassSession("class-ict", "owner", afternoonIct)))
        val sundayNightLa = ClassSessionDraft(
            semesterId = "s1",
            courseId = "c2",
            weekday = 7,
            startMinute = 1320,
            endMinute = 1380,
            room = "Online",
            effectiveFrom = "2026-12-06",
            effectiveUntil = "2026-12-27",
            repeatsWeekly = true,
            timezone = "America/Los_Angeles",
        )
        assertEquals(listOf("class-ict"), DetectScheduleConflict.conflicts(sundayNightLa, afternoonSnapshot))
    }

    @Test fun rangeWithoutMatchingWeekdayIsRejected() {
        assertNotNull(
            DetectScheduleConflict.validate(
                monday.copy(effectiveFrom = "2026-12-08", effectiveUntil = "2026-12-09", weekday = 1, repeatsWeekly = true),
            ),
        )
    }

    @Test fun excessiveEffectiveSpanOverTenYearsIsRejected() {
        assertNotNull(
            DetectScheduleConflict.validate(
                monday.copy(effectiveFrom = "2026-01-01", effectiveUntil = "2040-01-01"),
            ),
        )
    }

    @Test fun blankRoomAndBlankIdsAndInvalidOccursOnDateAreHandled() {
        assertNotNull(DetectScheduleConflict.validate(monday.copy(room = "   ")))
        assertNotNull(DetectScheduleConflict.validate(monday.copy(semesterId = "")))
        assertNotNull(DetectScheduleConflict.validate(monday.copy(courseId = " ")))
        assertFalse(DetectScheduleConflict.occursOn(monday, "2026-02-30"))
        assertFalse(DetectScheduleConflict.occursOn(monday, "not-a-date"))
    }

    @Test fun differentSemesterWithDisjointDatesDoesNotConflict() {
        val disjointSummer = monday.copy(
            semesterId = "s2",
            effectiveFrom = "2027-01-04",
            effectiveUntil = "2027-01-25",
        )
        assertTrue(DetectScheduleConflict.conflicts(disjointSummer, current).isEmpty())
    }

    @Test fun differentSemesterWithOverlappingDatesConflicts() {
        assertEquals(listOf("class-1"), DetectScheduleConflict.conflicts(monday.copy(semesterId = "s2"), current))
        val legacyOtherSem = LegacyClassInterval(
            "old-s2",
            "Hè",
            "s2",
            monday.timezone,
            ClassInterval(epoch("2026-12-14 08:30"), epoch("2026-12-14 09:30")),
        )
        assertEquals(
            listOf("old-s2"),
            DetectScheduleConflict.conflicts(monday, TimetableSnapshot(legacy = listOf(legacyOtherSem))),
        )
    }

    @Test fun dstSpringForwardGapSkipsNonexistentLocalOccurrenceAndFallBackPreservesUtcInstant() {
        val springGap = ClassSessionDraft(
            semesterId = "s1",
            courseId = "c-dst",
            weekday = 7,
            startMinute = 150, // 02:30 jumps straight to 03:00 on 2026-03-08 in America/Los_Angeles
            endMinute = 210,
            room = "Online",
            effectiveFrom = "2026-03-08",
            effectiveUntil = "2026-03-15",
            repeatsWeekly = true,
            timezone = "America/Los_Angeles",
        )
        assertFalse(DetectScheduleConflict.occursOn(springGap, "2026-03-08"))
        assertTrue(DetectScheduleConflict.occursOn(springGap, "2026-03-15"))

        val fallBackLa = ClassSessionDraft(
            semesterId = "s1",
            courseId = "c-la",
            weekday = 7,
            startMinute = 600, // 10:00-11:00 LA (PDT=17:00Z on Oct 25; PST=18:00Z on Nov 01)
            endMinute = 660,
            room = "Online",
            effectiveFrom = "2026-10-25",
            effectiveUntil = "2026-11-01",
            repeatsWeekly = true,
            timezone = "America/Los_Angeles",
        )
        val utcSnapshot = TimetableSnapshot(
            classes = listOf(
                ClassSession(
                    "utc-1800",
                    "owner",
                    ClassSessionDraft(
                        semesterId = "s1",
                        courseId = "c-utc",
                        weekday = 7,
                        startMinute = 1080, // 18:00-19:00 UTC
                        endMinute = 1140,
                        room = "UTC-Room",
                        effectiveFrom = "2026-10-25",
                        effectiveUntil = "2026-11-01",
                        repeatsWeekly = true,
                        timezone = "UTC",
                    ),
                ),
            ),
        )
        assertEquals(listOf("utc-1800"), DetectScheduleConflict.conflicts(fallBackLa, utcSnapshot))
        assertTrue(
            DetectScheduleConflict.conflicts(
                fallBackLa.copy(effectiveUntil = "2026-10-25", repeatsWeekly = false),
                utcSnapshot,
            ).isEmpty(),
        )
    }

    @Test fun weekAndDayHelpersComputeMondayAnchoredRanges() {
        assertEquals("2026-12-07", DetectScheduleConflict.weekStartMonday("2026-12-07"))
        assertEquals("2026-12-07", DetectScheduleConflict.weekStartMonday("2026-12-09"))
        assertEquals("2026-12-07", DetectScheduleConflict.weekStartMonday("2026-12-13"))
        assertEquals("2027-01-02", DetectScheduleConflict.shiftDays("2026-12-31", 2))
        assertEquals("2026-12-30", DetectScheduleConflict.shiftDays("2027-01-01", -2))
        assertEquals(null, DetectScheduleConflict.shiftDays("2026-02-30", 1))
        val week = DetectScheduleConflict.weekDays("2026-12-09")
        assertEquals(listOf("2026-12-07", "2026-12-08", "2026-12-09", "2026-12-10", "2026-12-11", "2026-12-12", "2026-12-13"), week)
        assertTrue(DetectScheduleConflict.occursInWeek(monday, "2026-12-09"))
        assertFalse(DetectScheduleConflict.occursInWeek(monday, "2027-01-06"))

        val legacyEndMidnight = ClassInterval(epoch("2026-12-07 08:00"), epoch("2026-12-08 00:00"))
        assertTrue(DetectScheduleConflict.legacyOccursOn(legacyEndMidnight, monday.timezone, "2026-12-07"))
        assertFalse(DetectScheduleConflict.legacyOccursOn(legacyEndMidnight, monday.timezone, "2026-12-08"))
        assertTrue(DetectScheduleConflict.legacyOccursInWeek(legacyEndMidnight, monday.timezone, "2026-12-10"))
        assertFalse(DetectScheduleConflict.legacyOccursInWeek(legacyEndMidnight, monday.timezone, "2026-12-14"))

        val fixedInstant = epoch("2026-12-07 01:00")
        assertEquals("2026-12-07", DetectScheduleConflict.todayIso("Asia/Ho_Chi_Minh", fixedInstant))
        assertEquals("2026-12-06", DetectScheduleConflict.todayIso("UTC", fixedInstant))
    }

    private fun epoch(value: String): Long =
        SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.ROOT).apply {
            timeZone = TimeZone.getTimeZone(monday.timezone)
        }.parse(value)!!.time
}
