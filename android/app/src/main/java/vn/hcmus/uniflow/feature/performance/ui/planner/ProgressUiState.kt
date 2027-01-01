package vn.hcmus.uniflow.feature.performance.ui.planner

import vn.hcmus.uniflow.feature.performance.domain.model.DegreeAuditReport
import vn.hcmus.uniflow.feature.performance.domain.model.GradingPolicy
import vn.hcmus.uniflow.feature.performance.domain.model.GraduationProgressSummary

sealed interface ProgressUiState {
    data object Loading : ProgressUiState
    data class Empty(val message: String) : ProgressUiState
    data class Error(val message: String) : ProgressUiState
    data class Success(
        val summary: GraduationProgressSummary,
        val degreeAudit: DegreeAuditReport? = null,
        val manualOverrides: Map<String, String> = emptyMap(),
        val passedCourseCodes: Set<String> = emptySet(),
        val gradingPolicy: GradingPolicy = GradingPolicy(),
        val feedbackMessage: String? = null
    ) : ProgressUiState
}
