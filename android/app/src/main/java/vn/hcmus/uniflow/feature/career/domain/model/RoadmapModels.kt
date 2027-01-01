package vn.hcmus.uniflow.feature.career.domain.model

enum class AcademicStage(val label: String) {
    YEAR_1_2("Năm 1–2: Nền tảng"),
    YEAR_3("Năm 3: Chuyên sâu & Đồ án"),
    YEAR_4("Năm 4: Thực tập & Tốt nghiệp")
}

data class RoadmapItem(
    val id: String,
    val title: String,
    val stage: AcademicStage,
    val orderIndex: Int,
    val prerequisiteItemId: String? = null,
    val deadlineDate: String? = null,
    val completed: Boolean = false,
    val syncToCalendar: Boolean = false
)

data class CareerRoadmap(
    val id: String,
    val ownerUid: String,
    val templateId: String? = null,
    val title: String,
    val targetRoleTitle: String,
    val items: List<RoadmapItem>,
    val updatedAtEpochMs: Long
) {
    val progressPercent: Int
        get() = if (items.isEmpty()) 0 else (items.count { it.completed } * 100) / items.size
}

data class RoadmapTemplate(
    val id: String,
    val title: String,
    val targetRoleTitle: String,
    val items: List<RoadmapItem>
)
