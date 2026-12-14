package vn.hcmus.uniflow.feature.project.domain

import java.io.Serializable
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

data class P1Record(val id: String, val values: Map<String, Any?> = emptyMap()) {
    fun text(key: String) = values[key] as? String ?: ""
    fun number(key: String) = (values[key] as? Number)?.toDouble() ?: 0.0
    fun version() = number("version").toInt()
    fun flag(key: String) = values[key] == true
    @Suppress("UNCHECKED_CAST") fun rows(key: String) = values[key] as? List<Map<String, Any?>> ?: emptyList()
    @Suppress("UNCHECKED_CAST") fun strings(key: String) = values[key] as? List<String> ?: emptyList()
}
data class P1Workspace(val capacity: List<P1Record> = emptyList(), val availability: List<P1Record> = emptyList(),
    val polls: List<P1Record> = emptyList(), val meetings: List<P1Record> = emptyList(), val minutes: List<P1Record> = emptyList(),
    val resources: List<P1Record> = emptyList(), val submissions: List<P1Record> = emptyList(), val deliverables: List<P1Record> = emptyList(),
    val votes: List<P1Record> = emptyList())
data class DraftTask(val title: String = "", val description: String = "", val hours: String = "0", val assigneeUid: String? = null,
    val due: String = "", val checklist: String = "", val milestoneIndex: Int? = null) : Serializable
data class PlanDraft(val requirements: String = "", val deliverables: String = "", val milestones: String = "",
    val tasks: List<DraftTask> = emptyList()) : Serializable
data class AiDraft(val kind: String, val fields: Map<String, List<Pair<String, String>>>, val model: String, val contextId: String)

data class Workload(val uid: String, val activeTasks: Int, val hours: Double, val capacity: Double?)
fun workloads(workspace: Workspace, data: P1Workspace) = workspace.members.map { member ->
    val tasks = workspace.tasks.filter { it.assigneeUid == member.uid && it.status != TaskStatus.DONE }
    Workload(member.uid, tasks.size, tasks.sumOf { it.estimatedHours }, data.capacity.firstOrNull { it.id == member.uid }?.number("availableHours"))
}
data class Allocation(val uid: String, val remainingHours: Double)
fun allocationCandidates(workspace: Workspace, data: P1Workspace, requiredSkill: String, hours: Double, reservedHours: Map<String, Double> = emptyMap()): List<Allocation> {
    if (requiredSkill.isBlank() || !hours.isFinite() || hours <= 0) return emptyList()
    val loads = workloads(workspace, data)
    return loads.mapNotNull { load ->
        val profile = data.capacity.firstOrNull { it.id == load.uid } ?: return@mapNotNull null
        if (profile.strings("skills").none { ProjectInput.searchKey(it) == ProjectInput.searchKey(requiredSkill) }) return@mapNotNull null
        val free = (load.capacity ?: return@mapNotNull null) - load.hours - (reservedHours[load.uid] ?: 0.0)
        if (free < hours) null else Allocation(load.uid, free)
    }.sortedWith(compareByDescending<Allocation> { it.remainingHours }.thenBy { it.uid })
}
data class MeetingSlot(val startAt: Long, val endAt: Long, val available: Int, val unknown: Int, val total: Int)
fun suggestMeetingSlots(memberIds: List<String>, availability: List<P1Record>, from: Long, to: Long, durationMinutes: Int): List<MeetingSlot> {
    if (from >= to || to - from > 12 * 3600000 || durationMinutes !in 15..240) return emptyList()
    val duration = durationMinutes * 60000L
    val known = memberIds.mapNotNull { uid -> availability.firstOrNull { it.id == uid && it.flag("consented") && it.number("startAt") <= from && it.number("endAt") >= to } }
    val slots = mutableListOf<MeetingSlot>()
    var cursor = from
    while (cursor + duration <= to && slots.size < 100) {
        val count = known.count { record -> record.rows("intervals").any { row ->
            (row["startAt"] as? Number)?.toLong()?.let { it <= cursor } == true &&
                (row["endAt"] as? Number)?.toLong()?.let { it >= cursor + duration } == true
        } }
        slots += MeetingSlot(cursor, cursor + duration, count, memberIds.size - known.size, memberIds.size)
        cursor += 15 * 60000L
    }
    return slots.sortedWith(compareByDescending<MeetingSlot> { it.available }.thenBy { it.startAt }).take(5)
}
enum class RiskKind { OVERDUE, BLOCKED, UNASSIGNED, MILESTONE_DUE, OVER_CAPACITY }
data class ProjectRisk(val kind: RiskKind, val reference: String, val count: Int = 1)
fun projectRisks(workspace: Workspace, data: P1Workspace, now: Long): List<ProjectRisk> = buildList {
    workspace.tasks.filter { it.status != TaskStatus.DONE }.forEach { task ->
        if (task.isOverdue(now)) add(ProjectRisk(RiskKind.OVERDUE, task.title))
        if (task.status == TaskStatus.BLOCKED) add(ProjectRisk(RiskKind.BLOCKED, task.title))
        if (task.assigneeUid == null) add(ProjectRisk(RiskKind.UNASSIGNED, task.title))
    }
    workspace.milestones.filter { it.dueAt != null && it.dueAt <= now + 3 * 86400000L }.forEach { milestone ->
        val left = workspace.tasks.count { it.milestoneId == milestone.id && it.status != TaskStatus.DONE }
        if (left > 0) add(ProjectRisk(RiskKind.MILESTONE_DUE, milestone.title, left))
    }
    workloads(workspace, data).filter { it.capacity != null && it.hours > it.capacity }.forEach { add(ProjectRisk(RiskKind.OVER_CAPACITY, it.uid)) }
}
fun csvCell(value: String): String {
    // Spreadsheet formula injection also accepts leading whitespace/control characters.
    val safe = if (value.trimStart().firstOrNull() in listOf('=', '+', '-', '@') || value.firstOrNull() in listOf('\t', '\r', '\n')) "'" + value else value
    return "\"" + safe.replace("\"", "\"\"") + "\""
}
fun projectCsv(workspace: Workspace, now: Long): String {
    val utc = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.ROOT).apply { timeZone = TimeZone.getTimeZone("UTC") }
    val generated = utc.format(Date(now))
    val header = listOf("generated_at_utc", "project", "task", "status", "assignee", "estimated_hours", "due_at_utc", "overdue", "milestone")
    val rows = workspace.tasks.map { task -> listOf(generated, workspace.project.title, task.title, task.status.name,
        workspace.members.firstOrNull { it.uid == task.assigneeUid }?.email.orEmpty(), task.estimatedHours.toString(),
        task.dueAt?.let { utc.format(Date(it)) }.orEmpty(), task.isOverdue(now).toString(),
        workspace.milestones.firstOrNull { it.id == task.milestoneId }?.title.orEmpty()) }
    return "\uFEFF" + (listOf(header) + rows).joinToString("\r\n") { row -> row.joinToString(",", transform = ::csvCell) } + "\r\n"
}
