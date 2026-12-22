package vn.hcmus.uniflow.feature.career.ui.profile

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
import vn.hcmus.uniflow.core.model.DocumentRef
import vn.hcmus.uniflow.core.model.FileRepository
import vn.hcmus.uniflow.feature.career.data.repository.DevCareerFixtures
import vn.hcmus.uniflow.feature.career.domain.model.CareerGoal
import vn.hcmus.uniflow.feature.career.domain.model.CareerPosition
import vn.hcmus.uniflow.feature.career.domain.model.GoalStatus
import vn.hcmus.uniflow.feature.career.domain.model.SavedJobDescription
import vn.hcmus.uniflow.feature.career.domain.model.SkillCategory
import vn.hcmus.uniflow.feature.career.domain.model.SkillGapResult
import vn.hcmus.uniflow.feature.career.domain.model.SkillProficiency
import vn.hcmus.uniflow.feature.career.domain.model.UserSkill
import vn.hcmus.uniflow.feature.career.domain.repository.CareerRepository
import vn.hcmus.uniflow.feature.career.domain.usecase.AnalyzeSkillGapUseCase
import vn.hcmus.uniflow.feature.career.domain.usecase.CareerValidators

enum class ProfileSectionTab(val label: String) {
    POSITIONS("Vị trí (F5.01)"),
    GOALS("Mục tiêu (F5.02)"),
    SKILLS("Kỹ năng (F5.03)"),
    JDS("JD & Skill Gap (F5.04/05)")
}

sealed interface CareerProfileUiState {
    data object Loading : CareerProfileUiState
    data object Empty : CareerProfileUiState
    data class Success(
        val positions: List<CareerPosition>,
        val goals: List<CareerGoal>,
        val skills: List<UserSkill>,
        val jobDescriptions: List<SavedJobDescription>,
        val resolvedDocuments: Map<String, DocumentRef>,
        val skillGapByJdId: Map<String, SkillGapResult> = emptyMap(),
        val feedbackMessage: String? = null
    ) : CareerProfileUiState

    data class Error(val message: String) : CareerProfileUiState
}

class CareerProfileViewModel(
    private val repository: CareerRepository,
    private val fileRepository: FileRepository,
    private val ownerUid: String = DevCareerFixtures.DEV_USER_UID,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.Main,
    private val analyzeSkillGapUseCase: AnalyzeSkillGapUseCase = AnalyzeSkillGapUseCase()
) : ViewModel() {

    private val _uiState = MutableStateFlow<CareerProfileUiState>(CareerProfileUiState.Loading)
    val uiState: StateFlow<CareerProfileUiState> = _uiState.asStateFlow()

    private val _selectedTab = MutableStateFlow(ProfileSectionTab.POSITIONS)
    val selectedTab: StateFlow<ProfileSectionTab> = _selectedTab.asStateFlow()

    private val feedbackFlow = MutableStateFlow<String?>(null)
    private var observeJob: Job? = null

    init {
        load()
    }

    fun selectTab(tab: ProfileSectionTab) {
        _selectedTab.value = tab
    }

    fun clearFeedback() {
        feedbackFlow.value = null
    }

    fun load() {
        observeJob?.cancel()
        _uiState.value = CareerProfileUiState.Loading
        observeJob = viewModelScope.launch(ioDispatcher) {
            combine(
                repository.observePositions(ownerUid),
                repository.observeGoals(ownerUid),
                repository.observeSkills(ownerUid),
                repository.observeJobDescriptions(ownerUid),
                feedbackFlow
            ) { positions, goals, skills, jds, feedback ->
                if (positions.isEmpty() && goals.isEmpty() && skills.isEmpty() && jds.isEmpty()) {
                    CareerProfileUiState.Empty
                } else {
                    val docIds = skills.mapNotNull { it.linkedDocumentId }.distinct()
                    val resolved = mutableMapOf<String, DocumentRef>()
                    docIds.forEach { docId ->
                        fileRepository.get(docId)?.let { resolved[docId] = it }
                    }
                    val skillGaps = jds.associate { jd ->
                        jd.id to analyzeSkillGapUseCase.analyzeJobDescription(jd, skills)
                    }
                    CareerProfileUiState.Success(
                        positions = positions,
                        goals = goals,
                        skills = skills,
                        jobDescriptions = jds,
                        resolvedDocuments = resolved,
                        skillGapByJdId = skillGaps,
                        feedbackMessage = feedback
                    )
                }
            }.catch { error ->
                _uiState.value = CareerProfileUiState.Error(
                    error.message ?: "Không thể tải hồ sơ nghề nghiệp"
                )
            }.collect { nextState ->
                _uiState.value = nextState
            }
        }
    }

    fun addCustomPosition(
        title: String,
        category: String,
        summary: String,
        suggestedSkillsRaw: String,
        resourceUrl: String
    ) {
        val cleanTitle = title.trim()
        if (cleanTitle.isEmpty()) {
            feedbackFlow.value = "Tên vị trí nghề nghiệp không được để trống"
            return
        }
        val cleanUrl = resourceUrl.trim().takeIf { it.isNotEmpty() }
        if (cleanUrl != null && !CareerValidators.isValidHttpUrl(cleanUrl)) {
            feedbackFlow.value = "Link tham khảo vị trí phải là http:// hoặc https://"
            return
        }
        viewModelScope.launch(ioDispatcher) {
            val position = CareerPosition(
                id = "pos_custom_${UUID.randomUUID()}",
                title = cleanTitle,
                category = category.trim().ifEmpty { "Tùy chỉnh" },
                summary = summary.trim().ifEmpty { "Vị trí do sinh viên tự thêm." },
                suggestedSkills = CareerValidators.parseCommaSeparatedSkills(suggestedSkillsRaw),
                resourceUrl = cleanUrl,
                isCustom = true
            )
            repository.addCustomPosition(ownerUid, position)
            feedbackFlow.value = "Đã thêm vị trí $cleanTitle"
        }
    }

    fun addGoal(
        targetTitle: String,
        targetDate: String?,
        status: GoalStatus,
        notes: String,
        positionId: String? = null,
        nowEpochMs: Long = System.currentTimeMillis()
    ) {
        val cleanTitle = targetTitle.trim()
        if (cleanTitle.isEmpty()) {
            feedbackFlow.value = "Tên mục tiêu nghề nghiệp không được để trống"
            return
        }
        val cleanDate = targetDate?.trim()?.takeIf { it.isNotEmpty() }
        if (cleanDate != null && !CareerValidators.isValidIsoDate(cleanDate)) {
            feedbackFlow.value = "Thời hạn mục tiêu phải đúng định dạng YYYY-MM-DD"
            return
        }
        viewModelScope.launch(ioDispatcher) {
            val goal = CareerGoal(
                id = "goal_${UUID.randomUUID()}",
                ownerUid = ownerUid,
                positionId = positionId,
                targetTitle = cleanTitle,
                targetDate = cleanDate,
                status = status,
                notes = notes.trim(),
                createdAtEpochMs = nowEpochMs,
                updatedAtEpochMs = nowEpochMs
            )
            repository.upsertGoal(goal)
            feedbackFlow.value = "Đã lưu mục tiêu $cleanTitle"
        }
    }

    fun updateGoalStatus(goal: CareerGoal, newStatus: GoalStatus, nowEpochMs: Long = System.currentTimeMillis()) {
        viewModelScope.launch(ioDispatcher) {
            repository.upsertGoal(goal.copy(status = newStatus, updatedAtEpochMs = nowEpochMs))
        }
    }

    fun deleteGoal(goalId: String) {
        viewModelScope.launch(ioDispatcher) {
            repository.deleteGoal(ownerUid, goalId)
        }
    }

    fun addSkill(
        name: String,
        category: SkillCategory,
        proficiency: SkillProficiency,
        evidenceUrl: String?,
        linkedDocumentId: String?
    ) {
        val cleanName = name.trim()
        if (cleanName.isEmpty()) {
            feedbackFlow.value = "Tên kỹ năng không được để trống"
            return
        }
        val cleanUrl = evidenceUrl?.trim()?.takeIf { it.isNotEmpty() }
        if (cleanUrl != null && !CareerValidators.isValidHttpUrl(cleanUrl)) {
            feedbackFlow.value = "URL minh chứng phải là http:// hoặc https://"
            return
        }
        val cleanDocId = linkedDocumentId?.trim()?.takeIf { it.isNotEmpty() }
        viewModelScope.launch(ioDispatcher) {
            val skill = UserSkill(
                id = "skill_${UUID.randomUUID()}",
                ownerUid = ownerUid,
                normalizedKey = AnalyzeSkillGapUseCase.normalizeSkillAlias(cleanName),
                name = cleanName,
                category = category,
                proficiency = proficiency,
                evidenceUrl = cleanUrl,
                linkedDocumentId = cleanDocId
            )
            repository.upsertSkill(skill)
            feedbackFlow.value = "Đã lưu kỹ năng $cleanName"
        }
    }

    fun deleteSkill(skillId: String) {
        viewModelScope.launch(ioDispatcher) {
            repository.deleteSkill(ownerUid, skillId)
        }
    }

    fun addJobDescription(
        company: String,
        positionTitle: String,
        sourceUrl: String?,
        rawContent: String,
        requiredSkillsRaw: String,
        preferredSkillsRaw: String,
        nowEpochMs: Long = System.currentTimeMillis()
    ) {
        val cleanCompany = company.trim()
        val cleanPosition = positionTitle.trim()
        if (cleanCompany.isEmpty() || cleanPosition.isEmpty()) {
            feedbackFlow.value = "Cần nhập tên công ty và vị trí tuyển dụng"
            return
        }
        val cleanUrl = sourceUrl?.trim()?.takeIf { it.isNotEmpty() }
        if (cleanUrl != null && !CareerValidators.isValidHttpUrl(cleanUrl)) {
            feedbackFlow.value = "Link JD phải là http:// hoặc https://"
            return
        }
        val requiredSkills = CareerValidators.parseCommaSeparatedSkills(requiredSkillsRaw)
        if (requiredSkills.isEmpty()) {
            feedbackFlow.value = "Cần nhập ít nhất 1 kỹ năng yêu cầu (phân tách bằng dấu phẩy)"
            return
        }
        viewModelScope.launch(ioDispatcher) {
            val jd = SavedJobDescription(
                id = "jd_${UUID.randomUUID()}",
                ownerUid = ownerUid,
                company = cleanCompany,
                positionTitle = cleanPosition,
                sourceUrl = cleanUrl,
                rawContent = rawContent.trim(),
                requiredSkills = requiredSkills,
                preferredSkills = CareerValidators.parseCommaSeparatedSkills(preferredSkillsRaw),
                savedAtEpochMs = nowEpochMs
            )
            repository.upsertJobDescription(jd)
            feedbackFlow.value = "Đã lưu JD $cleanPosition – $cleanCompany"
        }
    }

    fun deleteJobDescription(jdId: String) {
        viewModelScope.launch(ioDispatcher) {
            repository.deleteJobDescription(ownerUid, jdId)
        }
    }
}
