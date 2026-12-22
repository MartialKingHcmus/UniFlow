package vn.hcmus.uniflow.feature.performance.domain.model

/**
 * What-if GPA scenario (`users/{uid}/gpaScenarios/{scenarioId}`),
 * strictly isolated from official [CourseAttempt] records.
 */
data class GpaScenario(
    val id: String,
    val name: String,
    val courseScoreOverrides4: Map<String, Double> = emptyMap(),
    val simulatedGpa: Double? = null,
    val createdAtEpochMs: Long = 0L
)
