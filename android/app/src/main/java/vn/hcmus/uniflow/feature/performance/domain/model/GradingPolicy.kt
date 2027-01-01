package vn.hcmus.uniflow.feature.performance.domain.model

enum class RetakePolicy(val label: String) {
    BEST("Lấy điểm cao nhất"),
    LATEST("Lấy lần học gần nhất")
}

data class GradeScaleBand(
    val minScore10: Double,
    val score4: Double,
    val letter: String,
    val isPassing: Boolean = score4 >= 1.0
)

enum class GradingScalePreset(val label: String) {
    MOET_TT08_2021("Dự thảo Bộ GD&ĐT (TT 08/2021 — Đạt ≥ 4.0)"),
    HCMUS_PASS_5_0("Dự thảo HCMUS (Đạt ≥ 5.0)")
}

data class GradingPolicy(
    val id: String = "default",
    val retakePolicy: RetakePolicy = RetakePolicy.BEST,
    val verifiedWithUniversity: Boolean = false,
    val scaleTable: List<GradeScaleBand> = defaultMoetScaleTable()
) {
    fun activePreset(): GradingScalePreset =
        if (scaleTable.isNotEmpty() && scaleTable == hcmusDraftScaleTable()) {
            GradingScalePreset.HCMUS_PASS_5_0
        } else {
            GradingScalePreset.MOET_TT08_2021
        }

    fun presetDisplayLabel(): String =
        if (verifiedWithUniversity) activePreset().label
        else "${activePreset().label} [DỰ THẢO — chưa xác nhận với trường]"

    companion object {
        fun defaultMoetScaleTable(): List<GradeScaleBand> = listOf(
            GradeScaleBand(minScore10 = 8.5, score4 = 4.0, letter = "A", isPassing = true),
            GradeScaleBand(minScore10 = 8.0, score4 = 3.5, letter = "B+", isPassing = true),
            GradeScaleBand(minScore10 = 7.0, score4 = 3.0, letter = "B", isPassing = true),
            GradeScaleBand(minScore10 = 6.5, score4 = 2.5, letter = "C+", isPassing = true),
            GradeScaleBand(minScore10 = 5.5, score4 = 2.0, letter = "C", isPassing = true),
            GradeScaleBand(minScore10 = 5.0, score4 = 1.5, letter = "D+", isPassing = true),
            GradeScaleBand(minScore10 = 4.0, score4 = 1.0, letter = "D", isPassing = true),
            GradeScaleBand(minScore10 = 0.0, score4 = 0.0, letter = "F", isPassing = false)
        )

        fun hcmusDraftScaleTable(): List<GradeScaleBand> = listOf(
            GradeScaleBand(minScore10 = 9.0, score4 = 4.0, letter = "A+", isPassing = true),
            GradeScaleBand(minScore10 = 8.5, score4 = 4.0, letter = "A", isPassing = true),
            GradeScaleBand(minScore10 = 8.0, score4 = 3.5, letter = "B+", isPassing = true),
            GradeScaleBand(minScore10 = 7.0, score4 = 3.0, letter = "B", isPassing = true),
            GradeScaleBand(minScore10 = 6.5, score4 = 2.5, letter = "C+", isPassing = true),
            GradeScaleBand(minScore10 = 5.5, score4 = 2.0, letter = "C", isPassing = true),
            GradeScaleBand(minScore10 = 5.0, score4 = 1.5, letter = "D+", isPassing = true),
            GradeScaleBand(minScore10 = 0.0, score4 = 0.0, letter = "F", isPassing = false)
        )

        fun forPreset(preset: GradingScalePreset): List<GradeScaleBand> = when (preset) {
            GradingScalePreset.MOET_TT08_2021 -> defaultMoetScaleTable()
            GradingScalePreset.HCMUS_PASS_5_0 -> hcmusDraftScaleTable()
        }
    }
}
