package vn.hcmus.uniflow.feature.performance.domain.model

enum class AuditAllocationStatus {
    OPTIMAL,
    HEURISTIC_FALLBACK_BOUNDED
}

enum class BlockAuditStatus(val label: String) {
    PASSED("Đạt"),
    NOT_MET("Chưa đạt"),
    UNKNOWN_RULE("Chưa rõ quy chế")
}

data class UnknownRuleItem(
    val ruleId: String,
    val title: String,
    val reason: String
)

data class BlockAuditSummary(
    val blockId: String,
    val blockName: String,
    val earnedCredits: Int,
    val requiredCredits: Int,
    val status: BlockAuditStatus,
    val assignedCourseCodes: List<String>,
    val explanation: String
) {
    val progressPercent: Float
        get() = if (requiredCredits <= 0) 0f else (earnedCredits.toFloat() / requiredCredits).coerceIn(0f, 1f)
}

data class DegreeAuditReport(
    val id: String,
    val curriculumVersionId: String,
    val algorithmVersion: String = "constrained-mrv-v2",
    val allocationStatus: AuditAllocationStatus,
    val maxExpandedStates: Int = 20_000,
    val maxTimeMs: Long = 150L,
    val allocationResult: Map<String, String>,
    val blockSummaries: List<BlockAuditSummary>,
    val unknownRules: List<UnknownRuleItem>,
    val missingMandatoryCourses: List<Course>,
    val totalEarnedCredits: Int,
    val totalRequiredCredits: Int,
    val computedAtEpochMs: Long
)
