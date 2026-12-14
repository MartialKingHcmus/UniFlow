package vn.hcmus.uniflow.feature.performance.ui.simulator

import vn.hcmus.uniflow.core.ui.UiText
import vn.hcmus.uniflow.feature.performance.domain.model.GraduationGoal
import vn.hcmus.uniflow.feature.performance.domain.model.SimulationResult

data class SemesterGpaPoint(
    val semester: String,
    val gpa: Double
)

data class SimulatorContent(
    val goal: GraduationGoal,
    val simulation: SimulationResult,
    val semesterHistory: List<SemesterGpaPoint>
)

sealed interface SimulatorUiState {
    data object Loading : SimulatorUiState
    data class Empty(val message: UiText) : SimulatorUiState
    data class Error(val message: UiText) : SimulatorUiState
    data class Success(val data: SimulatorContent) : SimulatorUiState
}

