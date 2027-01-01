package vn.hcmus.uniflow.feature.performance.ui.conduct

import vn.hcmus.uniflow.feature.performance.domain.model.ConductRecord

data class ConductContent(
    val records: List<ConductRecord>,
    val feedbackMessage: String? = null,
    val validationError: String? = null,
    val canSave: Boolean = true
)

sealed interface ConductUiState {
    data object Loading : ConductUiState
    data class Empty(
        val message: String,
        val feedbackMessage: String? = null,
        val validationError: String? = null,
        val canSave: Boolean = true
    ) : ConductUiState
    data class Error(val message: String) : ConductUiState
    data class Success(val data: ConductContent) : ConductUiState
}
