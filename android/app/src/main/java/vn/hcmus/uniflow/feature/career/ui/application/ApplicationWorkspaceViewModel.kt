package vn.hcmus.uniflow.feature.career.ui.application

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone
import java.util.UUID
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import vn.hcmus.uniflow.core.model.DocumentRef
import vn.hcmus.uniflow.core.model.FileRepository
import vn.hcmus.uniflow.feature.career.data.repository.DevCareerFixtures
import vn.hcmus.uniflow.feature.career.domain.model.ApplicationRecord
import vn.hcmus.uniflow.feature.career.domain.model.ApplicationStage
import vn.hcmus.uniflow.feature.career.domain.model.ApplicationStatus
import vn.hcmus.uniflow.feature.career.domain.model.ChecklistItem
import vn.hcmus.uniflow.feature.career.domain.model.Opportunity
import vn.hcmus.uniflow.feature.career.domain.repository.CareerRepository
import vn.hcmus.uniflow.feature.career.domain.usecase.CareerValidators
import vn.hcmus.uniflow.feature.career.domain.usecase.UpdateApplicationTrackingUseCase

sealed interface ApplicationWorkspaceUiState {
    data object Loading : ApplicationWorkspaceUiState
    data object Empty : ApplicationWorkspaceUiState
    data class Success(
        val allCount: Int,
        val items: List<ApplicationRecord>,
        val selectedStatusFilter: ApplicationStatus?,
        val resolvedDocuments: Map<String, DocumentRef>,
        val feedbackMessage: String? = null
    ) : ApplicationWorkspaceUiState

    data class Error(val message: String) : ApplicationWorkspaceUiState
}

class ApplicationWorkspaceViewModel(
    private val repository: CareerRepository,
    private val trackingUseCase: UpdateApplicationTrackingUseCase,
    private val fileRepository: FileRepository,
    private val ownerUid: String = DevCareerFixtures.DEV_USER_UID,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.Main
) : ViewModel() {

    private val _uiState = MutableStateFlow<ApplicationWorkspaceUiState>(ApplicationWorkspaceUiState.Loading)
    val uiState: StateFlow<ApplicationWorkspaceUiState> = _uiState.asStateFlow()

    private val statusFilterFlow = MutableStateFlow<ApplicationStatus?>(null)
    private val feedbackFlow = MutableStateFlow<String?>(null)

    private var latestApplications: List<ApplicationRecord> = emptyList()
    private var observeJob: Job? = null

    init {
        load()
    }

    fun load() {
        observeJob?.cancel()
        _uiState.value = ApplicationWorkspaceUiState.Loading
        observeJob = viewModelScope.launch(ioDispatcher) {
            combine(
                repository.observeApplications(ownerUid),
                statusFilterFlow,
                feedbackFlow
            ) { apps, filter, feedback ->
                latestApplications = apps
                if (apps.isEmpty()) {
                    ApplicationWorkspaceUiState.Empty
                } else {
                    val filtered = if (filter == null) apps else apps.filter { it.status == filter }
                    val docIds = apps.flatMap { it.linkedDocumentIds }.distinct()
                    val resolved = mutableMapOf<String, DocumentRef>()
                    docIds.forEach { id ->
                        fileRepository.get(id)?.let { resolved[id] = it }
                    }
                    ApplicationWorkspaceUiState.Success(
                        allCount = apps.size,
                        items = filtered,
                        selectedStatusFilter = filter,
                        resolvedDocuments = resolved,
                        feedbackMessage = feedback
                    )
                }
            }.catch { error ->
                _uiState.value = ApplicationWorkspaceUiState.Error(
                    error.message ?: "Không thể tải danh sách hồ sơ ứng tuyển"
                )
            }.collect { next ->
                _uiState.value = next
            }
        }
    }

    fun selectStatusFilter(status: ApplicationStatus?) {
        statusFilterFlow.value = if (statusFilterFlow.value == status) null else status
    }

    fun createFromOpportunity(
        opportunity: Opportunity,
        nowEpochMs: Long = System.currentTimeMillis()
    ) {
        val existing = latestApplications.firstOrNull { it.opportunityId == opportunity.id }
        if (existing != null) {
            feedbackFlow.value = "Hồ sơ cho '${opportunity.title}' đã tồn tại"
            return
        }
        viewModelScope.launch(ioDispatcher) {
            val record = ApplicationRecord(
                id = "app_${UUID.randomUUID()}",
                ownerUid = ownerUid,
                opportunityId = opportunity.id,
                opportunityTitle = opportunity.title,
                status = ApplicationStatus.SAVED,
                stage = ApplicationStage.NONE,
                checklist = listOf(
                    ChecklistItem(
                        id = "chk_${UUID.randomUUID()}",
                        label = "Chuẩn bị CV / Hồ sơ giới thiệu"
                    ),
                    ChecklistItem(
                        id = "chk_${UUID.randomUUID()}",
                        label = "Bảng điểm / Minh chứng kết quả học tập"
                    ),
                    ChecklistItem(
                        id = "chk_${UUID.randomUUID()}",
                        label = "Giấy tờ định danh (CCCD/Thẻ SV – chỉ giữ cục bộ)",
                        isSensitiveIdentityDoc = true
                    )
                ),
                deadlineDate = opportunity.deadlineDate,
                syncToCalendar = opportunity.deadlineDate != null,
                createdAtEpochMs = nowEpochMs
            )
            repository.upsertApplication(record)
            feedbackFlow.value = "Đã tạo không gian chuẩn bị hồ sơ"
        }
    }

    fun changeStatus(record: ApplicationRecord, newStatus: ApplicationStatus, nowEpochMs: Long = System.currentTimeMillis()) {
        viewModelScope.launch(ioDispatcher) {
            trackingUseCase.changeStatus(record, newStatus, nowEpochMs)
        }
    }

    fun changeStage(record: ApplicationRecord, newStage: ApplicationStage, nowEpochMs: Long = System.currentTimeMillis()) {
        viewModelScope.launch(ioDispatcher) {
            trackingUseCase.changeStage(record, newStage, nowEpochMs)
        }
    }

    fun toggleChecklistItem(record: ApplicationRecord, itemId: String) {
        viewModelScope.launch(ioDispatcher) {
            val updated = record.checklist.map { item ->
                if (item.id == itemId) item.copy(completed = !item.completed) else item
            }
            repository.upsertApplication(record.copy(checklist = updated))
        }
    }

    fun addChecklistItem(record: ApplicationRecord, label: String, isSensitiveIdentityDoc: Boolean = false) {
        val clean = label.trim()
        if (clean.isEmpty()) {
            feedbackFlow.value = "Nội dung checklist không được để trống"
            return
        }
        viewModelScope.launch(ioDispatcher) {
            val updated = record.checklist + ChecklistItem(
                id = "chk_${UUID.randomUUID()}",
                label = clean,
                isSensitiveIdentityDoc = isSensitiveIdentityDoc
            )
            repository.upsertApplication(record.copy(checklist = updated))
        }
    }

    fun removeChecklistItem(record: ApplicationRecord, itemId: String) {
        viewModelScope.launch(ioDispatcher) {
            val updated = record.checklist.filterNot { it.id == itemId }
            repository.upsertApplication(record.copy(checklist = updated))
        }
    }

    fun updateScheduleAndNotes(
        record: ApplicationRecord,
        deadlineDateRaw: String,
        interviewDateTimeRaw: String,
        interviewNotes: String
    ) {
        val cleanDeadline = deadlineDateRaw.trim().takeIf { it.isNotEmpty() }
        if (cleanDeadline != null && !CareerValidators.isValidIsoDate(cleanDeadline)) {
            feedbackFlow.value = "Hạn nộp phải đúng định dạng YYYY-MM-DD"
            return
        }
        val cleanInterviewRaw = interviewDateTimeRaw.trim()
        val interviewEpochMs = if (cleanInterviewRaw.isEmpty()) {
            null
        } else {
            parseDateTimeVn(cleanInterviewRaw) ?: run {
                feedbackFlow.value = "Lịch phỏng vấn phải đúng định dạng YYYY-MM-DD HH:mm"
                return
            }
        }
        viewModelScope.launch(ioDispatcher) {
            repository.upsertApplication(
                record.copy(
                    deadlineDate = cleanDeadline,
                    interviewAtEpochMs = interviewEpochMs,
                    interviewNotes = interviewNotes.trim()
                )
            )
            feedbackFlow.value = "Đã cập nhật lịch & ghi chú hồ sơ"
        }
    }

    fun attachDocumentId(record: ApplicationRecord, documentIdRaw: String) {
        val cleanDocId = documentIdRaw.trim()
        if (cleanDocId.isEmpty()) {
            feedbackFlow.value = "Nhập mã tài liệu TV2 để gắn vào hồ sơ"
            return
        }
        viewModelScope.launch(ioDispatcher) {
            val resolved = fileRepository.get(cleanDocId)
            val updatedDocs = (record.linkedDocumentIds + cleanDocId).distinct()
            repository.upsertApplication(record.copy(linkedDocumentIds = updatedDocs))
            feedbackFlow.value = if (resolved != null) {
                "Đã gắn tài liệu ${resolved.documentId} (${resolved.scope.name})"
            } else {
                "Đã lưu mã $cleanDocId (đang chờ FileRepository thật xác thực)"
            }
        }
    }

    fun toggleSyncToCalendar(record: ApplicationRecord) {
        viewModelScope.launch(ioDispatcher) {
            val next = !record.syncToCalendar
            repository.upsertApplication(record.copy(syncToCalendar = next))
            feedbackFlow.value = if (next) {
                "Đã bật đồng bộ hạn/phỏng vấn sang Lịch TV1"
            } else {
                "Đã tắt đồng bộ sang Lịch TV1"
            }
        }
    }

    fun deleteApplication(applicationId: String) {
        viewModelScope.launch(ioDispatcher) {
            repository.deleteApplication(ownerUid, applicationId)
        }
    }

    private fun parseDateTimeVn(value: String): Long? {
        return runCatching {
            val formatter = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.ROOT).apply {
                isLenient = false
                timeZone = TimeZone.getTimeZone("Asia/Ho_Chi_Minh")
            }
            formatter.parse(value)?.time
        }.getOrNull()
    }
}
