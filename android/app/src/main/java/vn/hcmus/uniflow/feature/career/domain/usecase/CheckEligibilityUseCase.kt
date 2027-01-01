package vn.hcmus.uniflow.feature.career.domain.usecase

import kotlin.math.abs
import vn.hcmus.uniflow.core.model.AcademicSummary
import vn.hcmus.uniflow.feature.career.domain.model.CertificateRecord
import vn.hcmus.uniflow.feature.career.domain.model.CriterionStatus
import vn.hcmus.uniflow.feature.career.domain.model.EligibilityStatus
import vn.hcmus.uniflow.feature.career.domain.model.Opportunity
import vn.hcmus.uniflow.feature.career.domain.model.UserSkill

data class CriterionEvaluation(
    val criterionName: String,
    val requiredText: String,
    val actualText: String,
    val status: CriterionStatus
)

data class EligibilityEvaluation(
    val overallStatus: EligibilityStatus,
    val criteria: List<CriterionEvaluation>,
    val summaryNote: String
)

class CheckEligibilityUseCase(
    private val analyzeSkillGapUseCase: AnalyzeSkillGapUseCase = AnalyzeSkillGapUseCase()
) {
    operator fun invoke(
        opportunity: Opportunity,
        academicSummary: AcademicSummary?,
        academicConsent: Boolean,
        userSkills: List<UserSkill>,
        certificates: List<CertificateRecord>,
        todayIsoDate: String
    ): EligibilityEvaluation {
        val criteria = mutableListOf<CriterionEvaluation>()

        opportunity.minGpa?.let { minGpa ->
            val requiredScale = opportunity.gpaScale
            val requiredText = if (requiredScale != null) {
                "GPA >= $minGpa / $requiredScale"
            } else {
                "GPA >= $minGpa"
            }
            val (actualText, status) = when {
                !academicConsent -> "Chưa bật chia sẻ dữ liệu học vụ TV4" to CriterionStatus.UNKNOWN
                academicSummary?.gpa == null || academicSummary.gpaScale == null ->
                    "Chưa có dữ liệu GPA từ TV4" to CriterionStatus.UNKNOWN
                requiredScale != null && abs(academicSummary.gpaScale - requiredScale) > 0.01 ->
                    "Khác thang điểm (${academicSummary.gpa}/${academicSummary.gpaScale}), không tự quy đổi" to CriterionStatus.UNKNOWN
                academicSummary.gpa >= minGpa ->
                    "${academicSummary.gpa}/${academicSummary.gpaScale}" to CriterionStatus.MET
                else ->
                    "${academicSummary.gpa}/${academicSummary.gpaScale}" to CriterionStatus.NOT_MET
            }
            criteria.add(CriterionEvaluation("GPA", requiredText, actualText, status))
        }

        opportunity.minConductScore?.let { minConduct ->
            val (actualText, status) = when {
                !academicConsent -> "Chưa bật chia sẻ dữ liệu học vụ TV4" to CriterionStatus.UNKNOWN
                academicSummary?.conductScore == null -> "Chưa có điểm rèn luyện từ TV4" to CriterionStatus.UNKNOWN
                academicSummary.conductScore >= minConduct -> "${academicSummary.conductScore}" to CriterionStatus.MET
                else -> "${academicSummary.conductScore}" to CriterionStatus.NOT_MET
            }
            criteria.add(CriterionEvaluation("Điểm rèn luyện", ">= $minConduct", actualText, status))
        }

        opportunity.minEarnedCredits?.let { minCredits ->
            val (actualText, status) = when {
                !academicConsent -> "Chưa bật chia sẻ dữ liệu học vụ TV4" to CriterionStatus.UNKNOWN
                academicSummary?.earnedCredits == null -> "Chưa có tín chỉ tích lũy từ TV4" to CriterionStatus.UNKNOWN
                academicSummary.earnedCredits >= minCredits -> "${academicSummary.earnedCredits} tín chỉ" to CriterionStatus.MET
                else -> "${academicSummary.earnedCredits} tín chỉ" to CriterionStatus.NOT_MET
            }
            criteria.add(CriterionEvaluation("Tín chỉ tích lũy", ">= $minCredits tín chỉ", actualText, status))
        }

        if (opportunity.requiredSkills.isNotEmpty()) {
            val skillMatches = analyzeSkillGapUseCase.matchSkills(opportunity.requiredSkills, userSkills)
            skillMatches.forEach { match ->
                val actualText = when (match.status) {
                    CriterionStatus.MET -> "Đã có (${match.matchedSkill?.proficiency?.name})"
                    CriterionStatus.UNKNOWN -> "Mức BEGINNER, thiếu minh chứng"
                    CriterionStatus.NOT_MET -> "Chưa khai báo"
                }
                criteria.add(
                    CriterionEvaluation(
                        criterionName = "Kỹ năng: ${match.skillName}",
                        requiredText = match.skillName,
                        actualText = actualText,
                        status = match.status
                    )
                )
            }
        }

        opportunity.requiredCertificates.forEach { reqCert ->
            val reqKey = CareerValidators.normalizeSkillKey(reqCert)
            val matching = certificates.filter { cert ->
                val certKey = CareerValidators.normalizeSkillKey(cert.title)
                certKey.contains(reqKey) || reqKey.contains(certKey)
            }
            val active = matching.firstOrNull { cert ->
                val exp = cert.expiresDate
                exp == null || !CareerValidators.isValidIsoDate(todayIsoDate) || exp >= todayIsoDate
            }
            val (actualText, status) = when {
                active != null -> "Có: ${active.title}" to CriterionStatus.MET
                matching.isNotEmpty() -> "Chứng chỉ đã hết hạn (${matching.first().expiresDate})" to CriterionStatus.NOT_MET
                else -> "Chưa có chứng chỉ phù hợp" to CriterionStatus.NOT_MET
            }
            criteria.add(
                CriterionEvaluation(
                    criterionName = "Chứng chỉ: $reqCert",
                    requiredText = reqCert,
                    actualText = actualText,
                    status = status
                )
            )
        }

        val overall = when {
            criteria.isEmpty() -> EligibilityStatus.UNKNOWN
            criteria.any { it.status == CriterionStatus.NOT_MET } -> EligibilityStatus.INELIGIBLE
            criteria.any { it.status == CriterionStatus.UNKNOWN } -> EligibilityStatus.UNKNOWN
            else -> EligibilityStatus.ELIGIBLE
        }

        val note = when {
            criteria.isEmpty() -> "Cơ hội chưa có tiêu chí định lượng cấu trúc; đối chiếu trực tiếp thông báo gốc."
            overall == EligibilityStatus.ELIGIBLE -> "Đủ toàn bộ điều kiện định lượng đã cấu hình."
            overall == EligibilityStatus.INELIGIBLE -> "Chưa đáp ứng một hoặc nhiều điều kiện bắt buộc."
            else -> "Còn tiêu chí chưa đủ dữ liệu xác minh (UNKNOWN)."
        }

        return EligibilityEvaluation(
            overallStatus = overall,
            criteria = criteria,
            summaryNote = note
        )
    }
}
