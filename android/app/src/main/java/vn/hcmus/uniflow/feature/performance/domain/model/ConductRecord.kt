package vn.hcmus.uniflow.feature.performance.domain.model

enum class ConductClassification(val label: String) {
    EXCELLENT("Xuất sắc"),
    GOOD("Tốt"),
    FAIR("Khá"),
    AVERAGE("Trung bình"),
    WEAK("Yếu"),
    POOR("Kém");

    companion object {
        fun fromScore(score: Int): ConductClassification = when {
            score >= 90 -> EXCELLENT
            score >= 80 -> GOOD
            score >= 65 -> FAIR
            score >= 50 -> AVERAGE
            score >= 35 -> WEAK
            else -> POOR
        }
    }
}

/**
 * Conduct score record per semester (`conductRecords` collection),
 * completely independent from GPA.
 */
data class ConductRecord(
    val id: String,
    val semesterCode: String,
    val studyScore: Int,
    val communityScore: Int,
    val movementScore: Int
) {
    val totalScore: Int
        get() = (studyScore + communityScore + movementScore).coerceIn(0, 100)

    val classification: ConductClassification
        get() = ConductClassification.fromScore(totalScore)
}
