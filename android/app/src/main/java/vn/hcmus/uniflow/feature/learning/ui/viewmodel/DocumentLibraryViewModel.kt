package vn.hcmus.uniflow.feature.learning.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.job
import kotlinx.coroutines.launch
import vn.hcmus.uniflow.feature.learning.data.datasource.local.mock.MockSeed
import vn.hcmus.uniflow.feature.learning.data.datasource.local.mock.MockSession
import vn.hcmus.uniflow.feature.learning.domain.model.DocumentFilter
import vn.hcmus.uniflow.feature.learning.domain.model.DocumentItem
import vn.hcmus.uniflow.feature.learning.domain.model.DocumentSort
import vn.hcmus.uniflow.feature.learning.domain.model.LearningErrorCode
import vn.hcmus.uniflow.feature.learning.domain.model.LearningException
import vn.hcmus.uniflow.feature.learning.domain.storage.UploadState
import vn.hcmus.uniflow.feature.learning.domain.usecase.DeleteDocumentUseCase
import vn.hcmus.uniflow.feature.learning.domain.usecase.ObserveDocumentsUseCase
import vn.hcmus.uniflow.feature.learning.domain.usecase.RenameDocumentUseCase
import vn.hcmus.uniflow.feature.learning.domain.usecase.RetryUploadUseCase
import vn.hcmus.uniflow.feature.learning.domain.usecase.UploadDocumentParams
import vn.hcmus.uniflow.feature.learning.domain.usecase.UploadDocumentUseCase
import vn.hcmus.uniflow.feature.learning.domain.usecase.filterAndSortDocuments
import vn.hcmus.uniflow.feature.learning.domain.usecase.validateUpload
import vn.hcmus.uniflow.feature.learning.ui.state.DocumentLibraryEffect
import vn.hcmus.uniflow.feature.learning.ui.state.DocumentLibraryEmptyReason
import vn.hcmus.uniflow.feature.learning.ui.state.DocumentLibraryUiEvent
import vn.hcmus.uniflow.feature.learning.ui.state.DocumentLibraryUiState
import vn.hcmus.uniflow.feature.learning.ui.state.SelectedUploadInput
import vn.hcmus.uniflow.feature.learning.ui.state.UploadItemUiState

class DocumentLibraryViewModel(
    private val courseId: String,
    private val observeDocumentsUseCase: ObserveDocumentsUseCase,
    private val uploadDocumentUseCase: UploadDocumentUseCase,
    private val retryUploadUseCase: RetryUploadUseCase,
    private val renameDocumentUseCase: RenameDocumentUseCase,
    private val deleteDocumentUseCase: DeleteDocumentUseCase,
    private val courseTitle: String = MockSeed.findCourseById(courseId)?.let {
        "${it.code} · ${it.title}"
    } ?: "Thư viện tài liệu",
    private val showMockBanner: Boolean = false,
    private val searchDebounceMs: Long = DEFAULT_SEARCH_DEBOUNCE_MS,
    externalScope: CoroutineScope? = null,
    private val ownerUidProvider: () -> String = { MockSession.currentUid },
) : ViewModel() {

    private val scope: CoroutineScope = externalScope ?: viewModelScope

    private val rawSearchQuery = MutableStateFlow("")
    private var appliedSearchQuery: String = ""
    private var selectedFilter: DocumentFilter = DocumentFilter.ALL
    private var selectedSort: DocumentSort = DocumentSort.NEWEST
    private var loadedDocuments: List<DocumentItem>? = null
    private var lastError: Throwable? = null
    private var pendingRenameDoc: DocumentItem? = null
    private var pendingDeleteDoc: DocumentItem? = null
    private var uploads: List<UploadItemUiState> = emptyList()
    private val uploadJobs = mutableMapOf<String, Job>()
    private val retryParamsById = mutableMapOf<String, UploadDocumentParams>()
    private var observeJob: Job? = null

    private val _uiState = MutableStateFlow<DocumentLibraryUiState>(
        DocumentLibraryUiState.Loading(
            courseId = courseId,
            courseTitle = courseTitle,
            showMockBanner = showMockBanner,
        )
    )
    val uiState: StateFlow<DocumentLibraryUiState> = _uiState.asStateFlow()

    private val _effects = MutableSharedFlow<DocumentLibraryEffect>(extraBufferCapacity = 32)
    val effects: SharedFlow<DocumentLibraryEffect> = _effects.asSharedFlow()

    init {
        observeSearchDebounce()
        observeDocuments()
    }

    fun onEvent(event: DocumentLibraryUiEvent) {
        when (event) {
            is DocumentLibraryUiEvent.SearchQueryChanged -> {
                updateUiStateCopy(searchQuery = event.query)
                rawSearchQuery.value = event.query
            }

            DocumentLibraryUiEvent.ClearSearchAndFilter -> {
                selectedFilter = DocumentFilter.ALL
                appliedSearchQuery = ""
                updateUiStateCopy(
                    searchQuery = "",
                    selectedFilter = DocumentFilter.ALL,
                )
                rawSearchQuery.value = ""
                recomputeUiStateIfLoaded()
            }

            is DocumentLibraryUiEvent.FilterSelected -> {
                selectedFilter = event.filter
                updateUiStateCopy(selectedFilter = event.filter)
                recomputeUiStateIfLoaded()
            }

            is DocumentLibraryUiEvent.SortSelected -> {
                selectedSort = event.sort
                updateUiStateCopy(selectedSort = event.sort)
                recomputeUiStateIfLoaded()
            }

            DocumentLibraryUiEvent.RetryLoad -> {
                loadedDocuments = null
                lastError = null
                observeDocuments()
            }

            is DocumentLibraryUiEvent.UploadSelected -> startUpload(event.input)
            is DocumentLibraryUiEvent.CancelUpload -> cancelUpload(event.documentId)
            is DocumentLibraryUiEvent.RetryUpload -> retryUpload(event.documentId)
            is DocumentLibraryUiEvent.DismissFailedUpload -> removeUploadItem(event.documentId)

            is DocumentLibraryUiEvent.RequestRename -> {
                pendingRenameDoc = event.document
                updateUiStateCopy(pendingRenameDoc = event.document)
            }

            is DocumentLibraryUiEvent.ConfirmRename -> {
                pendingRenameDoc = null
                updateUiStateCopy(pendingRenameDoc = null)
                performRename(event.documentId, event.newFileName)
            }

            DocumentLibraryUiEvent.DismissRenameDialog -> {
                pendingRenameDoc = null
                updateUiStateCopy(pendingRenameDoc = null)
            }

            is DocumentLibraryUiEvent.RequestDelete -> {
                pendingDeleteDoc = event.document
                updateUiStateCopy(pendingDeleteDoc = event.document)
            }

            is DocumentLibraryUiEvent.ConfirmDelete -> {
                pendingDeleteDoc = null
                updateUiStateCopy(pendingDeleteDoc = null)
                performDelete(event.documentId)
            }

            DocumentLibraryUiEvent.DismissDeleteDialog -> {
                pendingDeleteDoc = null
                updateUiStateCopy(pendingDeleteDoc = null)
            }

            is DocumentLibraryUiEvent.RetryDelete -> performDelete(event.documentId)
            is DocumentLibraryUiEvent.DocumentClicked -> {
                _effects.tryEmit(DocumentLibraryEffect.NavigateToDocumentViewer(event.documentId))
            }
        }
    }

    @OptIn(FlowPreview::class)
    private fun observeSearchDebounce() {
        val queryFlow = if (searchDebounceMs > 0L) {
            rawSearchQuery.debounce(searchDebounceMs)
        } else {
            rawSearchQuery
        }
        scope.launch {
            queryFlow.collect { query ->
                appliedSearchQuery = query
                recomputeUiStateIfLoaded()
            }
        }
    }

    private fun observeDocuments() {
        observeJob?.cancel()
        emitLoadingState()
        observeJob = scope.launch {
            observeDocumentsUseCase(courseId).collect { result ->
                val docs = result.getOrElse { error ->
                    loadedDocuments = null
                    lastError = error
                    emitErrorState(error)
                    return@collect
                }
                lastError = null
                loadedDocuments = docs
                recomputeUiStateIfLoaded()
            }
        }
    }

    private fun startUpload(input: SelectedUploadInput) {
        validateUpload(
            fileName = input.fileName,
            mimeType = input.mimeType,
            sizeBytes = input.sizeBytes,
            headBytes = input.headBytes,
        ).onFailure { error ->
            _effects.tryEmit(
                DocumentLibraryEffect.ShowSnackbar(
                    message = error.message ?: "Tệp không hợp lệ.",
                )
            )
            return
        }

        val params = UploadDocumentParams(
            courseId = courseId,
            ownerUid = ownerUidProvider(),
            fileName = input.fileName,
            mimeType = input.mimeType,
            sizeBytes = input.sizeBytes,
            headBytes = input.headBytes,
            openInputStream = input.openInputStream,
        )

        scope.launch {
            val job = coroutineContext.job
            var trackedDocId: String? = null
            uploadDocumentUseCase(params).collect { update ->
                trackedDocId = update.documentId
                if (update.documentId.isNotBlank() && update.state !is UploadState.Success) {
                    uploadJobs[update.documentId] = job
                    retryParamsById[update.documentId] = params.copy(existingDocumentId = update.documentId)
                }
                handleUploadUpdate(
                    documentId = update.documentId,
                    fileName = input.fileName,
                    sizeBytes = input.sizeBytes,
                    mimeType = input.mimeType,
                    state = update.state,
                )
            }
            trackedDocId?.let { uploadJobs.remove(it) }
        }
    }

    private fun retryUpload(documentId: String) {
        val savedParams = retryParamsById[documentId] ?: return
        uploadJobs[documentId]?.cancel()
        scope.launch {
            uploadJobs[documentId] = coroutineContext.job
            retryUploadUseCase(documentId, savedParams).collect { update ->
                handleUploadUpdate(
                    documentId = update.documentId,
                    fileName = savedParams.fileName,
                    sizeBytes = savedParams.sizeBytes,
                    mimeType = savedParams.mimeType,
                    state = update.state,
                )
            }
            uploadJobs.remove(documentId)
        }
    }

    private fun handleUploadUpdate(
        documentId: String,
        fileName: String,
        sizeBytes: Long,
        mimeType: String,
        state: UploadState,
    ) {
        when (state) {
            UploadState.Idle,
            UploadState.Validating,
            is UploadState.Progress -> {
                upsertUploadItem(
                    UploadItemUiState(
                        documentId = documentId,
                        fileName = fileName,
                        sizeBytes = sizeBytes,
                        mimeType = mimeType,
                        state = state,
                    )
                )
            }

            is UploadState.Failed -> {
                uploadJobs.remove(documentId)
                upsertUploadItem(
                    UploadItemUiState(
                        documentId = documentId,
                        fileName = fileName,
                        sizeBytes = sizeBytes,
                        mimeType = mimeType,
                        state = state,
                    )
                )
                _effects.tryEmit(DocumentLibraryEffect.ShowSnackbar(message = state.message))
            }

            UploadState.Cancelled -> {
                uploadJobs.remove(documentId)
                retryParamsById.remove(documentId)
                removeUploadItem(documentId)
            }

            is UploadState.Success -> {
                uploadJobs.remove(documentId)
                retryParamsById.remove(documentId)
                removeUploadItem(documentId)
                _effects.tryEmit(DocumentLibraryEffect.ShowSnackbar(message = "Đã tải lên $fileName"))
            }
        }
    }

    private fun cancelUpload(documentId: String) {
        uploadJobs.remove(documentId)?.cancel()
        retryParamsById.remove(documentId)
        removeUploadItem(documentId)
    }

    private fun upsertUploadItem(item: UploadItemUiState) {
        val updated = if (uploads.any { it.documentId == item.documentId }) {
            uploads.map { if (it.documentId == item.documentId) item else it }
        } else {
            listOf(item) + uploads
        }
        uploads = updated
        updateUiStateCopy(uploads = updated)
    }

    private fun removeUploadItem(documentId: String) {
        val updated = uploads.filterNot { it.documentId == documentId }
        uploads = updated
        updateUiStateCopy(uploads = updated)
    }

    private fun performRename(documentId: String, newFileName: String) {
        scope.launch {
            renameDocumentUseCase(documentId, newFileName)
                .onSuccess { renamed ->
                    _effects.tryEmit(
                        DocumentLibraryEffect.ShowSnackbar("Đã đổi tên thành ${renamed.fileName}")
                    )
                }
                .onFailure { error ->
                    _effects.tryEmit(
                        DocumentLibraryEffect.ShowSnackbar(mapErrorMessage(error))
                    )
                }
        }
    }

    private fun performDelete(documentId: String) {
        scope.launch {
            deleteDocumentUseCase(documentId)
                .onSuccess {
                    _effects.tryEmit(DocumentLibraryEffect.ShowSnackbar("Đã xóa tài liệu"))
                }
                .onFailure { error ->
                    _effects.tryEmit(
                        DocumentLibraryEffect.ShowSnackbar(
                            message = mapErrorMessage(error),
                            actionLabel = "Thử lại",
                            retryDeleteDocumentId = documentId,
                        )
                    )
                }
        }
    }

    private fun emitLoadingState() {
        _uiState.value = DocumentLibraryUiState.Loading(
            courseId = courseId,
            courseTitle = courseTitle,
            searchQuery = rawSearchQuery.value,
            selectedFilter = selectedFilter,
            selectedSort = selectedSort,
            showMockBanner = showMockBanner,
            uploads = uploads,
            pendingRenameDoc = pendingRenameDoc,
            pendingDeleteDoc = pendingDeleteDoc,
        )
    }

    private fun emitErrorState(error: Throwable) {
        val learningException = error as? LearningException
        _uiState.value = DocumentLibraryUiState.Error(
            courseId = courseId,
            courseTitle = courseTitle,
            searchQuery = rawSearchQuery.value,
            selectedFilter = selectedFilter,
            selectedSort = selectedSort,
            showMockBanner = showMockBanner,
            uploads = uploads,
            pendingRenameDoc = pendingRenameDoc,
            pendingDeleteDoc = pendingDeleteDoc,
            errorCode = learningException?.code,
            message = mapErrorMessage(error),
        )
    }

    private fun recomputeUiStateIfLoaded() {
        val docs = loadedDocuments ?: return
        if (docs.isEmpty()) {
            _uiState.value = DocumentLibraryUiState.Empty(
                courseId = courseId,
                courseTitle = courseTitle,
                searchQuery = rawSearchQuery.value,
                selectedFilter = selectedFilter,
                selectedSort = selectedSort,
                showMockBanner = showMockBanner,
                uploads = uploads,
                pendingRenameDoc = pendingRenameDoc,
                pendingDeleteDoc = pendingDeleteDoc,
                reason = DocumentLibraryEmptyReason.NO_DOCUMENTS,
            )
            return
        }

        val filtered = filterAndSortDocuments(
            documents = docs,
            query = appliedSearchQuery,
            filter = selectedFilter,
            sort = selectedSort,
        )
        if (filtered.isEmpty()) {
            _uiState.value = DocumentLibraryUiState.Empty(
                courseId = courseId,
                courseTitle = courseTitle,
                searchQuery = rawSearchQuery.value,
                selectedFilter = selectedFilter,
                selectedSort = selectedSort,
                showMockBanner = showMockBanner,
                uploads = uploads,
                pendingRenameDoc = pendingRenameDoc,
                pendingDeleteDoc = pendingDeleteDoc,
                reason = DocumentLibraryEmptyReason.NO_FILTERED_RESULTS,
            )
        } else {
            _uiState.value = DocumentLibraryUiState.Success(
                courseId = courseId,
                courseTitle = courseTitle,
                searchQuery = rawSearchQuery.value,
                selectedFilter = selectedFilter,
                selectedSort = selectedSort,
                showMockBanner = showMockBanner,
                uploads = uploads,
                pendingRenameDoc = pendingRenameDoc,
                pendingDeleteDoc = pendingDeleteDoc,
                documents = filtered,
            )
        }
    }

    private fun updateUiStateCopy(
        searchQuery: String = rawSearchQuery.value,
        selectedFilter: DocumentFilter = this.selectedFilter,
        selectedSort: DocumentSort = this.selectedSort,
        uploads: List<UploadItemUiState> = this.uploads,
        pendingRenameDoc: DocumentItem? = this.pendingRenameDoc,
        pendingDeleteDoc: DocumentItem? = this.pendingDeleteDoc,
    ) {
        _uiState.value = when (val current = _uiState.value) {
            is DocumentLibraryUiState.Loading -> current.copy(
                searchQuery = searchQuery,
                selectedFilter = selectedFilter,
                selectedSort = selectedSort,
                uploads = uploads,
                pendingRenameDoc = pendingRenameDoc,
                pendingDeleteDoc = pendingDeleteDoc,
            )

            is DocumentLibraryUiState.Success -> current.copy(
                searchQuery = searchQuery,
                selectedFilter = selectedFilter,
                selectedSort = selectedSort,
                uploads = uploads,
                pendingRenameDoc = pendingRenameDoc,
                pendingDeleteDoc = pendingDeleteDoc,
            )

            is DocumentLibraryUiState.Empty -> current.copy(
                searchQuery = searchQuery,
                selectedFilter = selectedFilter,
                selectedSort = selectedSort,
                uploads = uploads,
                pendingRenameDoc = pendingRenameDoc,
                pendingDeleteDoc = pendingDeleteDoc,
            )

            is DocumentLibraryUiState.Error -> current.copy(
                searchQuery = searchQuery,
                selectedFilter = selectedFilter,
                selectedSort = selectedSort,
                uploads = uploads,
                pendingRenameDoc = pendingRenameDoc,
                pendingDeleteDoc = pendingDeleteDoc,
            )
        }
    }

    private fun mapErrorMessage(error: Throwable): String {
        val learningException = error as? LearningException
        return when (learningException?.code) {
            LearningErrorCode.UNAUTHENTICATED -> "Vui lòng đăng nhập lại để truy cập tài liệu."
            LearningErrorCode.PERMISSION_DENIED -> "Bạn không có quyền truy cập tài liệu này."
            LearningErrorCode.INVALID_ARGUMENT -> learningException.message
            LearningErrorCode.NOT_FOUND -> "Không tìm thấy tài liệu."
            LearningErrorCode.RESOURCE_EXHAUSTED -> "Hệ thống đang quá tải. Vui lòng thử lại sau."
            LearningErrorCode.UNAVAILABLE -> "Không thể kết nối dữ liệu tài liệu. Vui lòng thử lại."
            null -> error.message?.takeIf { it.isNotBlank() }
                ?: "Đã có lỗi xảy ra. Vui lòng thử lại."
        }
    }

    companion object {
        const val DEFAULT_SEARCH_DEBOUNCE_MS: Long = 250L
    }
}
