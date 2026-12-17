package vn.hcmus.uniflow.feature.career.domain.model

data class PortfolioItem(
    val id: String,
    val ownerUid: String,
    val title: String,
    val role: String,
    val summary: String,
    val linkedProjectId: String? = null,
    val githubUrl: String? = null,
    val evidenceDocumentId: String? = null,
    val skillTags: List<String> = emptyList(),
    val isPublic: Boolean = false,
    val createdAtEpochMs: Long
)

data class CertificateRecord(
    val id: String,
    val ownerUid: String,
    val title: String,
    val issuer: String,
    val type: AchievementType,
    val issuedDate: String,
    val expiresDate: String? = null,
    val credentialUrl: String? = null,
    val evidenceDocumentId: String? = null
)
