package vn.hcmus.uniflow.feature.project.domain

enum class TaskStatus(val label: String) {
    TODO("Cần làm"), IN_PROGRESS("Đang làm"), REVIEW("Chờ duyệt"), DONE("Hoàn thành"), BLOCKED("Bị chặn")
}
enum class ProjectTemplate(val id: String) {
    STANDARD("standard"), SCRUM("scrum"), KANBAN("kanban"), SCRUMBAN("scrumban"), XP("xp"), WATERFALL("waterfall");

    companion object {
        fun read(id: String?) = entries.firstOrNull { it.id == id } ?: STANDARD
    }
}

data class Project(val id: String = "", val title: String = "", val description: String = "", val ownerUid: String = "",
    val courseId: String? = null, val deadlineAt: Long? = null, val version: Int = 1,
    val icon: String = "folder", val iconColor: String = "theme", val slots: List<MemberSlot> = emptyList(),
    val courseName: String = "", val linkedCourseName: String = "", val memberCount: Int? = null,
    val template: ProjectTemplate = ProjectTemplate.STANDARD) : java.io.Serializable
data class MemberSlot(val id: String, val name: String, val role: String, val memberUid: String? = null, val number: Int) : java.io.Serializable
data class Member(val uid: String, val email: String, val role: String)
data class JoinRequest(val uid: String, val email: String, val slotId: String? = null)
data class ChecklistItem(val title: String, val done: Boolean = false) : java.io.Serializable
data class ProjectTask(val id: String = "", val title: String = "", val description: String = "",
    val status: TaskStatus = TaskStatus.TODO, val priority: String = "MEDIUM", val assigneeUid: String? = null,
    val milestoneId: String? = null, val dueAt: Long? = null, val estimatedHours: Double = 0.0,
    val checklist: List<ChecklistItem> = emptyList(), val completedAt: Long? = null, val version: Int = 1,
    val reviewRequired: Boolean = false, val latestSubmissionId: String? = null, val assigneeSlotId: String? = null) : java.io.Serializable {
    fun isOverdue(now: Long) = status != TaskStatus.DONE && dueAt != null && dueAt < now
}
data class Milestone(val id: String = "", val title: String = "", val dueAt: Long? = null, val version: Int = 1) : java.io.Serializable
data class Activity(val id: String, val taskId: String, val actorUid: String, val action: String, val at: Long,
    val previousStatus: String?, val nextStatus: String?)
data class Workspace(val project: Project, val tasks: List<ProjectTask> = emptyList(), val members: List<Member> = emptyList(),
    val requests: List<JoinRequest> = emptyList(), val milestones: List<Milestone> = emptyList(), val history: List<Activity> = emptyList())
data class Progress(val total: Int, val done: Int, val overdue: Int) {
    val percent: Int? get() = if (total == 0) null else (100.0 * done / total).toInt()
}
fun progress(tasks: List<ProjectTask>, now: Long) = Progress(tasks.size, tasks.count { it.status == TaskStatus.DONE }, tasks.count { it.isOverdue(now) })
