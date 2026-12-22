package vn.hcmus.uniflow.feature.performance.ui.simulator

import vn.hcmus.uniflow.feature.performance.domain.model.Course
import vn.hcmus.uniflow.feature.performance.domain.model.GpaScenario
import vn.hcmus.uniflow.feature.performance.domain.model.GradingPolicy
import vn.hcmus.uniflow.feature.performance.domain.model.GraduationGoal
import vn.hcmus.uniflow.feature.performance.domain.model.SimulationResult

data class SemesterGpaPoint(
    val semester: String,
    val gpa: Double
)

data class SimulatorContent(
    val goal: GraduationGoal,
    val gradingPolicy: GradingPolicy,
    val simulation: SimulationResult,
    val semesterHistory: List<SemesterGpaPoint>,
    val scenarios: List<GpaScenario> = emptyList(),
    val courses: List<Course> = emptyList(),
    val feedbackMessage: String? = null
)

sealed interface SimulatorUiState {
    data object Loading : SimulatorUiState
    data class Empty(val message: String) : SimulatorUiState
    data class Error(val message: String) : SimulatorUiState
    data class Success(val data: SimulatorContent) : SimulatorUiState
}
