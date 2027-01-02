package vn.hcmus.uniflow.feature.career.domain.model

data class ChecklistItem(
    val id: String,
    val label: String,
    val completed: Boolean = false,
    val isSensitiveIdentityDoc: Boolean = false
)

data class ApplicationRecord(
    val id: String,
    val ownerUid: String,
    val opportunityId: String,
    val opportunityTitle: String,
    val status: ApplicationStatus,
    val stage: ApplicationStage = ApplicationStage.NONE,
    val checklist: List<ChecklistItem> = emptyList(),
    val deadlineDate: String? = null,
    val interviewAtEpochMs: Long? = null,
    val interviewNotes: String = "",
    val linkedDocumentIds: List<String> = emptyList(),
    val syncToCalendar: Boolean = false,
    val createdAtEpochMs: Long,
    val submittedAtEpochMs: Long? = null
)
