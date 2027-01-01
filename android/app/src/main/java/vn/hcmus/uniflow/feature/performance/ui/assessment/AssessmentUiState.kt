package vn.hcmus.uniflow.feature.performance.ui.assessment

import vn.hcmus.uniflow.feature.performance.domain.model.Course
import vn.hcmus.uniflow.feature.performance.domain.model.CourseAttempt
import vn.hcmus.uniflow.feature.performance.domain.usecase.TargetCourseScoreResult

data class CourseResultRow(
    val course: Course,
    val attempt: CourseAttempt,
    val targetResult: TargetCourseScoreResult
)

data class AssessmentContent(
    val rows: List<CourseResultRow>,
    val expandedAttemptId: String?,
    val targetScore10: Double = 8.0,
    val unstartedCourseCount: Int = 0,
    val feedbackMessage: String? = null,
    val validationError: String? = null
)

sealed interface AssessmentUiState {
    data object Loading : AssessmentUiState
    data class Empty(val message: String, val availableCourseCount: Int = 0) : AssessmentUiState
    data class Error(val message: String) : AssessmentUiState
    data class Success(val data: AssessmentContent) : AssessmentUiState
}
