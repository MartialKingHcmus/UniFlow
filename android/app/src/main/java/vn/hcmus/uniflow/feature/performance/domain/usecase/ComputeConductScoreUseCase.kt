package vn.hcmus.uniflow.feature.performance.domain.usecase

import kotlin.math.min
import kotlin.math.roundToInt
import vn.hcmus.uniflow.feature.performance.domain.model.ConductAuditWarning
import vn.hcmus.uniflow.feature.performance.domain.model.ConductAuditWarningCode
import vn.hcmus.uniflow.feature.performance.domain.model.ConductClassification
import vn.hcmus.uniflow.feature.performance.domain.model.ConductComputationResult
import vn.hcmus.uniflow.feature.performance.domain.model.ConductEntry
import vn.hcmus.uniflow.feature.performance.domain.model.ConductRubric
import vn.hcmus.uniflow.feature.performance.domain.model.RubricTemplateFactory

/**
 * Computes Conduct Score (`20`) with:
 * - Multi-level ceiling clamping (`criterion.maxPoints` -> `section.maxPoints` -> `rubric.maxTotal`)
 * - Anti-double-count deduplication by `(criterionId, activityRefId ?: id)`
 * - Negative / NaN / infinite point guard
 * - Strict separation between [ConductComputationResult.selfAssessedScore] and [ConductComputationResult.officialScore]
 */
class ComputeConductScoreUseCase {

    private data class PassSummary(
        val totalScore: Int,
        val sectionScores: Map<String, Int>,
        val criterionScores: Map<String, Int>,
        val warnings: List<ConductAuditWarning>,
        val validCount: Int
    )

    fun compute(
        termId: String,
        entries: List<ConductEntry>,
        rubric: ConductRubric = RubricTemplateFactory.defaultHcmusRubric()
    ): ConductComputationResult {
        val termEntries = entries.filter { it.termId == termId }
        val selfEntries = termEntries.filter { !it.isOfficial }
        val officialEntries = termEntries.filter { it.isOfficial }

        val selfPass = evaluatePass(rubric, selfEntries, checkMissingEvidence = true)
        val officialPass = if (officialEntries.isNotEmpty()) {
            evaluatePass(rubric, officialEntries, checkMissingEvidence = false)
        } else {
            null
        }

        val combinedWarnings = (selfPass.warnings + officialPass?.warnings.orEmpty()).distinct()
        val displayScore = officialPass?.totalScore ?: selfPass.totalScore

        return ConductComputationResult(
            termId = termId,
            selfAssessedScore = selfPass.totalScore,
            officialScore = officialPass?.totalScore,
            classification = ConductClassification.fromScore(displayScore),
            sectionScores = selfPass.sectionScores,
            criterionScores = selfPass.criterionScores,
            warnings = combinedWarnings,
            validEntryCount = selfPass.validCount + (officialPass?.validCount ?: 0)
        )
    }

    private fun evaluatePass(
        rubric: ConductRubric,
        entries: List<ConductEntry>,
        checkMissingEvidence: Boolean
    ): PassSummary {
        val validCriterionIds = rubric.sections.flatMap { it.criteria }.map { it.id }.toSet()
        val warnings = mutableListOf<ConductAuditWarning>()
        val seenKeys = mutableSetOf<String>()
        val rawByCriterion = mutableMapOf<String, Double>()
        var validCount = 0

        for (entry in entries) {
            if (!entry.points.isFinite() || entry.points < 0.0) {
                warnings += ConductAuditWarning(
                    code = ConductAuditWarningCode.INVALID_POINTS_IGNORED,
                    targetId = entry.id,
                    message = "Bỏ qua mục '${entry.title}' do điểm không hợp lệ (${entry.points})."
                )
                continue
            }
            if (entry.criterionId !in validCriterionIds) {
                warnings += ConductAuditWarning(
                    code = ConductAuditWarningCode.INVALID_POINTS_IGNORED,
                    targetId = entry.criterionId,
                    message = "Bỏ qua mục '${entry.title}' do tiêu chí '${entry.criterionId}' không thuộc rubric."
                )
                continue
            }
            val refToken = entry.activityRefId?.trim()?.takeIf { it.isNotEmpty() } ?: entry.id
            val dedupKey = "${entry.criterionId}|$refToken"
            if (!seenKeys.add(dedupKey)) {
                warnings += ConductAuditWarning(
                    code = ConductAuditWarningCode.DUPLICATE_ACTIVITY_IGNORED,
                    targetId = dedupKey,
                    message = "Bỏ qua trùng hoạt động '$refToken' ở tiêu chí ${entry.criterionId}."
                )
                continue
            }
            if (checkMissingEvidence && entry.evidence == null) {
                warnings += ConductAuditWarning(
                    code = ConductAuditWarningCode.MISSING_EVIDENCE,
                    targetId = entry.id,
                    message = "Mục '${entry.title}' chưa đính kèm ảnh minh chứng."
                )
            }
            rawByCriterion[entry.criterionId] = (rawByCriterion[entry.criterionId] ?: 0.0) + entry.points
            validCount += 1
        }

        val criterionScores = mutableMapOf<String, Int>()
        val sectionScores = mutableMapOf<String, Int>()
        var rawGrandTotal = 0

        for (section in rubric.sections) {
            var rawSectionSum = 0
            for (criterion in section.criteria) {
                val rawSum = rawByCriterion[criterion.id] ?: 0.0
                val rounded = rawSum.roundToInt().coerceAtLeast(0)
                val effective = min(rounded, criterion.maxPoints)
                if (rounded > criterion.maxPoints) {
                    warnings += ConductAuditWarning(
                        code = ConductAuditWarningCode.CRITERION_OVERFLOW_CAPPED,
                        targetId = criterion.id,
                        message = "Tiêu chí '${criterion.title}' bị chặn trần ở ${criterion.maxPoints}đ (tổng thô ${rounded}đ)."
                    )
                }
                criterionScores[criterion.id] = effective
                rawSectionSum += effective
            }
            val secEffective = min(rawSectionSum, section.maxPoints)
            if (rawSectionSum > section.maxPoints) {
                warnings += ConductAuditWarning(
                    code = ConductAuditWarningCode.SECTION_OVERFLOW_CAPPED,
                    targetId = section.id,
                    message = "Mục '${section.title}' bị chặn trần ở ${section.maxPoints}đ (tổng thành phần ${rawSectionSum}đ)."
                )
            }
            sectionScores[section.id] = secEffective
            rawGrandTotal += secEffective
        }

        val finalScore = min(rawGrandTotal, rubric.maxTotal).coerceIn(0, rubric.maxTotal)
        if (rawGrandTotal > rubric.maxTotal) {
            warnings += ConductAuditWarning(
                code = ConductAuditWarningCode.TOTAL_OVERFLOW_CAPPED,
                targetId = rubric.id,
                message = "Tổng điểm rèn luyện bị chặn trần ở ${rubric.maxTotal}đ."
            )
        }

        return PassSummary(
            totalScore = finalScore,
            sectionScores = sectionScores,
            criterionScores = criterionScores,
            warnings = warnings,
            validCount = validCount
        )
    }
}
