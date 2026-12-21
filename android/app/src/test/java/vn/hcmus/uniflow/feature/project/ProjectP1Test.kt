package vn.hcmus.uniflow.feature.project

import org.junit.Assert.*
import org.junit.Test
import vn.hcmus.uniflow.feature.project.domain.*
import java.time.Instant
import java.util.TimeZone

class ProjectP1Test {
    @Test fun projectWeekUsesLocalMondayBoundariesAcrossDaylightSaving() {
        val zone = TimeZone.getTimeZone("America/New_York")
        val start = Instant.parse("2026-03-02T05:00:00Z").toEpochMilli()
        val end = Instant.parse("2026-03-09T04:00:00Z").toEpochMilli()
        val tasks = listOf(
            ProjectTask(id = "following", dueAt = end),
            ProjectTask(id = "last", dueAt = end - 1, status = TaskStatus.DONE),
            ProjectTask(id = "earlier", dueAt = start - 1),
            ProjectTask(id = "first", dueAt = start),
            ProjectTask(id = "unscheduled")
        )
        assertEquals(listOf("first", "last"), tasksDueThisWeek(tasks, end - 1, zone).map { it.id })
        assertEquals(listOf("following"), tasksDueThisWeek(tasks, end, zone).map { it.id })
    }

    private val members = listOf(Member("a", "a@example.test", "OWNER"), Member("b", "b@example.test", "MEMBER"))
    private fun w(tasks: List<ProjectTask> = emptyList()) = Workspace(Project(id = "p", title = "Project"), tasks, members)
    private fun capacity(id: String, hours: Double, skills: List<String> = listOf("Kotlin")) = P1Record(id, mapOf("availableHours" to hours, "skills" to skills))
    @Test fun completedTasksDoNotConsumeCapacityAndMissingCapacityIsUnknown() {
        val tasks = listOf(ProjectTask(id = "1", assigneeUid = "a", estimatedHours = 3.0), ProjectTask(id = "2", assigneeUid = "a", estimatedHours = 9.0, status = TaskStatus.DONE))
        val data = P1Workspace(capacity = listOf(capacity("a", 5.0)))
        val loads = workloads(w(tasks), data)
        assertEquals(3.0, loads[0].hours, 0.0)
        assertEquals(1, loads[0].activeTasks)
        assertNull(loads[1].capacity)
        assertEquals(listOf(Allocation("a", 2.0)), allocationCandidates(w(tasks), data, "kotlin", 2.0))
    }
    @Test fun allocationRequiresDeclaredSkillAndAccountsForOtherDraftAssignments() {
        val data = P1Workspace(capacity = listOf(capacity("a", 8.0), capacity("b", 8.0, listOf("Design"))))
        assertTrue(allocationCandidates(w(), data, "", 2.0).isEmpty())
        assertTrue(allocationCandidates(w(), data, "Kotlin", 2.0, mapOf("a" to 7.0)).isEmpty())
        assertTrue(allocationCandidates(w(), data, "Design", Double.NaN).isEmpty())
        assertEquals("b", allocationCandidates(w(), data, "Design", 3.0).single().uid)
    }
    private fun free(id: String, consent: Boolean, from: Long = 0, to: Long = 3600000) = P1Record(id, mapOf("consented" to consent, "startAt" to from, "endAt" to to,
        "intervals" to listOf(mapOf("startAt" to from, "endAt" to to))))
    @Test fun missingRevokedAndPartialAvailabilityNeverCountAsFree() {
        val slots = suggestMeetingSlots(listOf("a", "b"), listOf(free("a", true)), 0, 3600000, 60)
        assertEquals(1, slots.single().available)
        assertEquals(1, slots.single().unknown)
        val revoked = suggestMeetingSlots(listOf("a", "b"), listOf(free("a", true), free("b", false)), 0, 3600000, 60)
        assertEquals(1, revoked.single().unknown)
        val partial = suggestMeetingSlots(listOf("a"), listOf(free("a", true, 0, 1800000)), 0, 3600000, 30)
        assertTrue(partial.all { it.available == 0 && it.unknown == 1 })
    }
    @Test fun meetingSlotsRequireDurationAndWholeIntervalCoverage() {
        assertTrue(suggestMeetingSlots(listOf("a"), listOf(free("a", true)), 0, 3600000, 0).isEmpty())
        assertTrue(suggestMeetingSlots(listOf("a"), emptyList(), 0, 13 * 3600000, 60).isEmpty())
        val slots = suggestMeetingSlots(listOf("a", "b"), listOf(free("a", true), free("b", true)), 0, 3600000, 60)
        assertEquals(MeetingSlot(0, 3600000, 2, 0, 2), slots.single())
    }
    @Test fun risksExcludeDoneAndPreserveOverdueIndependentlyOfBlocked() {
        val now = 1000L
        val workspace = w(listOf(ProjectTask(title = "Blocked", status = TaskStatus.BLOCKED, dueAt = 999, assigneeUid = "a", estimatedHours = 4.0),
            ProjectTask(title = "Done", status = TaskStatus.DONE, dueAt = 1)))
        val risks = projectRisks(workspace, P1Workspace(capacity = listOf(capacity("a", 2.0))), now)
        assertEquals(setOf(RiskKind.OVERDUE, RiskKind.BLOCKED, RiskKind.OVER_CAPACITY), risks.map { it.kind }.toSet())
        assertFalse(risks.any { it.reference == "Done" })
    }
    private fun freeWindows(id: String, vararg windows: Pair<Int, Int>) = P1Record(id, mapOf(
        "consented" to true, "startAt" to 0L, "endAt" to 3600000L,
        "intervals" to windows.map { mapOf("startAt" to it.first * 60000L, "endAt" to it.second * 60000L) }))
    @Test fun schedulerFindsCommonWindowBetweenQuarterHourTicks() {
        val slots = suggestMeetingSlots(listOf("a", "b"), listOf(freeWindows("a", 7 to 37), freeWindows("b", 7 to 37)), 0, 3600000, 30)
        assertEquals(MeetingSlot(7 * 60000L, 37 * 60000L, 2, 0, 2), slots.first())
    }
    @Test fun schedulerMergesAdjacentAndOverlappingWindowsWithoutBridgingGaps() {
        val merged = suggestMeetingSlots(listOf("a"), listOf(freeWindows("a", 30 to 60, 0 to 20, 15 to 30)), 0, 3600000, 60)
        assertEquals(1, merged.single().available)
        val gap = suggestMeetingSlots(listOf("a"), listOf(freeWindows("a", 0 to 29, 30 to 60)), 0, 3600000, 60)
        assertEquals(0, gap.single().available)
    }
    @Test fun schedulerCountsEachMemberOnceAndRejectsImpossibleRanges() {
        val slots = suggestMeetingSlots(listOf("a", "a", "b"), listOf(free("a", true)), 0, 3600000, 60)
        assertEquals(MeetingSlot(0, 3600000, 1, 1, 2), slots.single())
        assertTrue(suggestMeetingSlots(emptyList(), emptyList(), 0, 3600000, 30).isEmpty())
        assertTrue(suggestMeetingSlots(listOf("a"), emptyList(), Long.MIN_VALUE, Long.MAX_VALUE, 30).isEmpty())
        assertTrue(suggestMeetingSlots(listOf("a"), emptyList(), 0, 60000, 30).isEmpty())
    }
    @Test fun dailyAvailabilityDefaultsToFreeAndAppliesBusyOverrides() {
        val hour = 3_600_000L
        val zone = TimeZone.getTimeZone("UTC")
        val record = P1Record("a", mapOf("consented" to true, "timeZone" to "UTC", "windows" to listOf(
            AvailabilityWindow(9 * hour, 12 * hour, true).payload(),
            AvailabilityWindow(10 * hour, 11 * hour, false).payload()
        )))
        val schedule = MemberAvailability(record, zone)
        assertFalse(schedule.canAttend(8 * hour, 9 * hour))
        assertTrue(schedule.canAttend(9 * hour, 10 * hour))
        assertFalse(schedule.canAttend(10 * hour, 11 * hour))
        assertTrue(schedule.canAttend(11 * hour, 12 * hour))
        assertTrue(schedule.canAttend(24 * hour, 25 * hour))
        assertTrue(MemberAvailability(null, zone).canAttend(8 * hour, 9 * hour))
        assertEquals(listOf(false, true, false, true, false), schedule.segments(0L, 24 * hour).map { it.second })
    }
    @Test fun csvEscapesFormulaInjectionQuotesNewlinesAndKeepsUtcSnapshot() {
        for (value in listOf("=1+1", " +SUM(A1)", "-cmd", "@formula", "\tformula")) assertTrue(csvCell(value).startsWith("\"'"))
        assertEquals("\"line,\"\"quote\"\"\nnext\"", csvCell("line,\"quote\"\nnext"))
        val csv = projectCsv(w(listOf(ProjectTask(title = "=HYPERLINK()", dueAt = 0))), 1)
        assertTrue(csv.startsWith("\uFEFF"))
        assertTrue(csv.contains("1970-01-01T00:00:00.001Z"))
        assertTrue(csv.contains("1970-01-01T00:00:00.000Z"))
        assertTrue(csv.contains("\"'=HYPERLINK()\""))
        assertTrue(csv.contains("\"true\""))
    }
}
