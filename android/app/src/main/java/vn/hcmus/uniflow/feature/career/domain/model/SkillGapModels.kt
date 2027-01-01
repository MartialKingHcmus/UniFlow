package vn.hcmus.uniflow.feature.career.domain.model

data class SkillRequirementMatch(
    val skillName: String,
    val normalizedKey: String,
    val status: CriterionStatus,
    val matchedSkill: UserSkill? = null
)

data class SkillGapResult(
    val jdId: String,
    val requiredMatches: List<SkillRequirementMatch>,
    val preferredMatches: List<SkillRequirementMatch>,
    val matchedRequiredCount: Int,
    val totalRequiredCount: Int,
    val matchRate: Double?
)
