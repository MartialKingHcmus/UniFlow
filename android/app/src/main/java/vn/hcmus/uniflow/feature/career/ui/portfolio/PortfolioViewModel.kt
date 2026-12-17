package vn.hcmus.uniflow.feature.career.ui.portfolio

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
import vn.hcmus.uniflow.core.model.ProjectSummary
import vn.hcmus.uniflow.core.model.ProjectSummaryRepository
import vn.hcmus.uniflow.feature.career.data.repository.DevCareerFixtures
import vn.hcmus.uniflow.feature.career.domain.model.AchievementType
import vn.hcmus.uniflow.feature.career.domain.model.CertificateRecord
import vn.hcmus.uniflow.feature.career.domain.model.PortfolioItem
import vn.hcmus.uniflow.feature.career.domain.repository.CareerRepository
import vn.hcmus.uniflow.feature.career.domain.usecase.CareerValidators

enum class PortfolioTab(val label: String) {
    PROJECTS("Dự án (F5.15)"),
    CERTIFICATES("Chứng chỉ & Thành tích (F5.16)")
}

sealed interface PortfolioUiState {
    data object Loading : PortfolioUiState
    data object Empty : PortfolioUiState
    data class Success(
        val portfolioItems: List<PortfolioItem>,
        val certificates: List<CertificateRecord>,
        val availableTeamProjects: List<ProjectSummary>,
        val resolvedDocuments: Map<String, DocumentRef>,
        val feedbackMessage: String? = null
    ) : PortfolioUiState

    data class Error(val message: String) : PortfolioUiState
}

class PortfolioViewModel(
    private val repository: CareerRepository,
    private val projectSummaryRepository: ProjectSummaryRepository,
    private val fileRepository: FileRepository,
    private val ownerUid: String = DevCareerFixtures.DEV_USER_UID,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.Main
) : ViewModel() {

    private val _uiState = MutableStateFlow<PortfolioUiState>(PortfolioUiState.Loading)
    val uiState: StateFlow<PortfolioUiState> = _uiState.asStateFlow()

    private val _selectedTab = MutableStateFlow(PortfolioTab.PROJECTS)
    val selectedTab: StateFlow<PortfolioTab> = _selectedTab.asStateFlow()

    private val feedbackFlow = MutableStateFlow<String?>(null)
    private var latestPortfolioItems: List<PortfolioItem> = emptyList()
    private var observeJob: Job? = null

    init {
        load()
    }

    fun selectTab(tab: PortfolioTab) {
        _selectedTab.value = tab
    }

    fun load() {
        observeJob?.cancel()
        _uiState.value = PortfolioUiState.Loading
        observeJob = viewModelScope.launch(ioDispatcher) {
            combine(
                repository.observePortfolioItems(ownerUid),
                repository.observeCertificates(ownerUid),
                projectSummaryRepository.observeProjects(ownerUid),
                feedbackFlow
            ) { items, certs, teamProjects, feedback ->
                latestPortfolioItems = items
                if (items.isEmpty() && certs.isEmpty() && teamProjects.isEmpty()) {
                    PortfolioUiState.Empty
                } else {
                    val docIds = (items.mapNotNull { it.evidenceDocumentId } +
                        certs.mapNotNull { it.evidenceDocumentId }).distinct()
                    val resolved = mutableMapOf<String, DocumentRef>()
                    docIds.forEach { id ->
                        fileRepository.get(id)?.let { resolved[id] = it }
                    }
                    PortfolioUiState.Success(
                        portfolioItems = items,
                        certificates = certs,
                        availableTeamProjects = teamProjects,
                        resolvedDocuments = resolved,
                        feedbackMessage = feedback
                    )
                }
            }.catch { error ->
                _uiState.value = PortfolioUiState.Error(
                    error.message ?: "Không thể tải Portfolio & Thành tích"
                )
            }.collect { next ->
                _uiState.value = next
            }
        }
    }

    fun addPortfolioItem(
        title: String,
        role: String,
        summary: String,
        githubUrl: String?,
        evidenceDocumentId: String?,
        skillTagsRaw: String,
        isPublic: Boolean = false,
        nowEpochMs: Long = System.currentTimeMillis()
    ) {
        val cleanTitle = title.trim()
        if (cleanTitle.isEmpty()) {
            feedbackFlow.value = "Tên dự án không được để trống"
            return
        }
        val cleanGithub = githubUrl?.trim()?.takeIf { it.isNotEmpty() }
        if (cleanGithub != null && !CareerValidators.isValidHttpUrl(cleanGithub)) {
            feedbackFlow.value = "Link GitHub/Minh chứng phải là http:// hoặc https://"
            return
        }
        viewModelScope.launch(ioDispatcher) {
            val item = PortfolioItem(
                id = "pf_${UUID.randomUUID()}",
                ownerUid = ownerUid,
                title = cleanTitle,
                role = role.trim().ifEmpty { "Contributor" },
                summary = summary.trim().ifEmpty { "Dự án cá nhân / học phần." },
                linkedProjectId = null,
                githubUrl = cleanGithub,
                evidenceDocumentId = evidenceDocumentId?.trim()?.takeIf { it.isNotEmpty() },
                skillTags = CareerValidators.parseCommaSeparatedSkills(skillTagsRaw),
                isPublic = isPublic,
                createdAtEpochMs = nowEpochMs
            )
            repository.upsertPortfolioItem(item)
            feedbackFlow.value = "Đã lưu dự án $cleanTitle"
        }
    }

    fun importProjectFromTv3(
        project: ProjectSummary,
        nowEpochMs: Long = System.currentTimeMillis()
    ) {
        if (latestPortfolioItems.any { it.linkedProjectId == project.projectId }) {
            feedbackFlow.value = "Dự án '${project.title}' đã được đưa vào Portfolio"
            return
        }
        viewModelScope.launch(ioDispatcher) {
            val item = PortfolioItem(
                id = "pf_${UUID.randomUUID()}",
                ownerUid = ownerUid,
                title = project.title,
                role = "Thành viên dự án nhóm",
                summary = "Liên kết từ dự án TV3 (mặc định riêng tư cho đến khi bạn bật công khai).",
                linkedProjectId = project.projectId,
                isPublic = false,
                createdAtEpochMs = nowEpochMs
            )
            repository.upsertPortfolioItem(item)
            feedbackFlow.value = "Đã nhập dự án từ TV3 (chế độ riêng tư)"
        }
    }

    fun togglePortfolioVisibility(item: PortfolioItem) {
        viewModelScope.launch(ioDispatcher) {
            repository.upsertPortfolioItem(item.copy(isPublic = !item.isPublic))
        }
    }

    fun deletePortfolioItem(itemId: String) {
        viewModelScope.launch(ioDispatcher) {
            repository.deletePortfolioItem(ownerUid, itemId)
        }
    }

    fun addCertificate(
        title: String,
        issuer: String,
        type: AchievementType,
        issuedDate: String,
        expiresDate: String?,
        credentialUrl: String?,
        evidenceDocumentId: String?
    ) {
        val cleanTitle = title.trim()
        val cleanIssuer = issuer.trim()
        if (cleanTitle.isEmpty() || cleanIssuer.isEmpty()) {
            feedbackFlow.value = "Cần nhập tên chứng chỉ/thành tích và đơn vị cấp"
            return
        }
        val cleanIssued = issuedDate.trim()
        if (!CareerValidators.isValidIsoDate(cleanIssued)) {
            feedbackFlow.value = "Ngày cấp phải đúng định dạng YYYY-MM-DD"
            return
        }
        val cleanExpires = expiresDate?.trim()?.takeIf { it.isNotEmpty() }
        if (cleanExpires != null && !CareerValidators.isValidIsoDate(cleanExpires)) {
            feedbackFlow.value = "Ngày hết hạn phải đúng định dạng YYYY-MM-DD"
            return
        }
        val cleanUrl = credentialUrl?.trim()?.takeIf { it.isNotEmpty() }
        if (cleanUrl != null && !CareerValidators.isValidHttpUrl(cleanUrl)) {
            feedbackFlow.value = "Link xác thực phải là http:// hoặc https://"
            return
        }
        viewModelScope.launch(ioDispatcher) {
            val record = CertificateRecord(
                id = "cert_${UUID.randomUUID()}",
                ownerUid = ownerUid,
                title = cleanTitle,
                issuer = cleanIssuer,
                type = type,
                issuedDate = cleanIssued,
                expiresDate = cleanExpires,
                credentialUrl = cleanUrl,
                evidenceDocumentId = evidenceDocumentId?.trim()?.takeIf { it.isNotEmpty() }
            )
            repository.upsertCertificate(record)
            feedbackFlow.value = "Đã lưu $cleanTitle"
        }
    }

    fun deleteCertificate(certId: String) {
        viewModelScope.launch(ioDispatcher) {
            repository.deleteCertificate(ownerUid, certId)
        }
    }
}
