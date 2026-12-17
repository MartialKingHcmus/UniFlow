package vn.hcmus.uniflow.feature.academic

import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import vn.hcmus.uniflow.feature.academic.domain.model.ClassInterval
import vn.hcmus.uniflow.feature.academic.domain.model.ClassSession
import vn.hcmus.uniflow.feature.academic.domain.model.ClassSessionDraft
import vn.hcmus.uniflow.feature.academic.domain.model.LegacyClassInterval
import vn.hcmus.uniflow.feature.academic.domain.usecase.DetectScheduleConflict
import vn.hcmus.uniflow.feature.academic.ui.timetable.TimetableViewMode
import vn.hcmus.uniflow.feature.academic.ui.timetable.buildTimetableDisplayState

class TimetableDisplayStateTest {
    private val zone = "Asia/Ho_Chi_Minh"
    private val legacyMonday = LegacyClassInterval(
        id = "legacy-mon",
        title = "Lịch cũ thứ Hai",
        semesterId = "sem-1",
        timezone = zone,
        interval = ClassInterval(epoch("2026-12-14 08:00"), epoch("2026-12-14 09:30")),
    )
    private val managedMonday = ClassSession(
        id = "cls-1",
        ownerUid = "uid-1",
        schedule = ClassSessionDraft(
            semesterId = "sem-1",
            courseId = "course-1",
            weekday = 1,
            startMinute = 600,
            endMinute = 690,
            room = "A101",
            effectiveFrom = "2026-12-07",
            effectiveUntil = "2026-12-28",
            repeatsWeekly = true,
            timezone = zone,
        ),
    )

    @Test fun allModeShowsLegacyWithoutEmptyWhenOnlyLegacyExists() {
        val state = buildTimetableDisplayState(
            classes = emptyList(),
            legacy = listOf(legacyMonday),
            selectedSemesterId = "sem-1",
            viewMode = TimetableViewMode.ALL,
            anchorDate = "2026-12-14",
            filterWeekday = 0,
        )
        assertTrue(state.allClasses.isEmpty())
        assertEquals(listOf(legacyMonday), state.visibleLegacy)
        assertTrue(state.showLegacySection)
        assertFalse(state.showEmptyState)
        assertNull(state.emptyMessage)
    }

    @Test fun weekModeShowsLegacyWithoutEmptyWhenOnlyLegacyInWeek() {
        val state = buildTimetableDisplayState(
            classes = emptyList(),
            legacy = listOf(legacyMonday),
            selectedSemesterId = "sem-1",
            viewMode = TimetableViewMode.WEEK,
            anchorDate = "2026-12-16",
            filterWeekday = 0,
        )
        assertFalse(state.hasWeekClasses)
        assertEquals(listOf(legacyMonday), state.visibleLegacy)
        assertTrue(state.showLegacySection)
        assertFalse(state.showEmptyState)
        assertNull(state.emptyMessage)
    }

    @Test fun dayModeShowsLegacyWithoutEmptyWhenOnlyLegacyOnDay() {
        val state = buildTimetableDisplayState(
            classes = emptyList(),
            legacy = listOf(legacyMonday),
            selectedSemesterId = "sem-1",
            viewMode = TimetableViewMode.DAY,
            anchorDate = "2026-12-14",
            filterWeekday = 0,
        )
        assertTrue(state.dayClasses.isEmpty())
        assertEquals(listOf(legacyMonday), state.visibleLegacy)
        assertTrue(state.showLegacySection)
        assertFalse(state.showEmptyState)
        assertNull(state.emptyMessage)
    }

    @Test fun allModeShowsEmptyWhenNoClassesAndNoLegacy() {
        val state = buildTimetableDisplayState(
            classes = emptyList(),
            legacy = emptyList(),
            selectedSemesterId = "sem-1",
            viewMode = TimetableViewMode.ALL,
            anchorDate = "2026-12-14",
            filterWeekday = 0,
        )
        assertFalse(state.showLegacySection)
        assertTrue(state.showEmptyState)
        assertEquals("Chưa có ca học nào trong học kỳ này.", state.emptyMessage)
    }

    @Test fun weekModeShowsEmptyWhenLegacyOutsideSelectedWeek() {
        val state = buildTimetableDisplayState(
            classes = emptyList(),
            legacy = listOf(legacyMonday),
            selectedSemesterId = "sem-1",
            viewMode = TimetableViewMode.WEEK,
            anchorDate = "2026-12-23",
            filterWeekday = 0,
        )
        assertTrue(state.visibleLegacy.isEmpty())
        assertFalse(state.showLegacySection)
        assertTrue(state.showEmptyState)
        assertEquals("Không có ca học trong tuần 2026-12-21 → 2026-12-27.", state.emptyMessage)
    }

    @Test fun dayModeShowsEmptyWhenLegacyOutsideSelectedDay() {
        val state = buildTimetableDisplayState(
            classes = emptyList(),
            legacy = listOf(legacyMonday),
            selectedSemesterId = "sem-1",
            viewMode = TimetableViewMode.DAY,
            anchorDate = "2026-12-15",
            filterWeekday = 0,
        )
        assertTrue(state.visibleLegacy.isEmpty())
        assertFalse(state.showLegacySection)
        assertTrue(state.showEmptyState)
        assertEquals("Không có ca học trong ngày 2026-12-15.", state.emptyMessage)
    }

    @Test fun allModeWeekdayFilterMatchesLegacyOccurrenceIncludingMidnightAndMultiDay() {
        val mondayUntilMidnight = legacyMonday.copy(
            id = "mon-midnight",
            interval = ClassInterval(epoch("2026-12-14 23:00"), epoch("2026-12-15 00:00")),
        )
        val crossMidnight = legacyMonday.copy(
            id = "mon-tue",
            interval = ClassInterval(epoch("2026-12-14 23:00"), epoch("2026-12-15 01:00")),
        )
        val tenDaySpan = legacyMonday.copy(
            id = "ten-days",
            interval = ClassInterval(epoch("2026-12-14 08:00"), epoch("2026-12-24 08:00")),
        )

        val wednesday = buildTimetableDisplayState(
            classes = emptyList(),
            legacy = listOf(legacyMonday),
            selectedSemesterId = "sem-1",
            viewMode = TimetableViewMode.ALL,
            anchorDate = "2026-12-14",
            filterWeekday = 3,
        )
        assertTrue(wednesday.visibleLegacy.isEmpty())
        assertTrue(wednesday.showEmptyState)
        assertEquals("Không có ca học vào Thứ Tư.", wednesday.emptyMessage)

        val tuesdayBoundary = buildTimetableDisplayState(
            classes = emptyList(),
            legacy = listOf(mondayUntilMidnight, crossMidnight),
            selectedSemesterId = "sem-1",
            viewMode = TimetableViewMode.ALL,
            anchorDate = "2026-12-14",
            filterWeekday = 2,
        )
        assertEquals(listOf("mon-tue"), tuesdayBoundary.visibleLegacy.map { it.id })
        assertFalse(tuesdayBoundary.showEmptyState)

        for (weekday in 1..7) {
            val spanned = buildTimetableDisplayState(
                classes = emptyList(),
                legacy = listOf(tenDaySpan),
                selectedSemesterId = "sem-1",
                viewMode = TimetableViewMode.ALL,
                anchorDate = "2026-12-14",
                filterWeekday = weekday,
            )
            assertEquals(listOf("ten-days"), spanned.visibleLegacy.map { it.id })
        }

        val outOfRangeFilter = buildTimetableDisplayState(
            classes = emptyList(),
            legacy = listOf(legacyMonday),
            selectedSemesterId = "sem-1",
            viewMode = TimetableViewMode.ALL,
            anchorDate = "2026-12-14",
            filterWeekday = 99,
        )
        assertEquals(listOf(legacyMonday), outOfRangeFilter.visibleLegacy)
        assertFalse(outOfRangeFilter.showEmptyState)
    }

    @Test fun legacySemesterFilterExcludesOtherSemesterAndIncludesNullSemester() {
        val otherSemesterLegacy = legacyMonday.copy(id = "legacy-other", semesterId = "sem-2")
        val nullSemesterLegacy = legacyMonday.copy(id = "legacy-null", semesterId = null)

        val filteredOut = buildTimetableDisplayState(
            classes = emptyList(),
            legacy = listOf(otherSemesterLegacy),
            selectedSemesterId = "sem-1",
            viewMode = TimetableViewMode.ALL,
            anchorDate = "2026-12-14",
            filterWeekday = 0,
        )
        assertTrue(filteredOut.visibleLegacy.isEmpty())
        assertTrue(filteredOut.showEmptyState)

        val includesNull = buildTimetableDisplayState(
            classes = emptyList(),
            legacy = listOf(otherSemesterLegacy, nullSemesterLegacy),
            selectedSemesterId = "sem-1",
            viewMode = TimetableViewMode.ALL,
            anchorDate = "2026-12-14",
            filterWeekday = 0,
        )
        assertEquals(listOf("legacy-null"), includesNull.visibleLegacy.map { it.id })
        assertFalse(includesNull.showEmptyState)
    }

    @Test fun legacyWithInvalidIntervalOrUnknownTimezoneIsIgnored() {
        val zeroLength = legacyMonday.copy(
            id = "zero",
            interval = ClassInterval(epoch("2026-12-14 08:00"), epoch("2026-12-14 08:00")),
        )
        val inverted = legacyMonday.copy(
            id = "inverted",
            interval = ClassInterval(epoch("2026-12-14 10:00"), epoch("2026-12-14 09:00")),
        )
        val badZone = legacyMonday.copy(id = "bad-zone", timezone = "Invalid/Zone")
        val badRows = listOf(zeroLength, inverted, badZone)

        for (mode in TimetableViewMode.entries) {
            val state = buildTimetableDisplayState(
                classes = emptyList(),
                legacy = badRows,
                selectedSemesterId = "sem-1",
                viewMode = mode,
                anchorDate = "2026-12-14",
                filterWeekday = 0,
            )
            assertTrue("Expected no visible legacy in $mode", state.visibleLegacy.isEmpty())
            assertFalse("Expected hidden legacy section in $mode", state.showLegacySection)
            assertTrue("Expected empty state in $mode", state.showEmptyState)
        }
    }

    @Test fun duplicateLegacyIdsAreDeduplicatedPreservingFirst() {
        val second = legacyMonday.copy(title = "Bản trùng bị bỏ")
        val state = buildTimetableDisplayState(
            classes = emptyList(),
            legacy = listOf(legacyMonday, second),
            selectedSemesterId = "sem-1",
            viewMode = TimetableViewMode.ALL,
            anchorDate = "2026-12-14",
            filterWeekday = 0,
        )
        assertEquals(1, state.visibleLegacy.size)
        assertEquals("Lịch cũ thứ Hai", state.visibleLegacy.single().title)
    }

    @Test fun switchingWeeksAndDaysContinuouslyDoesNotRetainStaleLegacy() {
        val weekWithLegacy = buildTimetableDisplayState(
            classes = emptyList(),
            legacy = listOf(legacyMonday),
            selectedSemesterId = "sem-1",
            viewMode = TimetableViewMode.WEEK,
            anchorDate = "2026-12-16",
            filterWeekday = 0,
        )
        assertEquals(listOf(legacyMonday), weekWithLegacy.visibleLegacy)
        assertFalse(weekWithLegacy.showEmptyState)

        val nextWeekWithoutLegacy = buildTimetableDisplayState(
            classes = emptyList(),
            legacy = listOf(legacyMonday),
            selectedSemesterId = "sem-1",
            viewMode = TimetableViewMode.WEEK,
            anchorDate = "2026-12-23",
            filterWeekday = 0,
        )
        assertTrue(nextWeekWithoutLegacy.visibleLegacy.isEmpty())
        assertTrue(nextWeekWithoutLegacy.showEmptyState)

        val sameDay = buildTimetableDisplayState(
            classes = emptyList(),
            legacy = listOf(legacyMonday),
            selectedSemesterId = "sem-1",
            viewMode = TimetableViewMode.DAY,
            anchorDate = "2026-12-14",
            filterWeekday = 0,
        )
        assertEquals(listOf(legacyMonday), sameDay.visibleLegacy)
        assertFalse(sameDay.showEmptyState)

        val otherDay = buildTimetableDisplayState(
            classes = emptyList(),
            legacy = listOf(legacyMonday),
            selectedSemesterId = "sem-1",
            viewMode = TimetableViewMode.DAY,
            anchorDate = "2026-12-15",
            filterWeekday = 0,
        )
        assertTrue(otherDay.visibleLegacy.isEmpty())
        assertTrue(otherDay.showEmptyState)

        val invalidWeekAnchor = buildTimetableDisplayState(
            classes = emptyList(),
            legacy = listOf(legacyMonday),
            selectedSemesterId = "sem-1",
            viewMode = TimetableViewMode.WEEK,
            anchorDate = "2026-02-30",
            filterWeekday = 0,
        )
        assertTrue(invalidWeekAnchor.visibleLegacy.isEmpty())
        assertFalse(invalidWeekAnchor.showEmptyState)

        val invalidDayAnchor = buildTimetableDisplayState(
            classes = emptyList(),
            legacy = listOf(legacyMonday),
            selectedSemesterId = "sem-1",
            viewMode = TimetableViewMode.DAY,
            anchorDate = "2026-02-30",
            filterWeekday = 0,
        )
        assertTrue(invalidDayAnchor.visibleLegacy.isEmpty())
    }

    @Test fun classesOnlyMixedWithLegacyAndNullSemesterBehaveConsistently() {
        val classOnly = buildTimetableDisplayState(
            classes = listOf(managedMonday),
            legacy = emptyList(),
            selectedSemesterId = "sem-1",
            viewMode = TimetableViewMode.DAY,
            anchorDate = "2026-12-14",
            filterWeekday = 0,
        )
        assertEquals(listOf(managedMonday), classOnly.dayClasses)
        assertFalse(classOnly.showLegacySection)
        assertFalse(classOnly.showEmptyState)

        val classAndLegacy = buildTimetableDisplayState(
            classes = listOf(managedMonday),
            legacy = listOf(legacyMonday),
            selectedSemesterId = "sem-1",
            viewMode = TimetableViewMode.WEEK,
            anchorDate = "2026-12-14",
            filterWeekday = 0,
        )
        assertTrue(classAndLegacy.hasWeekClasses)
        assertEquals(listOf(managedMonday), classAndLegacy.weekClassesByDay["2026-12-14"])
        assertTrue(classAndLegacy.showLegacySection)
        assertFalse(classAndLegacy.showEmptyState)

        val nullSemester = buildTimetableDisplayState(
            classes = listOf(managedMonday),
            legacy = listOf(legacyMonday),
            selectedSemesterId = null,
            viewMode = TimetableViewMode.ALL,
            anchorDate = "2026-12-14",
            filterWeekday = 0,
        )
        assertTrue(nullSemester.allClasses.isEmpty())
        assertEquals(listOf(legacyMonday), nullSemester.visibleLegacy)
        assertNull(nullSemester.emptyMessage)
    }

    @Test fun weekDayCountMatchesClassesOnly() {
        val state = buildTimetableDisplayState(
            classes = listOf(managedMonday),
            legacy = emptyList(),
            selectedSemesterId = "sem-1",
            viewMode = TimetableViewMode.WEEK,
            anchorDate = "2026-12-16",
            filterWeekday = 0,
        )
        assertEquals(1, state.dayScheduleCount("2026-12-14"))
        for (day in state.weekDays.filter { it != "2026-12-14" }) {
            assertEquals(0, state.dayScheduleCount(day))
        }
    }

    @Test fun weekDayCountMatchesLegacyOnly() {
        val state = buildTimetableDisplayState(
            classes = emptyList(),
            legacy = listOf(legacyMonday),
            selectedSemesterId = "sem-1",
            viewMode = TimetableViewMode.WEEK,
            anchorDate = "2026-12-16",
            filterWeekday = 0,
        )
        assertTrue(state.showLegacySection)
        assertFalse(state.showEmptyState)
        assertEquals(1, state.dayScheduleCount("2026-12-14"))
        for (day in state.weekDays.filter { it != "2026-12-14" }) {
            assertEquals(0, state.dayScheduleCount(day))
        }
    }

    @Test fun weekDayCountSumsClassesAndLegacy() {
        val duplicateClass = managedMonday.copy(
            schedule = managedMonday.schedule.copy(room = "B202"),
        )
        val state = buildTimetableDisplayState(
            classes = listOf(managedMonday, duplicateClass),
            legacy = listOf(legacyMonday),
            selectedSemesterId = "sem-1",
            viewMode = TimetableViewMode.WEEK,
            anchorDate = "2026-12-14",
            filterWeekday = 0,
        )
        assertEquals(2, state.dayScheduleCount("2026-12-14"))
    }

    @Test fun weekDayCountDeduplicatesDuplicateLegacyIds() {
        val duplicateLegacy = legacyMonday.copy(title = "Bản trùng bị loại")
        val state = buildTimetableDisplayState(
            classes = emptyList(),
            legacy = listOf(legacyMonday, duplicateLegacy),
            selectedSemesterId = "sem-1",
            viewMode = TimetableViewMode.WEEK,
            anchorDate = "2026-12-14",
            filterWeekday = 0,
        )
        assertEquals(1, state.visibleLegacy.size)
        assertEquals(1, state.dayScheduleCount("2026-12-14"))
    }

    @Test fun weekDayCountExcludesLegacyOutsideDayAndWeek() {
        val sameWeekState = buildTimetableDisplayState(
            classes = emptyList(),
            legacy = listOf(legacyMonday),
            selectedSemesterId = "sem-1",
            viewMode = TimetableViewMode.WEEK,
            anchorDate = "2026-12-16",
            filterWeekday = 0,
        )
        assertEquals(0, sameWeekState.dayScheduleCount("2026-12-15"))

        val nextWeekState = buildTimetableDisplayState(
            classes = emptyList(),
            legacy = listOf(legacyMonday),
            selectedSemesterId = "sem-1",
            viewMode = TimetableViewMode.WEEK,
            anchorDate = "2026-12-23",
            filterWeekday = 0,
        )
        assertTrue(nextWeekState.showEmptyState)
        assertTrue(nextWeekState.weekDays.all { nextWeekState.dayScheduleCount(it) == 0 })
    }

    @Test fun weekDayCountExcludesOtherSemesterAndInvalidLegacy() {
        val otherSemester = legacyMonday.copy(id = "other-sem", semesterId = "sem-2")
        val inverted = legacyMonday.copy(
            id = "inverted",
            interval = ClassInterval(epoch("2026-12-14 10:00"), epoch("2026-12-14 09:00")),
        )
        val badZone = legacyMonday.copy(id = "bad-zone", timezone = "Invalid/Zone")
        val nullSemester = legacyMonday.copy(id = "null-sem", semesterId = null)

        val state = buildTimetableDisplayState(
            classes = emptyList(),
            legacy = listOf(otherSemester, inverted, badZone, nullSemester),
            selectedSemesterId = "sem-1",
            viewMode = TimetableViewMode.WEEK,
            anchorDate = "2026-12-14",
            filterWeekday = 0,
        )
        assertEquals(listOf("null-sem"), state.visibleLegacy.map { it.id })
        assertEquals(1, state.dayScheduleCount("2026-12-14"))
    }

    @Test fun legacyOccursOnAndWeekdayRespectMidnightEndNextDayStartAndTimezone() {
        val endsAtMidnight = ClassInterval(epoch("2026-12-14 23:00"), epoch("2026-12-15 00:00"))
        val startsAtMidnightNextDay = ClassInterval(epoch("2026-12-15 00:00"), epoch("2026-12-15 01:30"))
        val crossMidnight = ClassInterval(epoch("2026-12-14 23:00"), epoch("2026-12-15 01:00"))
        val ictEarlyMonday = ClassInterval(epoch("2026-12-14 01:00"), epoch("2026-12-14 02:30"))

        assertTrue(DetectScheduleConflict.legacyOccursOn(endsAtMidnight, zone, "2026-12-14"))
        assertFalse(DetectScheduleConflict.legacyOccursOn(endsAtMidnight, zone, "2026-12-15"))
        assertFalse(DetectScheduleConflict.legacyOccursOn(startsAtMidnightNextDay, zone, "2026-12-14"))
        assertTrue(DetectScheduleConflict.legacyOccursOn(startsAtMidnightNextDay, zone, "2026-12-15"))
        assertFalse(DetectScheduleConflict.legacyOccursOn(ictEarlyMonday, "Invalid/Zone", "2026-12-14"))
        assertTrue(DetectScheduleConflict.legacyOccursOn(ictEarlyMonday, zone, "2026-12-14"))
        assertTrue(DetectScheduleConflict.legacyOccursOn(ictEarlyMonday, "UTC", "2026-12-13"))
        assertTrue(DetectScheduleConflict.legacyOccursOnWeekday(ictEarlyMonday, "UTC", 7))
        assertFalse(DetectScheduleConflict.legacyOccursOnWeekday(ictEarlyMonday, "UTC", 1))

        val crossRow = legacyMonday.copy(id = "cross", interval = crossMidnight)
        val endMidnightRow = legacyMonday.copy(id = "end-midnight", interval = endsAtMidnight)
        val startNextDayRow = legacyMonday.copy(id = "start-next", interval = startsAtMidnightNextDay)
        val weekState = buildTimetableDisplayState(
            classes = emptyList(),
            legacy = listOf(crossRow, endMidnightRow, startNextDayRow),
            selectedSemesterId = "sem-1",
            viewMode = TimetableViewMode.WEEK,
            anchorDate = "2026-12-14",
            filterWeekday = 0,
        )
        assertEquals(listOf("cross", "end-midnight", "start-next"), weekState.visibleLegacy.map { it.id })
        assertEquals(2, weekState.dayScheduleCount("2026-12-14"))
        assertEquals(2, weekState.dayScheduleCount("2026-12-15"))
    }

    @Test fun weekDayCountsAlwaysMatchCorrespondingDayViewTotals() {
        val crossLegacy = legacyMonday.copy(
            id = "cross",
            interval = ClassInterval(epoch("2026-12-14 23:00"), epoch("2026-12-15 01:00")),
        )
        val otherSemester = legacyMonday.copy(id = "other-sem", semesterId = "sem-2")
        val duplicateLegacy = legacyMonday.copy(title = "Bản trùng")
        val wednesdayClass = managedMonday.copy(
            id = "cls-wed",
            schedule = managedMonday.schedule.copy(weekday = 3, repeatsWeekly = false, effectiveFrom = "2026-12-16", effectiveUntil = "2026-12-16"),
        )
        val allClasses = listOf(managedMonday, wednesdayClass)
        val allLegacy = listOf(legacyMonday, duplicateLegacy, crossLegacy, otherSemester)

        val weekState = buildTimetableDisplayState(
            classes = allClasses,
            legacy = allLegacy,
            selectedSemesterId = "sem-1",
            viewMode = TimetableViewMode.WEEK,
            anchorDate = "2026-12-14",
            filterWeekday = 0,
        )
        assertEquals(7, weekState.weekDays.size)
        for (day in weekState.weekDays) {
            val dayState = buildTimetableDisplayState(
                classes = allClasses,
                legacy = allLegacy,
                selectedSemesterId = "sem-1",
                viewMode = TimetableViewMode.DAY,
                anchorDate = day,
                filterWeekday = 0,
            )
            assertEquals(
                "Mismatch for $day",
                dayState.dayClasses.size + dayState.visibleLegacy.size,
                weekState.dayScheduleCount(day),
            )
        }
    }

    private fun epoch(value: String): Long =
        SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.ROOT).apply {
            isLenient = false
            timeZone = TimeZone.getTimeZone(zone)
        }.parse(value)!!.time
}
