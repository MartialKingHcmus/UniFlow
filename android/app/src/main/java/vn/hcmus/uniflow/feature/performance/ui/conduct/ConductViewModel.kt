package vn.hcmus.uniflow.feature.performance.ui.conduct

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import java.io.File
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
import kotlinx.coroutines.withContext
import vn.hcmus.uniflow.feature.performance.di.PerformanceContainer
import vn.hcmus.uniflow.feature.performance.domain.model.ConductEntry
import vn.hcmus.uniflow.feature.performance.domain.model.ConductEvidenceRef
import vn.hcmus.uniflow.feature.performance.domain.model.ConductRecord
import vn.hcmus.uniflow.feature.performance.domain.model.RubricTemplateFactory
import vn.hcmus.uniflow.feature.performance.domain.repository.PerformanceRepository
import vn.hcmus.uniflow.feature.performance.domain.usecase.ComputeConductScoreUseCase
import vn.hcmus.uniflow.feature.performance.domain.usecase.EvidenceStorageGateway
import vn.hcmus.uniflow.feature.performance.domain.usecase.UnavailableEvidenceStorageGateway

@OptIn(ExperimentalCoroutinesApi::class)
class ConductViewModel(
    private val repository: PerformanceRepository = PerformanceContainer.currentRepository(),
    private val computeUseCase: ComputeConductScoreUseCase = ComputeConductScoreUseCase(),
    private val storageGateway: EvidenceStorageGateway = UnavailableEvidenceStorageGateway(),
    dispatcher: CoroutineDispatcher = Dispatchers.Main.immediate
) {
    private val scope = CoroutineScope(SupervisorJob() + dispatcher)
    private val selectedTermId = MutableStateFlow("HK1_2026_2027")
    private val selectedRubricId = MutableStateFlow(RubricTemplateFactory.defaultHcmusRubric().id)
    private val pendingEvidence = MutableStateFlow<ConductEvidenceRef?>(null)
    private val feedbackMessage = MutableStateFlow<String?>(null)
    private val validationError = MutableStateFlow<String?>(null)
    private val retryTrigger = MutableStateFlow(0)
    private val availableRubrics = RubricTemplateFactory.availableRubrics()

    private val entriesForTermFlow = selectedTermId.flatMapLatest { termId ->
        repository.observeConductEntries(termId)
    }

    val uiState: StateFlow<ConductUiState> = retryTrigger
        .flatMapLatest {
            combine(
                combine(repository.observeConductRecords(), selectedTermId, entriesForTermFlow) { records, termId, entries ->
                    Triple(records, termId, entries)
                },
                selectedRubricId,
                combine(pendingEvidence, feedbackMessage, validationError) { ev, msg, err ->
                    Triple(ev, msg, err)
                }
            ) { core, rubricId, ui ->
                val (records, termId, entries) = core
                val (ev, message, error) = ui
                val activeRubric = RubricTemplateFactory.findById(rubricId)
                val terms = (listOf("HK1_2026_2027", "HK2_2026_2027", "HK1_2027_2028") +
                    records.map { it.semesterCode } + termId).distinct()
                val computation = computeUseCase.compute(
                    termId = termId,
                    entries = entries,
                    rubric = activeRubric
                )
                ConductUiState.Success(
                    ConductContent(
                        records = records,
                        selectedTermId = termId,
                        availableTerms = terms,
                        rubric = activeRubric,
                        availableRubrics = availableRubrics,
                        entries = entries,
                        computation = computation,
                        pendingEvidence = ev,
                        feedbackMessage = message,
                        validationError = error
                    )
                ) as ConductUiState
            }.catch { emit(ConductUiState.Error(it.message ?: "Không thể tải điểm rèn luyện.")) }
        }
        .stateIn(scope, SharingStarted.Eagerly, ConductUiState.Loading)

    fun selectTerm(termId: String) {
        selectedTermId.value = termId
        validationError.value = null
    }

    fun selectRubric(rubricId: String) {
        val chosen = RubricTemplateFactory.findById(rubricId)
        selectedRubricId.value = chosen.id
        feedbackMessage.value = "Đang áp dụng ${chosen.title}."
        validationError.value = null
    }

    fun attachEvidenceFromUri(
        context: Context,
        uri: Uri,
        stampMemoTimestamp: Boolean
    ) {
        val entryId = "ev_${System.currentTimeMillis()}"
        scope.launch {
            AndroidEvidenceImageHelper.processUriToWebp(context, uri, entryId, stampMemoTimestamp)
                .onSuccess { ref ->
                    pendingEvidence.value = ref
                    feedbackMessage.value = "Đã nén ảnh WebP (${(ref.compressedBytes / 1024).coerceAtLeast(1)} KB). ${ref.disclaimer}"
                }
                .onFailure {
                    validationError.value = it.message ?: "Không thể xử lý ảnh minh chứng."
                }
        }
    }

    fun attachEvidenceFromBitmap(
        context: Context,
        bitmap: Bitmap,
        stampMemoTimestamp: Boolean
    ) {
        val entryId = "ev_${System.currentTimeMillis()}"
        scope.launch {
            runCatching {
                AndroidEvidenceImageHelper.processBitmapToWebp(context, bitmap, entryId, stampMemoTimestamp)
            }.onSuccess { ref ->
                pendingEvidence.value = ref
                feedbackMessage.value = "Đã nén ảnh chụp WebP (${(ref.compressedBytes / 1024).coerceAtLeast(1)} KB). ${ref.disclaimer}"
            }.onFailure {
                validationError.value = it.message ?: "Không thể nén ảnh chụp."
            }
        }
    }

    fun clearPendingEvidence() {
        pendingEvidence.value = null
    }

    fun addRubricEntry(
        criterionId: String,
        title: String,
        activityRefId: String,
        pointsText: String,
        isOfficial: Boolean
    ) {
        val cleanTitle = title.trim()
        if (cleanTitle.isEmpty()) {
            validationError.value = "Vui lòng nhập tên hoạt động hoặc minh chứng."
            return
        }
        val pts = pointsText.trim().replace(',', '.').toDoubleOrNull()
        if (pts == null || !pts.isFinite() || pts < 0.0) {
            validationError.value = "Điểm cộng phải là số không âm hợp lệ."
            return
        }
        val termId = selectedTermId.value
        val ev = pendingEvidence.value
        val entry = ConductEntry(
            id = "ce_${System.currentTimeMillis()}",
            termId = termId,
            criterionId = criterionId,
            title = cleanTitle,
            activityRefId = activityRefId.trim().takeIf { it.isNotEmpty() },
            points = pts,
            isOfficial = isOfficial,
            evidence = ev,
            createdAtEpochMs = System.currentTimeMillis()
        )
        validationError.value = null
        scope.launch {
            runCatching { repository.saveConductEntry(entry) }
                .onFailure { err ->
                    validationError.value = err.message ?: "Không thể lưu hoạt động điểm rèn luyện."
                    return@launch
                }
            val localPath = ev?.localPath
            if (localPath != null) {
                val realBytes = withContext(Dispatchers.IO) {
                    runCatching { File(localPath).takeIf { it.isFile }?.readBytes() }.getOrNull()
                }
                if (realBytes == null || realBytes.isEmpty()) {
                    feedbackMessage.value = "Đã lưu mục '$cleanTitle' nhưng không đọc được file ảnh WebP cục bộ."
                } else {
                    val uploadFile = File(localPath)
                    val (uploadBytes, uploadMime) = if (storageGateway is UnavailableEvidenceStorageGateway) {
                        realBytes to "image/webp"
                    } else {
                        AndroidEvidenceImageHelper.prepareBytesForFilesApi(uploadFile)
                    }
                    val uploadName = AndroidEvidenceImageHelper.edgeUploadFileName(ev.fileName, uploadMime)
                    storageGateway.uploadEvidence(
                        termId = termId,
                        entryId = entry.id,
                        fileName = uploadName,
                        webpBytes = uploadBytes,
                        contentType = uploadMime
                    ).onFailure {
                        feedbackMessage.value = "Đã lưu mục '$cleanTitle' với ảnh WebP cục bộ (${(realBytes.size / 1024).coerceAtLeast(1)} KB; Cloud PoC 1 chờ kích hoạt)."
                    }.onSuccess { remotePath ->
                        val updatedEntry = entry.copy(evidence = ev.copy(storagePath = remotePath))
                        runCatching { repository.saveConductEntry(updatedEntry) }
                            .onSuccess {
                                feedbackMessage.value = "Đã lưu mục '$cleanTitle' và đồng bộ minh chứng."
                            }
                            .onFailure { syncErr ->
                                validationError.value = "Đã tải minh chứng lên Storage nhưng chưa cập nhật đường dẫn: ${syncErr.message ?: "lỗi Firestore"}"
                            }
                    }
                }
            } else {
                feedbackMessage.value = "Đã thêm hoạt động '$cleanTitle' vào $termId."
            }
            pendingEvidence.value = null
        }
    }

    fun deleteEntry(entryId: String) {
        val termId = selectedTermId.value
        scope.launch {
            runCatching { repository.deleteConductEntry(termId, entryId) }
                .onSuccess { feedbackMessage.value = "Đã xóa mục điểm khỏi $termId." }
                .onFailure { err -> validationError.value = err.message ?: "Không thể xóa mục điểm." }
        }
    }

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
                feedbackMessage.value = "Đã lưu tổng kết nhanh rèn luyện $code."
            }.onFailure { err ->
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
