package vn.hcmus.uniflow.feature.career.data.dto

data class CareerPositionDto(
    val id: String = "",
    val title: String = "",
    val category: String = "",
    val summary: String = "",
    val suggestedSkills: List<String> = emptyList(),
    val resourceUrl: String? = null,
    val isCustom: Boolean = false,
    val ownerUid: String? = null
)

data class CareerGoalDto(
    val id: String = "",
    val ownerUid: String = "",
    val positionId: String? = null,
    val targetTitle: String = "",
    val targetDate: String? = null,
    val status: String = "PLANNING",
    val notes: String = "",
    val createdAtEpochMs: Long = 0L,
    val updatedAtEpochMs: Long = 0L
)

data class UserSkillDto(
    val id: String = "",
    val ownerUid: String = "",
    val normalizedKey: String = "",
    val name: String = "",
    val category: String = "TECHNICAL",
    val proficiency: String = "BEGINNER",
    val evidenceUrl: String? = null,
    val linkedDocumentId: String? = null,
    val linkedCourseId: String? = null
)

data class SavedJobDescriptionDto(
    val id: String = "",
    val ownerUid: String = "",
    val company: String = "",
    val positionTitle: String = "",
    val sourceUrl: String? = null,
    val rawContent: String = "",
    val requiredSkills: List<String> = emptyList(),
    val preferredSkills: List<String> = emptyList(),
    val savedAtEpochMs: Long = 0L
)

data class RoadmapItemDto(
    val id: String = "",
    val title: String = "",
    val stage: String = "YEAR_1_2",
    val orderIndex: Int = 0,
    val prerequisiteItemId: String? = null,
    val deadlineDate: String? = null,
    val completed: Boolean = false,
    val syncToCalendar: Boolean = false
)

data class CareerRoadmapDto(
    val id: String = "",
    val ownerUid: String = "",
    val templateId: String? = null,
    val title: String = "",
    val targetRoleTitle: String = "",
    val items: List<RoadmapItemDto> = emptyList(),
    val updatedAtEpochMs: Long = 0L
)

data class OpportunityDto(
    val id: String = "",
    val title: String = "",
    val category: String = "SCHOLARSHIP",
    val organizer: String = "",
    val sourceId: String? = null,
    val externalId: String? = null,
    val sourceUrl: String = "",
    val summary: String = "",
    val deadlineDate: String? = null,
    val status: String = "PENDING_REVIEW",
    val visibility: String = "PUBLIC",
    val ownerUid: String? = null,
    val createdAtEpochMs: Long = 0L,
    val isSampleFixture: Boolean = false,
    val minGpa: Double? = null,
    val gpaScale: Double? = null,
    val minConductScore: Double? = null,
    val minEarnedCredits: Int? = null,
    val eligibleMajors: List<String> = emptyList(),
    val eligibleYearLevels: List<Int> = emptyList(),
    val requiredSkills: List<String> = emptyList(),
    val requiredCertificates: List<String> = emptyList()
)

data class ChecklistItemDto(
    val id: String = "",
    val label: String = "",
    val completed: Boolean = false,
    val isSensitiveIdentityDoc: Boolean = false
)

data class ApplicationRecordDto(
    val id: String = "",
    val ownerUid: String = "",
    val opportunityId: String = "",
    val opportunityTitle: String = "",
    val status: String = "SAVED",
    val stage: String = "NONE",
    val checklist: List<ChecklistItemDto> = emptyList(),
    val deadlineDate: String? = null,
    val interviewAtEpochMs: Long? = null,
    val interviewNotes: String = "",
    val linkedDocumentIds: List<String> = emptyList(),
    val syncToCalendar: Boolean = false,
    val createdAtEpochMs: Long = 0L,
    val submittedAtEpochMs: Long? = null
)

data class PortfolioItemDto(
    val id: String = "",
    val ownerUid: String = "",
    val title: String = "",
    val role: String = "",
    val summary: String = "",
    val linkedProjectId: String? = null,
    val githubUrl: String? = null,
    val evidenceDocumentId: String? = null,
    val skillTags: List<String> = emptyList(),
    val isPublic: Boolean = false,
    val createdAtEpochMs: Long = 0L
)

data class CertificateRecordDto(
    val id: String = "",
    val ownerUid: String = "",
    val title: String = "",
    val issuer: String = "",
    val type: String = "CERTIFICATE",
    val issuedDate: String = "",
    val expiresDate: String? = null,
    val credentialUrl: String? = null,
    val evidenceDocumentId: String? = null
)
