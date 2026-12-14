package vn.hcmus.uniflow.feature.performance.ui.conduct

import vn.hcmus.uniflow.R
import vn.hcmus.uniflow.core.ui.UiText
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import vn.hcmus.uniflow.feature.performance.data.repository.FakePerformanceRepository
import vn.hcmus.uniflow.feature.performance.domain.model.ConductRecord
import vn.hcmus.uniflow.feature.performance.domain.repository.PerformanceRepository

@OptIn(ExperimentalCoroutinesApi::class)
class ConductViewModel(
    private val repository: PerformanceRepository = FakePerformanceRepository.instance
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val feedbackMessage = MutableStateFlow<UiText?>(null)
    private val validationError = MutableStateFlow<UiText?>(null)
    private val retryTrigger = MutableStateFlow(0)

    val uiState: StateFlow<ConductUiState> = retryTrigger
        .flatMapLatest {
            combine(
                repository.observeConductRecords(),
                feedbackMessage,
                validationError
            ) { records, message, error ->
                if (records.isEmpty()) {
                    ConductUiState.Empty(UiText(R.string.perf_conduct_empty))
                } else {
                    ConductUiState.Success(
                        ConductContent(
                            records = records,
                            feedbackMessage = message,
                            validationError = error
                        )
                    )
                }
            }.catch { emit(ConductUiState.Error(UiText(R.string.perf_conduct_failed))) }
        }
        .stateIn(scope, SharingStarted.Eagerly, ConductUiState.Loading)

    fun saveSelfAssessment(
        semesterCode: String,
        studyText: String,
        communityText: String,
        movementText: String
    ) {
        val code = semesterCode.trim()
        if (code.isEmpty()) {
            validationError.value = UiText(R.string.perf_semester_required)
            return
        }
        val study = studyText.trim().toIntOrNull()
        val community = communityText.trim().toIntOrNull()
        val movement = movementText.trim().toIntOrNull()

        if (study == null || study !in 0..35) {
            validationError.value = UiText(R.string.perf_study_invalid)
            return
        }
        if (community == null || community !in 0..30) {
            validationError.value = UiText(R.string.perf_community_invalid)
            return
        }
        if (movement == null || movement !in 0..35) {
            validationError.value = UiText(R.string.perf_movement_invalid)
            return
        }

        validationError.value = null
        scope.launch {
            repository.saveConductRecord(
                ConductRecord(
                    id = "cr_${code.lowercase()}",
                    semesterCode = code,
                    studyScore = study,
                    communityScore = community,
                    movementScore = movement
                )
            )
            feedbackMessage.value = UiText(R.string.perf_conduct_saved, listOf(code))
        }
    }

    fun clearFeedback() {
        feedbackMessage.value = null
    }

    fun clearValidationError() {
        validationError.value = null
    }

    fun retry() {
        retryTrigger.value += 1
    }

    fun dispose() {
        scope.cancel()
    }
}
