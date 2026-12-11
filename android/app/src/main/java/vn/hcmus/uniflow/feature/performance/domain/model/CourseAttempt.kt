package vn.hcmus.uniflow.feature.performance.domain.model

import vn.hcmus.uniflow.feature.performance.domain.usecase.AssessmentScore

enum class CourseStatus(val displayName: String) {
    PLANNED("Chưa học"),
    STUDYING("Đang học"),
    PASSED("Đã qua"),
    FAILED("Rớt môn")
}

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
    val countsTowardGpa: Boolean = true,
    val attemptNumber: Int = 1,
    val status: CourseStatus = when {
        isPassed -> CourseStatus.PASSED
        score10 != null -> CourseStatus.FAILED
        else -> CourseStatus.PLANNED
    },
    val assessments: List<AssessmentScore> = emptyList()
)
