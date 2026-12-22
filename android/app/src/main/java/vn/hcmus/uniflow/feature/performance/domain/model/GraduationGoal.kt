package vn.hcmus.uniflow.feature.performance.domain.model

enum class GraduationClassification(
    val label: String,
    val minGpa: Double
) {
    EXCELLENT("Xuất sắc", 3.60),
    GOOD("Giỏi", 3.20),
    FAIR("Khá", 2.50),
    AVERAGE("Trung bình", 2.00)
}

data class GraduationGoal(
    val classification: GraduationClassification = GraduationClassification.GOOD,
    val targetGpa: Double = classification.minGpa,
    val totalRequiredCredits: Int = 138
)

data class SimulationResult(
    val currentGpa: Double,
    val gpaCredits: Int,
    val earnedCredits: Int,
    val remainingCredits: Int,
    val requiredAverage: Double,
    val isFeasible: Boolean,
    val nullableCurrentGpa: Double? = if (gpaCredits > 0) currentGpa else null,
    val alreadyAchieved: Boolean = false,
    val maxPossibleGpa: Double? = null
)
