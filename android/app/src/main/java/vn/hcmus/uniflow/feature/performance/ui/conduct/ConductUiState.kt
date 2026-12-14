package vn.hcmus.uniflow.feature.performance.ui.conduct

import vn.hcmus.uniflow.core.ui.UiText
import vn.hcmus.uniflow.feature.performance.domain.model.ConductRecord

data class ConductContent(
    val records: List<ConductRecord>,
    val feedbackMessage: UiText? = null,
    val validationError: UiText? = null
)

sealed interface ConductUiState {
    data object Loading : ConductUiState
    data class Empty(val message: UiText) : ConductUiState
    data class Error(val message: UiText) : ConductUiState
    data class Success(val data: ConductContent) : ConductUiState
}
