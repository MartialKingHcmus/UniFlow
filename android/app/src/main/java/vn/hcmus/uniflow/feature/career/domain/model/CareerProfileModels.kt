package vn.hcmus.uniflow.feature.career.domain.model

data class CareerPosition(
    val id: String,
    val title: String,
    val category: String,
    val summary: String,
    val suggestedSkills: List<String>,
    val resourceUrl: String? = null,
    val isCustom: Boolean = false
)

data class CareerGoal(
    val id: String,
    val ownerUid: String,
    val positionId: String? = null,
    val targetTitle: String,
    val targetDate: String? = null,
    val status: GoalStatus,
    val notes: String = "",
    val createdAtEpochMs: Long,
    val updatedAtEpochMs: Long
)

data class UserSkill(
    val id: String,
    val ownerUid: String,
    val normalizedKey: String,
    val name: String,
    val category: SkillCategory,
    val proficiency: SkillProficiency,
    val evidenceUrl: String? = null,
    val linkedDocumentId: String? = null,
    val linkedCourseId: String? = null
)

data class SavedJobDescription(
    val id: String,
    val ownerUid: String,
    val company: String,
    val positionTitle: String,
    val sourceUrl: String? = null,
    val rawContent: String,
    val requiredSkills: List<String>,
    val preferredSkills: List<String> = emptyList(),
    val savedAtEpochMs: Long
)
