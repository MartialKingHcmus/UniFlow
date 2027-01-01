package vn.hcmus.uniflow.feature.performance.ui.assessment

import vn.hcmus.uniflow.feature.performance.domain.model.Course
import vn.hcmus.uniflow.feature.performance.domain.model.CourseAttempt

data class CourseResultRow(
    val course: Course,
    val attempt: CourseAttempt
)

data class AssessmentContent(
    val rows: List<CourseResultRow>,
    val expandedAttemptId: String?,
    val feedbackMessage: String? = null,
    val validationError: String? = null
)

sealed interface AssessmentUiState {
    data object Loading : AssessmentUiState
    data class Empty(
        val message: String,
        val canInitializeAttempts: Boolean = false,
        val validationError: String? = null
    ) : AssessmentUiState
    data class Error(val message: String) : AssessmentUiState
    data class Success(val data: AssessmentContent) : AssessmentUiState
}
