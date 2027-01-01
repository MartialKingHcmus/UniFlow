package vn.hcmus.uniflow.feature.career.ui.roadmap

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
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
import vn.hcmus.uniflow.core.model.LinkedEvent
import vn.hcmus.uniflow.core.model.LinkedEventRepository
import vn.hcmus.uniflow.feature.career.data.repository.DevCareerFixtures
import vn.hcmus.uniflow.feature.career.domain.model.AcademicStage
import vn.hcmus.uniflow.feature.career.domain.model.CareerRoadmap
import vn.hcmus.uniflow.feature.career.domain.model.RoadmapItem
import vn.hcmus.uniflow.feature.career.domain.model.RoadmapTemplate
import vn.hcmus.uniflow.feature.career.domain.repository.CareerRepository
import vn.hcmus.uniflow.feature.career.domain.usecase.CareerValidators

sealed interface CareerRoadmapUiState {
    data object Loading : CareerRoadmapUiState
    data class Empty(
        val templates: List<RoadmapTemplate>,
        val syncedEvents: List<LinkedEvent>,
        val feedbackMessage: String? = null
    ) : CareerRoadmapUiState

    data class Success(
        val roadmap: CareerRoadmap,
        val templates: List<RoadmapTemplate>,
        val syncedEvents: List<LinkedEvent>,
        val feedbackMessage: String? = null
    ) : CareerRoadmapUiState

    data class Error(val message: String) : CareerRoadmapUiState
}

class CareerRoadmapViewModel(
    private val repository: CareerRepository,
    private val linkedEventRepository: LinkedEventRepository,
    private val ownerUid: String = DevCareerFixtures.DEV_USER_UID,
    private val templates: List<RoadmapTemplate> = DevCareerFixtures.seedRoadmapTemplates(),
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.Main
) : ViewModel() {

    private val _uiState = MutableStateFlow<CareerRoadmapUiState>(CareerRoadmapUiState.Loading)
    val uiState: StateFlow<CareerRoadmapUiState> = _uiState.asStateFlow()

    private val feedbackFlow = MutableStateFlow<String?>(null)
    private var latestRoadmap: CareerRoadmap? = null
    private var observeJob: Job? = null

    init {
        load()
    }

    fun load() {
        observeJob?.cancel()
        _uiState.value = CareerRoadmapUiState.Loading
        observeJob = viewModelScope.launch(ioDispatcher) {
            combine(
                repository.observeRoadmap(ownerUid),
                linkedEventRepository.observeEvents(ownerUid),
                feedbackFlow
            ) { roadmap, events, feedback ->
                latestRoadmap = roadmap
                if (roadmap == null) {
                    CareerRoadmapUiState.Empty(
                        templates = templates,
                        syncedEvents = events,
                        feedbackMessage = feedback
                    )
                } else {
                    CareerRoadmapUiState.Success(
                        roadmap = roadmap,
                        templates = templates,
                        syncedEvents = events,
                        feedbackMessage = feedback
                    )
                }
            }.catch { error ->
                _uiState.value = CareerRoadmapUiState.Error(
                    error.message ?: "Không thể tải lộ trình nghề nghiệp"
                )
            }.collect { next ->
                _uiState.value = next
            }
        }
    }

    fun applyTemplate(template: RoadmapTemplate, nowEpochMs: Long = System.currentTimeMillis()) {
        viewModelScope.launch(ioDispatcher) {
            val idMap = template.items.associate { it.id to "rm_item_${UUID.randomUUID()}" }
            val clonedItems = template.items.sortedBy { it.orderIndex }.mapIndexed { index, item ->
                item.copy(
                    id = idMap[item.id] ?: "rm_item_${UUID.randomUUID()}",
                    orderIndex = index,
                    prerequisiteItemId = item.prerequisiteItemId?.let { idMap[it] },
                    completed = false
                )
            }
            val roadmap = CareerRoadmap(
                id = "roadmap_${UUID.randomUUID()}",
                ownerUid = ownerUid,
                templateId = template.id,
                title = template.title,
                targetRoleTitle = template.targetRoleTitle,
                items = clonedItems,
                updatedAtEpochMs = nowEpochMs
            )
            repository.upsertRoadmap(roadmap)
            feedbackFlow.value = "Đã tạo lộ trình từ mẫu ${template.title}"
        }
    }

    fun addItem(
        title: String,
        stage: AcademicStage,
        prerequisiteItemId: String?,
        deadlineDate: String?,
        syncToCalendar: Boolean,
        nowEpochMs: Long = System.currentTimeMillis()
    ) {
        val cleanTitle = title.trim()
        if (cleanTitle.isEmpty()) {
            feedbackFlow.value = "Tên bước lộ trình không được để trống"
            return
        }
        val cleanDeadline = deadlineDate?.trim()?.takeIf { it.isNotEmpty() }
        if (cleanDeadline != null && !CareerValidators.isValidIsoDate(cleanDeadline)) {
            feedbackFlow.value = "Hạn mục tiêu phải đúng định dạng YYYY-MM-DD"
            return
        }
        viewModelScope.launch(ioDispatcher) {
            val current = latestRoadmap ?: CareerRoadmap(
                id = "roadmap_${UUID.randomUUID()}",
                ownerUid = ownerUid,
                templateId = null,
                title = "Lộ trình kỹ năng cá nhân",
                targetRoleTitle = "Tùy chỉnh",
                items = emptyList(),
                updatedAtEpochMs = nowEpochMs
            )
            val newItem = RoadmapItem(
                id = "rm_item_${UUID.randomUUID()}",
                title = cleanTitle,
                stage = stage,
                orderIndex = current.items.size,
                prerequisiteItemId = prerequisiteItemId,
                deadlineDate = cleanDeadline,
                completed = false,
                syncToCalendar = syncToCalendar && cleanDeadline != null
            )
            repository.upsertRoadmap(
                current.copy(
                    items = normalizeOrder(current.items + newItem),
                    updatedAtEpochMs = nowEpochMs
                )
            )
            feedbackFlow.value = "Đã thêm bước '$cleanTitle'"
        }
    }

    fun addMissingSkillsFromGap(
        roleTitle: String,
        missingSkills: List<String>,
        nowEpochMs: Long = System.currentTimeMillis()
    ) {
        val cleaned = missingSkills.map { it.trim() }.filter { it.isNotEmpty() }
        if (cleaned.isEmpty()) {
            feedbackFlow.value = "Không có kỹ năng thiếu cần bổ sung"
            return
        }
        viewModelScope.launch(ioDispatcher) {
            val current = latestRoadmap ?: CareerRoadmap(
                id = "roadmap_${UUID.randomUUID()}",
                ownerUid = ownerUid,
                templateId = null,
                title = "Lộ trình cho $roleTitle",
                targetRoleTitle = roleTitle,
                items = emptyList(),
                updatedAtEpochMs = nowEpochMs
            )
            val existingKeys = current.items.map { CareerValidators.normalizeSkillKey(it.title) }.toSet()
            var nextOrder = current.items.size
            val newItems = cleaned
                .filter { CareerValidators.normalizeSkillKey("Bổ sung kỹ năng: $it") !in existingKeys &&
                    CareerValidators.normalizeSkillKey(it) !in existingKeys }
                .map { skill ->
                    RoadmapItem(
                        id = "rm_item_${UUID.randomUUID()}",
                        title = "Bổ sung kỹ năng: $skill",
                        stage = AcademicStage.YEAR_3,
                        orderIndex = nextOrder++
                    )
                }
            if (newItems.isEmpty()) {
                feedbackFlow.value = "Các kỹ năng thiếu đã có sẵn trong lộ trình"
                return@launch
            }
            repository.upsertRoadmap(
                current.copy(
                    items = normalizeOrder(current.items + newItems),
                    updatedAtEpochMs = nowEpochMs
                )
            )
            feedbackFlow.value = "Đã đưa ${newItems.size} kỹ năng thiếu vào Lộ trình (5.2)"
        }
    }

    fun toggleItemCompleted(itemId: String, nowEpochMs: Long = System.currentTimeMillis()) {
        val current = latestRoadmap ?: return
        val target = current.items.firstOrNull { it.id == itemId } ?: return
        if (!target.completed && target.prerequisiteItemId != null) {
            val prereq = current.items.firstOrNull { it.id == target.prerequisiteItemId }
            if (prereq != null && !prereq.completed) {
                feedbackFlow.value = "Cần hoàn thành bước tiên quyết '${prereq.title}' trước"
                return
            }
        }
        viewModelScope.launch(ioDispatcher) {
            val updatedItems = current.items.map { item ->
                if (item.id == itemId) item.copy(completed = !item.completed) else item
            }
            repository.upsertRoadmap(current.copy(items = updatedItems, updatedAtEpochMs = nowEpochMs))
        }
    }

    fun moveItem(itemId: String, delta: Int, nowEpochMs: Long = System.currentTimeMillis()) {
        val current = latestRoadmap ?: return
        val sorted = current.items.sortedBy { it.orderIndex }.toMutableList()
        val idx = sorted.indexOfFirst { it.id == itemId }
        val targetIdx = idx + delta
        if (idx < 0 || targetIdx !in sorted.indices) return
        val moved = sorted.removeAt(idx)
        sorted.add(targetIdx, moved)
        viewModelScope.launch(ioDispatcher) {
            repository.upsertRoadmap(
                current.copy(items = normalizeOrder(sorted), updatedAtEpochMs = nowEpochMs)
            )
        }
    }

    fun toggleItemCalendarSync(itemId: String, nowEpochMs: Long = System.currentTimeMillis()) {
        val current = latestRoadmap ?: return
        val target = current.items.firstOrNull { it.id == itemId } ?: return
        if (!target.syncToCalendar && target.deadlineDate == null) {
            feedbackFlow.value = "Cần đặt hạn YYYY-MM-DD trước khi đồng bộ sang Lịch TV1"
            return
        }
        viewModelScope.launch(ioDispatcher) {
            val updatedItems = current.items.map { item ->
                if (item.id == itemId) item.copy(syncToCalendar = !item.syncToCalendar) else item
            }
            repository.upsertRoadmap(current.copy(items = updatedItems, updatedAtEpochMs = nowEpochMs))
        }
    }

    fun deleteItem(itemId: String, nowEpochMs: Long = System.currentTimeMillis()) {
        val current = latestRoadmap ?: return
        viewModelScope.launch(ioDispatcher) {
            val remaining = current.items
                .filterNot { it.id == itemId }
                .map { item ->
                    if (item.prerequisiteItemId == itemId) item.copy(prerequisiteItemId = null) else item
                }
            repository.upsertRoadmap(
                current.copy(items = normalizeOrder(remaining), updatedAtEpochMs = nowEpochMs)
            )
        }
    }

    fun deleteRoadmap() {
        viewModelScope.launch(ioDispatcher) {
            repository.deleteRoadmap(ownerUid)
            feedbackFlow.value = "Đã xóa lộ trình hiện tại"
        }
    }

    private fun normalizeOrder(items: List<RoadmapItem>): List<RoadmapItem> {
        return items.mapIndexed { index, item -> item.copy(orderIndex = index) }
    }
}
