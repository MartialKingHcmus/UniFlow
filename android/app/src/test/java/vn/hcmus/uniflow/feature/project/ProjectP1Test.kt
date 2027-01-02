package vn.hcmus.uniflow.feature.project

import org.junit.Assert.*
import org.junit.Test
import vn.hcmus.uniflow.feature.project.domain.*

class ProjectP1Test {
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
