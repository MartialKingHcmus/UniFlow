package vn.hcmus.uniflow.feature.performance.domain.model

/**
 * Current 5-tier HCMUS conduct score classification per Sổ tay HCMUS Điều 18
 * (`https://stsv.hcmus.edu.vn/quy-che-diem-ren-luyen`):
 * `>= 90` Xuất sắc, `80–89` Tốt, `70–79` Khá, `50–69` Trung bình, `< 50` Yếu (no separate Kém).
 */
enum class ConductClassification(val label: String) {
    EXCELLENT("Xuất sắc"),
    GOOD("Tốt"),
    FAIR("Khá"),
    AVERAGE("Trung bình"),
    WEAK("Yếu");

    companion object {
        fun fromScore(score: Int): ConductClassification = when {
            score >= 90 -> EXCELLENT
            score >= 80 -> GOOD
            score >= 70 -> FAIR
            score >= 50 -> AVERAGE
            else -> WEAK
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
