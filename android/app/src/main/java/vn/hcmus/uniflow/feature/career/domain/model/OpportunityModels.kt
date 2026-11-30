package vn.hcmus.uniflow.feature.career.domain.model

data class Opportunity(
    val id: String,
    val title: String,
    val category: OpportunityCategory,
    val organizer: String,
    val sourceId: String? = null,
    val externalId: String? = null,
    val sourceUrl: String,
    val summary: String,
    val deadlineDate: String? = null,
    val status: OpportunityStatus,
    val visibility: OpportunityVisibility,
    val ownerUid: String? = null,
    val createdAtEpochMs: Long,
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
