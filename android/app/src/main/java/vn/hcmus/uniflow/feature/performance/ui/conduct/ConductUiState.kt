package vn.hcmus.uniflow.feature.performance.ui.conduct

import vn.hcmus.uniflow.feature.performance.domain.model.ConductComputationResult
import vn.hcmus.uniflow.feature.performance.domain.model.ConductEntry
import vn.hcmus.uniflow.feature.performance.domain.model.ConductEvidenceRef
import vn.hcmus.uniflow.feature.performance.domain.model.ConductRecord
import vn.hcmus.uniflow.feature.performance.domain.model.ConductRubric
import vn.hcmus.uniflow.feature.performance.domain.model.RubricTemplateFactory

data class ConductContent(
    val records: List<ConductRecord>,
    val selectedTermId: String = "HK1_2026_2027",
    val availableTerms: List<String> = listOf("HK1_2026_2027", "HK2_2026_2027", "HK1_2027_2028"),
    val rubric: ConductRubric = RubricTemplateFactory.defaultHcmusRubric(),
    val availableRubrics: List<ConductRubric> = RubricTemplateFactory.availableRubrics(),
    val entries: List<ConductEntry> = emptyList(),
    val computation: ConductComputationResult? = null,
    val pendingEvidence: ConductEvidenceRef? = null,
    val feedbackMessage: String? = null,
    val validationError: String? = null
)

sealed interface ConductUiState {
    data object Loading : ConductUiState
    data class Empty(val message: String) : ConductUiState
    data class Error(val message: String) : ConductUiState
    data class Success(val data: ConductContent) : ConductUiState
}
