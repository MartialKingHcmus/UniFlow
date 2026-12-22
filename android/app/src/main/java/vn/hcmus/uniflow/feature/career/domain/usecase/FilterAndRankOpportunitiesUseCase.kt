package vn.hcmus.uniflow.feature.career.domain.usecase

import vn.hcmus.uniflow.core.model.AcademicSummary
import vn.hcmus.uniflow.feature.career.domain.model.CertificateRecord
import vn.hcmus.uniflow.feature.career.domain.model.EligibilityStatus
import vn.hcmus.uniflow.feature.career.domain.model.Opportunity
import vn.hcmus.uniflow.feature.career.domain.model.OpportunityCategory
import vn.hcmus.uniflow.feature.career.domain.model.UserSkill

data class OpportunityFilterCriteria(
    val searchQuery: String = "",
    val category: OpportunityCategory? = null,
    val savedOnly: Boolean = false,
    val savedIds: Set<String> = emptySet(),
    val majorQuery: String = "",
    val yearLevel: Int? = null,
    val hideKnownIneligible: Boolean = false,
    val sortByNearestDeadline: Boolean = false,
    val todayIsoDate: String
)

data class OpportunityRecommendationItem(
    val opportunity: Opportunity,
    val eligibility: EligibilityEvaluation,
    val recommendationReasons: List<String>
)

class FilterAndRankOpportunitiesUseCase(
    private val checkEligibilityUseCase: CheckEligibilityUseCase = CheckEligibilityUseCase()
) {
    operator fun invoke(
        opportunities: List<Opportunity>,
        criteria: OpportunityFilterCriteria,
        academicSummary: AcademicSummary?,
        academicConsent: Boolean,
        userSkills: List<UserSkill>,
        certificates: List<CertificateRecord>
    ): List<OpportunityRecommendationItem> {
        val trimmedQuery = criteria.searchQuery.trim()
        val trimmedMajor = criteria.majorQuery.trim()

        val evaluated = opportunities
            .asSequence()
            .filter { opp -> criteria.category == null || opp.category == criteria.category }
            .filter { opp -> !criteria.savedOnly || opp.id in criteria.savedIds }
            .filter { opp ->
                trimmedQuery.isEmpty() ||
                    opp.title.contains(trimmedQuery, ignoreCase = true) ||
                    opp.organizer.contains(trimmedQuery, ignoreCase = true) ||
                    opp.summary.contains(trimmedQuery, ignoreCase = true)
            }
            .filter { opp ->
                trimmedMajor.isEmpty() ||
                    opp.eligibleMajors.isEmpty() ||
                    opp.eligibleMajors.any { it.contains(trimmedMajor, ignoreCase = true) }
            }
            .filter { opp ->
                criteria.yearLevel == null ||
                    opp.eligibleYearLevels.isEmpty() ||
                    criteria.yearLevel in opp.eligibleYearLevels
            }
            .map { opp ->
                val eligibility = checkEligibilityUseCase(
                    opportunity = opp,
                    academicSummary = academicSummary,
                    academicConsent = academicConsent,
                    userSkills = userSkills,
                    certificates = certificates,
                    todayIsoDate = criteria.todayIsoDate
                )
                val reasons = buildReasons(opp, eligibility, criteria, trimmedMajor)
                OpportunityRecommendationItem(
                    opportunity = opp,
                    eligibility = eligibility,
                    recommendationReasons = reasons
                )
            }
            // Keep UNKNOWN items when hideKnownIneligible is enabled so unclear records are never hidden silently.
            .filter { item ->
                !criteria.hideKnownIneligible || item.eligibility.overallStatus != EligibilityStatus.INELIGIBLE
            }
            .toList()

        return if (criteria.sortByNearestDeadline) {
            evaluated.sortedWith(deadlineComparator(criteria.todayIsoDate))
        } else {
            evaluated
        }
    }

    private fun buildReasons(
        opp: Opportunity,
        eligibility: EligibilityEvaluation,
        criteria: OpportunityFilterCriteria,
        trimmedMajor: String
    ): List<String> {
        val reasons = mutableListOf<String>()
        when (eligibility.overallStatus) {
            EligibilityStatus.ELIGIBLE -> reasons.add("Đủ điều kiện sơ bộ")
            EligibilityStatus.UNKNOWN -> reasons.add("Cần kiểm tra thêm điều kiện")
            EligibilityStatus.INELIGIBLE -> reasons.add("Chưa đạt điều kiện cấu trúc")
        }
        if (trimmedMajor.isNotEmpty() && opp.eligibleMajors.any { it.contains(trimmedMajor, ignoreCase = true) }) {
            reasons.add("Phù hợp ngành $trimmedMajor")
        }
        if (criteria.yearLevel != null && criteria.yearLevel in opp.eligibleYearLevels) {
            reasons.add("Phù hợp năm ${criteria.yearLevel}")
        }
        opp.deadlineDate?.let { deadline ->
            reasons.add("Hạn nộp: $deadline")
        }
        if (opp.id in criteria.savedIds) {
            reasons.add("Đã lưu")
        }
        return reasons
    }

    private fun deadlineComparator(todayIsoDate: String): Comparator<OpportunityRecommendationItem> {
        return Comparator { a, b ->
            val dateA = a.opportunity.deadlineDate
            val dateB = b.opportunity.deadlineDate
            val bucketA = deadlineBucket(dateA, todayIsoDate)
            val bucketB = deadlineBucket(dateB, todayIsoDate)
            if (bucketA != bucketB) {
                bucketA.compareTo(bucketB)
            } else {
                when (bucketA) {
                    0 -> (dateA ?: "").compareTo(dateB ?: "")
                    2 -> (dateB ?: "").compareTo(dateA ?: "")
                    else -> b.opportunity.createdAtEpochMs.compareTo(a.opportunity.createdAtEpochMs)
                }
            }
        }
    }

    private fun deadlineBucket(deadlineDate: String?, todayIsoDate: String): Int = when {
        deadlineDate == null -> 1
        deadlineDate >= todayIsoDate -> 0
        else -> 2
    }
}
