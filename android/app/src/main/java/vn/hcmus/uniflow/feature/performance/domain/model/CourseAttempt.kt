package vn.hcmus.uniflow.feature.performance.domain.model

/**
 * Shared `courseAttempts` collection contract owned by TV4.
 * Consumed by TV5 EligibilityChecker for scholarship/opportunity checks.
 */
data class CourseAttempt(
    val id: String,
    val userId: String,
    val courseId: String,
    val score10: Double? = null,
    val score4: Double? = null,
    val letterGrade: String? = null,
    val isPassed: Boolean = false,
    val countsTowardGpa: Boolean = true
)

