package vn.hcmus.uniflow.feature.career.ui.opportunity

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import vn.hcmus.uniflow.core.model.AcademicSummary
import vn.hcmus.uniflow.core.model.AcademicSummaryRepository
import vn.hcmus.uniflow.core.model.FakeAcademicSummaryRepository
import vn.hcmus.uniflow.feature.career.data.repository.DevCareerFixtures
import vn.hcmus.uniflow.feature.career.domain.model.Opportunity
import vn.hcmus.uniflow.feature.career.domain.model.OpportunityCategory
import vn.hcmus.uniflow.feature.career.domain.repository.CareerRepository
import vn.hcmus.uniflow.feature.career.domain.usecase.FilterAndRankOpportunitiesUseCase
import vn.hcmus.uniflow.feature.career.domain.usecase.ImportOpportunityInput
import vn.hcmus.uniflow.feature.career.domain.usecase.ImportOpportunityUseCase
import vn.hcmus.uniflow.feature.career.domain.usecase.OpportunityFilterCriteria
import vn.hcmus.uniflow.feature.career.domain.usecase.OpportunityRecommendationItem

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
        val feedbackMessage: String? = null,
        val recommendations: List<OpportunityRecommendationItem> = emptyList(),
        val majorQuery: String = "",
        val selectedYearLevel: Int? = null,
        val hideKnownIneligible: Boolean = false,
        val sortByNearestDeadline: Boolean = false,
        val academicConsent: Boolean = false
    ) : OpportunityHubUiState

    data class Error(val message: String) : OpportunityHubUiState
}

class OpportunityHubViewModel(
    private val repository: CareerRepository,
    private val importOpportunityUseCase: ImportOpportunityUseCase,
    private val ownerUid: String = DevCareerFixtures.DEV_USER_UID,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.Main,
    private val academicSummaryRepository: AcademicSummaryRepository = FakeAcademicSummaryRepository(null),
    private val filterAndRankUseCase: FilterAndRankOpportunitiesUseCase = FilterAndRankOpportunitiesUseCase(),
    private val todayIsoDateProvider: () -> String = { currentIsoDateVn() }
) : ViewModel() {

    private val _uiState = MutableStateFlow<OpportunityHubUiState>(OpportunityHubUiState.Loading)
    val uiState: StateFlow<OpportunityHubUiState> = _uiState.asStateFlow()

    private val searchQueryFlow = MutableStateFlow("")
    private val categoryFilterFlow = MutableStateFlow<OpportunityCategory?>(null)
    private val savedOnlyFlow = MutableStateFlow(false)
    private val majorQueryFlow = MutableStateFlow("")
    private val yearLevelFlow = MutableStateFlow<Int?>(null)
    private val hideKnownIneligibleFlow = MutableStateFlow(false)
    private val sortByNearestDeadlineFlow = MutableStateFlow(false)
    private val academicConsentFlow = MutableStateFlow(false)
    private val academicSummaryFlow = MutableStateFlow<AcademicSummary?>(null)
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
            val baseDataFlow = combine(
                repository.observeVisibleOpportunities(ownerUid),
                repository.observeSavedOpportunityIds(ownerUid),
                repository.observeSkills(ownerUid),
                repository.observeCertificates(ownerUid)
            ) { visible, savedIds, skills, certificates ->
                BaseOpportunityData(visible, savedIds, skills, certificates)
            }

            val smartFilterFlow = combine(
                searchQueryFlow,
                categoryFilterFlow,
                savedOnlyFlow,
                majorQueryFlow,
                yearLevelFlow
            ) { query, category, savedOnly, major, year ->
                SmartFilterInput(query, category, savedOnly, major, year)
            }

            val rankingConfigFlow = combine(
                hideKnownIneligibleFlow,
                sortByNearestDeadlineFlow,
                academicConsentFlow,
                academicSummaryFlow,
                feedbackFlow
            ) { hideIneligible, sortNearest, consent, academicSummary, feedback ->
                RankingConfig(hideIneligible, sortNearest, consent, academicSummary, feedback)
            }

            combine(baseDataFlow, smartFilterFlow, rankingConfigFlow) { data, filter, ranking ->
                latestVisibleOpportunities = data.visible
                if (data.visible.isEmpty()) {
                    OpportunityHubUiState.Empty
                } else {
                    val criteria = OpportunityFilterCriteria(
                        searchQuery = filter.query,
                        category = filter.category,
                        savedOnly = filter.savedOnly,
                        savedIds = data.savedIds,
                        majorQuery = filter.major,
                        yearLevel = filter.year,
                        hideKnownIneligible = ranking.hideIneligible,
                        sortByNearestDeadline = ranking.sortNearest,
                        todayIsoDate = todayIsoDateProvider()
                    )
                    val ranked = filterAndRankUseCase(
                        opportunities = data.visible,
                        criteria = criteria,
                        academicSummary = ranking.academicSummary,
                        academicConsent = ranking.consent,
                        userSkills = data.skills,
                        certificates = data.certificates
                    )
                    OpportunityHubUiState.Success(
                        allVisibleCount = data.visible.size,
                        items = ranked.map { it.opportunity },
                        savedIds = data.savedIds,
                        searchQuery = filter.query,
                        selectedCategory = filter.category,
                        savedOnly = filter.savedOnly,
                        feedbackMessage = ranking.feedback,
                        recommendations = ranked,
                        majorQuery = filter.major,
                        selectedYearLevel = filter.year,
                        hideKnownIneligible = ranking.hideIneligible,
                        sortByNearestDeadline = ranking.sortNearest,
                        academicConsent = ranking.consent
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

    fun updateMajorQuery(major: String) {
        majorQueryFlow.value = major
    }

    fun selectYearLevel(year: Int?) {
        yearLevelFlow.value = if (yearLevelFlow.value == year) null else year
    }

    fun toggleHideKnownIneligible() {
        hideKnownIneligibleFlow.value = !hideKnownIneligibleFlow.value
    }

    fun toggleSortByNearestDeadline() {
        sortByNearestDeadlineFlow.value = !sortByNearestDeadlineFlow.value
    }

    fun toggleAcademicConsent() {
        val next = !academicConsentFlow.value
        academicConsentFlow.value = next
        if (next) {
            viewModelScope.launch(ioDispatcher) {
                academicSummaryFlow.value = academicSummaryRepository.getForOwner(ownerUid)
            }
        } else {
            academicSummaryFlow.value = null
        }
    }

    fun clearFilters() {
        searchQueryFlow.value = ""
        categoryFilterFlow.value = null
        savedOnlyFlow.value = false
        majorQueryFlow.value = ""
        yearLevelFlow.value = null
        hideKnownIneligibleFlow.value = false
        sortByNearestDeadlineFlow.value = false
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
        importManualOpportunityWithConditions(
            title = title,
            organizer = organizer,
            category = category,
            sourceUrl = sourceUrl,
            summary = summary,
            deadlineDate = deadlineDate,
            minGpa = null,
            minConductScore = null,
            requiredSkillsRaw = "",
            onResult = onResult
        )
    }

    fun importManualOpportunityWithConditions(
        title: String,
        organizer: String,
        category: OpportunityCategory,
        sourceUrl: String,
        summary: String,
        deadlineDate: String?,
        minGpa: Double?,
        minConductScore: Double?,
        requiredSkillsRaw: String,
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
                    deadlineDate = deadlineDate,
                    minGpa = minGpa,
                    gpaScale = if (minGpa != null) 4.0 else null,
                    minConductScore = minConductScore,
                    requiredSkillsRaw = requiredSkillsRaw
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

    private data class BaseOpportunityData(
        val visible: List<Opportunity>,
        val savedIds: Set<String>,
        val skills: List<vn.hcmus.uniflow.feature.career.domain.model.UserSkill>,
        val certificates: List<vn.hcmus.uniflow.feature.career.domain.model.CertificateRecord>
    )

    private data class SmartFilterInput(
        val query: String,
        val category: OpportunityCategory?,
        val savedOnly: Boolean,
        val major: String,
        val year: Int?
    )

    private data class RankingConfig(
        val hideIneligible: Boolean,
        val sortNearest: Boolean,
        val consent: Boolean,
        val academicSummary: AcademicSummary?,
        val feedback: String?
    )

    companion object {
        fun currentIsoDateVn(): String {
            val formatter = SimpleDateFormat("yyyy-MM-dd", Locale.ROOT).apply {
                timeZone = TimeZone.getTimeZone("Asia/Ho_Chi_Minh")
            }
            return formatter.format(Date())
        }
    }
}
