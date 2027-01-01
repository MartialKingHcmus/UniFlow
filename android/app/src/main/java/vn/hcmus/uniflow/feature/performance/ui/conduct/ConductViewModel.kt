package vn.hcmus.uniflow.feature.performance.ui.conduct

import kotlinx.coroutines.CoroutineDispatcher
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
    private val repository: PerformanceRepository = FakePerformanceRepository.instance,
    dispatcher: CoroutineDispatcher = Dispatchers.Main.immediate
) {
    private val scope = CoroutineScope(SupervisorJob() + dispatcher)
    private val feedbackMessage = MutableStateFlow<String?>(null)
    private val validationError = MutableStateFlow<String?>(null)
    private val retryTrigger = MutableStateFlow(0)

    val uiState: StateFlow<ConductUiState> = retryTrigger
        .flatMapLatest {
            combine(
                repository.observeConductRecords(),
                feedbackMessage,
                validationError
            ) { records, message, error ->
                val canSave = repository.supportsConductPersistence
                if (records.isEmpty()) {
                    val emptyMsg = if (canSave) {
                        "Chưa có dữ liệu điểm rèn luyện."
                    } else {
                        "Lưu điểm rèn luyện lên Firestore chưa hỗ trợ trong bản producer này (sẽ tích hợp ở PR 2 — 17–20)."
                    }
                    ConductUiState.Empty(
                        message = emptyMsg,
                        feedbackMessage = message,
                        validationError = error,
                        canSave = canSave
                    )
                } else {
                    ConductUiState.Success(
                        ConductContent(
                            records = records,
                            feedbackMessage = message,
                            validationError = error,
                            canSave = canSave
                        )
                    )
                }
            }.catch { emit(ConductUiState.Error(it.message ?: "Không thể tải điểm rèn luyện.")) }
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
            validationError.value = "Vui lòng nhập mã học kỳ (VD: HK1_2027_2028)."
            return
        }
        val study = studyText.trim().toIntOrNull()
        val community = communityText.trim().toIntOrNull()
        val movement = movementText.trim().toIntOrNull()

        if (study == null || study !in 0..35) {
            validationError.value = "Điểm học tập phải là số nguyên từ 0 đến 35."
            return
        }
        if (community == null || community !in 0..30) {
            validationError.value = "Điểm cộng đồng phải là số nguyên từ 0 đến 30."
            return
        }
        if (movement == null || movement !in 0..35) {
            validationError.value = "Điểm phong trào phải là số nguyên từ 0 đến 35."
            return
        }

        validationError.value = null
        scope.launch {
            runCatching {
                repository.saveConductRecord(
                    ConductRecord(
                        id = "cr_${code.lowercase()}",
                        semesterCode = code,
                        studyScore = study,
                        communityScore = community,
                        movementScore = movement
                    )
                )
            }.onSuccess {
                feedbackMessage.value = "Đã lưu điểm rèn luyện $code."
            }.onFailure { err ->
                feedbackMessage.value = null
                validationError.value = err.message ?: "Không thể lưu điểm rèn luyện."
            }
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
