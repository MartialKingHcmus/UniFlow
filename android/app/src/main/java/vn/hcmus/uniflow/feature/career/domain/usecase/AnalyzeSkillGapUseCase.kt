package vn.hcmus.uniflow.feature.career.domain.usecase

import vn.hcmus.uniflow.feature.career.domain.model.CriterionStatus
import vn.hcmus.uniflow.feature.career.domain.model.SavedJobDescription
import vn.hcmus.uniflow.feature.career.domain.model.SkillGapResult
import vn.hcmus.uniflow.feature.career.domain.model.SkillProficiency
import vn.hcmus.uniflow.feature.career.domain.model.SkillRequirementMatch
import vn.hcmus.uniflow.feature.career.domain.model.UserSkill

class AnalyzeSkillGapUseCase {

    fun analyzeJobDescription(
        jd: SavedJobDescription,
        userSkills: List<UserSkill>
    ): SkillGapResult {
        val requiredMatches = matchSkills(jd.requiredSkills, userSkills)
        val preferredMatches = matchSkills(jd.preferredSkills, userSkills)
        val matchedRequired = requiredMatches.count { it.status == CriterionStatus.MET }
        val totalRequired = requiredMatches.size
        val matchRate = if (totalRequired > 0) {
            matchedRequired.toDouble() / totalRequired.toDouble()
        } else {
            null
        }
        return SkillGapResult(
            jdId = jd.id,
            requiredMatches = requiredMatches,
            preferredMatches = preferredMatches,
            matchedRequiredCount = matchedRequired,
            totalRequiredCount = totalRequired,
            matchRate = matchRate
        )
    }

    fun matchSkills(
        requiredSkillNames: List<String>,
        userSkills: List<UserSkill>
    ): List<SkillRequirementMatch> {
        val groupedByAlias = userSkills.groupBy { normalizeSkillAlias(it.name) }
        return requiredSkillNames.map { rawName ->
            val aliasKey = normalizeSkillAlias(rawName)
            val candidates = groupedByAlias[aliasKey].orEmpty()
            val bestSkill = candidates.maxWithOrNull(
                compareBy<UserSkill> { hasEvidence(it) }
                    .thenBy { proficiencyRank(it.proficiency) }
            )
            val status = when {
                bestSkill == null -> CriterionStatus.NOT_MET
                bestSkill.proficiency != SkillProficiency.BEGINNER || hasEvidence(bestSkill) -> CriterionStatus.MET
                else -> CriterionStatus.UNKNOWN
            }
            SkillRequirementMatch(
                skillName = rawName,
                normalizedKey = aliasKey,
                status = status,
                matchedSkill = bestSkill
            )
        }
    }

    private fun hasEvidence(skill: UserSkill): Boolean {
        return !skill.evidenceUrl.isNullOrBlank() ||
            !skill.linkedDocumentId.isNullOrBlank() ||
            !skill.linkedCourseId.isNullOrBlank()
    }

    private fun proficiencyRank(proficiency: SkillProficiency): Int = when (proficiency) {
        SkillProficiency.BEGINNER -> 1
        SkillProficiency.INTERMEDIATE -> 2
        SkillProficiency.ADVANCED -> 3
    }

    companion object {
        private val SKILL_ALIASES = mapOf(
            "js" to "javascript",
            "javascript" to "javascript",
            "ecmascript" to "javascript",
            "ts" to "typescript",
            "typescript" to "typescript",
            "compose" to "jetpack compose",
            "android compose" to "jetpack compose",
            "jetpack compose" to "jetpack compose",
            "py" to "python",
            "python" to "python",
            "python3" to "python",
            "k8s" to "kubernetes",
            "kubernetes" to "kubernetes",
            "rest" to "rest api",
            "rest api" to "rest api",
            "restful" to "rest api",
            "restful api" to "rest api",
            "postgres" to "postgresql",
            "postgresql" to "postgresql"
        )

        fun normalizeSkillAlias(raw: String): String {
            val base = CareerValidators.normalizeSkillKey(raw)
            return SKILL_ALIASES[base] ?: base
        }
    }
}
