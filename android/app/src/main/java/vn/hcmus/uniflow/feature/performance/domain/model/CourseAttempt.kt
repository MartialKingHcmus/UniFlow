package vn.hcmus.uniflow.feature.performance.domain.model

import vn.hcmus.uniflow.feature.performance.domain.usecase.AssessmentScore

enum class CourseStatus(val displayName: String) {
    PLANNED("Chưa học"),
    STUDYING("Đang học"),
    PASSED("Đã qua"),
    FAILED("Rớt môn")
}

/**
 * Internal TV4 domain model mapped to Firestore `users/{uid}/courseAttempts/{attemptId}`.
 * Not a `core/model` cross-feature Kotlin contract; TV5 consumes derived summary data
 * via `AcademicSummaryRepository` in `core/model/SharedRepositories.kt`.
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
    val assessments: List<AssessmentScore> = emptyList(),
    val semesterId: String = "",
    val credits: Int = 0,
    val countsAsEarned: Boolean = isPassed,
    val gpaEligible: Boolean = countsTowardGpa || (score10 == null && score4 == null),
    val earnedCreditEligible: Boolean = countsAsEarned || (!isPassed && status != CourseStatus.PASSED)
)
