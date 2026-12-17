package vn.hcmus.uniflow.feature.career.ui.opportunity

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import vn.hcmus.uniflow.feature.career.data.repository.DevCareerFixtures
import vn.hcmus.uniflow.feature.career.domain.model.Opportunity
import vn.hcmus.uniflow.feature.career.domain.model.OpportunityCategory
import vn.hcmus.uniflow.feature.career.domain.repository.CareerRepository
import vn.hcmus.uniflow.feature.career.domain.usecase.ImportOpportunityInput
import vn.hcmus.uniflow.feature.career.domain.usecase.ImportOpportunityUseCase

sealed interface OpportunityHubUiState {
    data object Loading : OpportunityHubUiState
    data object Empty : OpportunityHubUiState
    data class Success(
        val allVisibleCount: Int,
        val items: List<Opportunity>,
        val savedIds: Set<String>,
        val searchQuery: String,
        val selectedCategory: OpportunityCategory?,
        val savedOnly: Boolean,
        val feedbackMessage: String? = null
    ) : OpportunityHubUiState

    data class Error(val message: String) : OpportunityHubUiState
}

class OpportunityHubViewModel(
    private val repository: CareerRepository,
    private val importOpportunityUseCase: ImportOpportunityUseCase,
    private val ownerUid: String = DevCareerFixtures.DEV_USER_UID,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.Main
) : ViewModel() {

    private val _uiState = MutableStateFlow<OpportunityHubUiState>(OpportunityHubUiState.Loading)
    val uiState: StateFlow<OpportunityHubUiState> = _uiState.asStateFlow()

    private val searchQueryFlow = MutableStateFlow("")
    private val categoryFilterFlow = MutableStateFlow<OpportunityCategory?>(null)
    private val savedOnlyFlow = MutableStateFlow(false)
    private val feedbackFlow = MutableStateFlow<String?>(null)

    private var latestVisibleOpportunities: List<Opportunity> = emptyList()
    private var observeJob: Job? = null

    init {
        load()
    }

    fun load() {
        observeJob?.cancel()
        _uiState.value = OpportunityHubUiState.Loading
        observeJob = viewModelScope.launch(ioDispatcher) {
            combine(
                repository.observeVisibleOpportunities(ownerUid),
                repository.observeSavedOpportunityIds(ownerUid),
                searchQueryFlow,
                categoryFilterFlow,
                savedOnlyFlow
            ) { visible, savedIds, query, category, savedOnly ->
                latestVisibleOpportunities = visible
                if (visible.isEmpty()) {
                    OpportunityHubUiState.Empty
                } else {
                    val trimmedQuery = query.trim()
                    val filtered = visible.filter { opp ->
                        val matchesCategory = category == null || opp.category == category
                        val matchesSaved = !savedOnly || opp.id in savedIds
                        val matchesQuery = trimmedQuery.isEmpty() ||
                            opp.title.contains(trimmedQuery, ignoreCase = true) ||
                            opp.organizer.contains(trimmedQuery, ignoreCase = true) ||
                            opp.summary.contains(trimmedQuery, ignoreCase = true)
                        matchesCategory && matchesSaved && matchesQuery
                    }
                    OpportunityHubUiState.Success(
                        allVisibleCount = visible.size,
                        items = filtered,
                        savedIds = savedIds,
                        searchQuery = query,
                        selectedCategory = category,
                        savedOnly = savedOnly,
                        feedbackMessage = feedbackFlow.value
                    )
                }
            }.catch { error ->
                _uiState.value = OpportunityHubUiState.Error(
                    error.message ?: "Không thể tải danh sách cơ hội"
                )
            }.collect { next ->
                _uiState.value = next
            }
        }
    }

    fun updateSearchQuery(query: String) {
        searchQueryFlow.value = query
    }

    fun selectCategory(category: OpportunityCategory?) {
        categoryFilterFlow.value = if (categoryFilterFlow.value == category) null else category
    }

    fun toggleSavedOnly() {
        savedOnlyFlow.value = !savedOnlyFlow.value
    }

    fun clearFilters() {
        searchQueryFlow.value = ""
        categoryFilterFlow.value = null
        savedOnlyFlow.value = false
    }

    fun toggleBookmark(opportunityId: String) {
        viewModelScope.launch(ioDispatcher) {
            repository.toggleBookmark(ownerUid, opportunityId)
        }
    }

    fun importManualOpportunity(
        title: String,
        organizer: String,
        category: OpportunityCategory,
        sourceUrl: String,
        summary: String,
        deadlineDate: String?,
        onResult: (Result<Opportunity>) -> Unit
    ) {
        viewModelScope.launch(ioDispatcher) {
            val result = importOpportunityUseCase(
                input = ImportOpportunityInput(
                    ownerUid = ownerUid,
                    title = title,
                    organizer = organizer,
                    category = category,
                    sourceUrl = sourceUrl,
                    summary = summary,
                    deadlineDate = deadlineDate
                ),
                existingOpportunities = latestVisibleOpportunities
            )
            result.onSuccess { opp ->
                feedbackFlow.value = "Đã lưu cơ hội: ${opp.title}"
            }.onFailure { err ->
                feedbackFlow.value = err.message
            }
            onResult(result)
        }
    }
}
