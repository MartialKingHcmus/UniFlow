package vn.hcmus.uniflow.feature.project.domain

import java.io.Serializable

internal data class BlueprintTask(val title: String, val description: String, val assignee: Int, val hours: Double,
    val checklist: List<String>) : Serializable
internal data class BlueprintWeek(
    val milestone: String, val meetingTitle: String, val purpose: String, val dueAt: Long, val meetingStart: Long,
    val tasks: List<BlueprintTask>, val phaseTitle: String
) : Serializable

internal data class ProjectBlueprint(
    val startAt: Long, val teamSize: Int, val slots: List<MemberSlot>, val weeks: List<BlueprintWeek>, val ownerRole: String,
    val template: ProjectTemplate, val templateLocale: String
) : Serializable {
    fun payload(ownerSlotId: String?) = mapOf(
        "confirmed" to true, "startAt" to startAt, "teamSize" to teamSize,
        "templateId" to template.id, "templateLocale" to templateLocale,
        "ownerRole" to ownerRole.ifBlank { null }, "ownerSlotId" to ownerSlotId,
        "slots" to slots.map { mapOf("name" to it.name, "role" to it.role) },
        "weeks" to weeks.map { week ->
            mapOf("milestone" to week.milestone, "meetingTitle" to week.meetingTitle, "purpose" to week.purpose,
                "tasks" to week.tasks.map { task ->
                    mapOf("title" to task.title, "description" to task.description, "assignee" to task.assignee,
                        "hours" to task.hours, "checklist" to task.checklist)
                })
        }
    )

    companion object {
        fun read(value: Map<String, Any?>): ProjectBlueprint {
            val record = P1Record("new-project", value)
            return ProjectBlueprint(record.number("startAt").toLong(), record.number("teamSize").toInt(),
                record.rows("slots").mapIndexed { index, raw ->
                    val slot = P1Record("slot-${index + 1}", raw)
                    MemberSlot(slot.id, slot.text("name"), slot.text("role"), number = index + 1)
                },
                record.rows("weeks").map { raw ->
                    val week = P1Record("week", raw)
                    BlueprintWeek(week.text("milestone"), week.text("meetingTitle"), week.text("purpose"),
                        week.number("dueAt").toLong(), week.number("meetingStart").toLong(),
                        week.rows("tasks").map { rawTask ->
                            val task = P1Record("task", rawTask)
                            BlueprintTask(task.text("title"), task.text("description"), task.number("assignee").toInt(),
                                task.number("hours"), task.strings("checklist"))
                        }, week.text("phaseTitle"))
                }, record.text("ownerRole"), ProjectTemplate.read(record.text("templateId")),
                record.text("templateLocale").ifBlank { "en" })
        }
    }
}
