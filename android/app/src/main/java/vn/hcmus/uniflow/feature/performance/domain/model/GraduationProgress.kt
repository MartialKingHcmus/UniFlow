package vn.hcmus.uniflow.feature.performance.domain.model

data class BlockProgress(
    val block: KnowledgeBlock,
    val earnedCredits: Int,
    val requiredCredits: Int
) {
    val progressPercent: Float
        get() = if (requiredCredits <= 0) 0f else (earnedCredits.toFloat() / requiredCredits).coerceIn(0f, 1f)
}

data class GraduationProgressSummary(
    val earnedCredits: Int,
    val totalRequiredCredits: Int,
    val cumulativeGpa: Double,
    val blockProgress: List<BlockProgress>,
    val remainingRequiredCourses: List<Course>
) {
    val overallPercent: Float
        get() = if (totalRequiredCredits <= 0) 0f else (earnedCredits.toFloat() / totalRequiredCredits).coerceIn(0f, 1f)
}
