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
import kotlinx.coroutines.launch
import vn.hcmus.uniflow.feature.learning.data.datasource.local.mock.MockSeed
import vn.hcmus.uniflow.feature.learning.domain.model.DocumentItem
import vn.hcmus.uniflow.feature.learning.domain.model.LearningErrorCode
import vn.hcmus.uniflow.feature.learning.domain.model.LearningException
import vn.hcmus.uniflow.feature.learning.domain.model.NoteFilter
import vn.hcmus.uniflow.feature.learning.domain.model.NoteItem
import vn.hcmus.uniflow.feature.learning.domain.usecase.DeleteNoteUseCase
import vn.hcmus.uniflow.feature.learning.domain.usecase.ObserveDocumentsUseCase
import vn.hcmus.uniflow.feature.learning.domain.usecase.ObserveNotesUseCase
import vn.hcmus.uniflow.feature.learning.domain.usecase.SyncPendingNotesUseCase
import vn.hcmus.uniflow.feature.learning.domain.usecase.filterNotes
import vn.hcmus.uniflow.feature.learning.ui.state.NotesEffect
import vn.hcmus.uniflow.feature.learning.ui.state.NotesEmptyReason
import vn.hcmus.uniflow.feature.learning.ui.state.NotesUiEvent
import vn.hcmus.uniflow.feature.learning.ui.state.NotesUiState

class NotesViewModel(
    private val courseId: String,
    private val observeNotesUseCase: ObserveNotesUseCase,
    private val observeDocumentsUseCase: ObserveDocumentsUseCase,
    private val deleteNoteUseCase: DeleteNoteUseCase,
    private val syncPendingNotesUseCase: SyncPendingNotesUseCase,
    private val courseTitle: String = MockSeed.findCourseById(courseId)?.let {
        "${it.code} · ${it.title}"
    } ?: "Ghi chú môn học",
    private val isOfflineProvider: () -> Boolean = { false },
    private val showMockBanner: Boolean = false,
    private val searchDebounceMs: Long = DEFAULT_SEARCH_DEBOUNCE_MS,
    externalScope: CoroutineScope? = null,
) : ViewModel() {

    private val scope: CoroutineScope = externalScope ?: viewModelScope

    private val rawSearchQuery = MutableStateFlow("")
    private var appliedSearchQuery: String = ""
    private var selectedFilter: NoteFilter = NoteFilter.All
    private var loadedNotes: List<NoteItem>? = null
    private var readyDocuments: List<DocumentItem> = emptyList()
    private var pendingSyncCount: Int = 0
    private var pendingDeleteNote: NoteItem? = null
    private var lastError: Throwable? = null
    private var observeNotesJob: Job? = null
    private var observeDocsJob: Job? = null
    private var observePendingJob: Job? = null

    private val _uiState = MutableStateFlow<NotesUiState>(
        NotesUiState.Loading(
            courseId = courseId,
            courseTitle = courseTitle,
            showMockBanner = showMockBanner,
            isOffline = isOfflineProvider(),
        )
    )
    val uiState: StateFlow<NotesUiState> = _uiState.asStateFlow()

    private val _effects = MutableSharedFlow<NotesEffect>(extraBufferCapacity = 32)
    val effects: SharedFlow<NotesEffect> = _effects.asSharedFlow()

    init {
        observeSearchDebounce()
        startObserving()
    }

    fun onEvent(event: NotesUiEvent) {
        when (event) {
            is NotesUiEvent.SearchQueryChanged -> {
                updateUiStateCopy(searchQuery = event.query)
                rawSearchQuery.value = event.query
            }

            NotesUiEvent.ClearSearchAndFilter -> {
                selectedFilter = NoteFilter.All
                appliedSearchQuery = ""
                updateUiStateCopy(searchQuery = "", selectedFilter = NoteFilter.All)
                rawSearchQuery.value = ""
                recomputeUiStateIfLoaded()
            }

            is NotesUiEvent.FilterSelected -> {
                selectedFilter = event.filter
                updateUiStateCopy(selectedFilter = event.filter)
                recomputeUiStateIfLoaded()
            }

            NotesUiEvent.RetryLoad -> {
                loadedNotes = null
                lastError = null
                startObserving()
            }

            NotesUiEvent.SyncNow -> performSync()

            NotesUiEvent.CreateNoteClicked -> {
                _effects.tryEmit(NotesEffect.NavigateToNoteEditor(NEW_NOTE_ID))
            }

            is NotesUiEvent.NoteClicked -> {
                _effects.tryEmit(NotesEffect.NavigateToNoteEditor(event.noteId))
            }

            is NotesUiEvent.DocumentChipClicked -> {
                _effects.tryEmit(NotesEffect.NavigateToDocumentViewer(event.documentId))
            }

            is NotesUiEvent.RequestDelete -> {
                pendingDeleteNote = event.note
                updateUiStateCopy(pendingDeleteNote = event.note)
            }

            is NotesUiEvent.ConfirmDelete -> {
                pendingDeleteNote = null
                updateUiStateCopy(pendingDeleteNote = null)
                performDelete(event.noteId)
            }

            NotesUiEvent.DismissDeleteDialog -> {
                pendingDeleteNote = null
                updateUiStateCopy(pendingDeleteNote = null)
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

    private fun startObserving() {
        observeNotesJob?.cancel()
        observeDocsJob?.cancel()
        observePendingJob?.cancel()

        emitLoadingState()

        observeDocsJob = scope.launch {
            observeDocumentsUseCase(courseId).collect { result ->
                readyDocuments = result.getOrDefault(emptyList())
                recomputeUiStateIfLoaded()
            }
        }

        observePendingJob = scope.launch {
            observeNotesUseCase.observePendingCount(courseId).collect { result ->
                pendingSyncCount = result.getOrDefault(0)
                updateUiStateCopy(
                    isOffline = isOfflineProvider(),
                    pendingSyncCount = pendingSyncCount,
                )
            }
        }

        observeNotesJob = scope.launch {
            observeNotesUseCase(courseId).collect { result ->
                val notes = result.getOrElse { error ->
                    loadedNotes = null
                    lastError = error
                    emitErrorState(error)
                    return@collect
                }
                lastError = null
                loadedNotes = notes
                recomputeUiStateIfLoaded()
            }
        }
    }

    private fun performDelete(noteId: String) {
        scope.launch {
            deleteNoteUseCase(noteId)
                .onSuccess {
                    val message = if (isOfflineProvider()) {
                        "Đã xóa cục bộ (chờ đồng bộ)"
                    } else {
                        "Đã xóa ghi chú"
                    }
                    _effects.tryEmit(NotesEffect.ShowSnackbar(message))
                }
                .onFailure { error ->
                    _effects.tryEmit(NotesEffect.ShowSnackbar(mapErrorMessage(error)))
                }
        }
    }

    private fun performSync() {
        scope.launch {
            syncPendingNotesUseCase()
                .onSuccess { count ->
                    updateUiStateCopy(
                        isOffline = isOfflineProvider(),
                        pendingSyncCount = pendingSyncCount,
                    )
                    val msg = if (count > 0) {
                        "Đã đồng bộ $count thay đổi"
                    } else {
                        "Mọi ghi chú đã được đồng bộ"
                    }
                    _effects.tryEmit(NotesEffect.ShowSnackbar(msg))
                }
                .onFailure { error ->
                    updateUiStateCopy(isOffline = isOfflineProvider())
                    _effects.tryEmit(NotesEffect.ShowSnackbar(mapErrorMessage(error)))
                }
        }
    }

    private fun emitLoadingState() {
        _uiState.value = NotesUiState.Loading(
            courseId = courseId,
            courseTitle = courseTitle,
            searchQuery = rawSearchQuery.value,
            selectedFilter = selectedFilter,
            showMockBanner = showMockBanner,
            isOffline = isOfflineProvider(),
            pendingSyncCount = pendingSyncCount,
            pendingDeleteNote = pendingDeleteNote,
        )
    }

    private fun emitErrorState(error: Throwable) {
        val learningError = error as? LearningException
        _uiState.value = NotesUiState.Error(
            courseId = courseId,
            courseTitle = courseTitle,
            searchQuery = rawSearchQuery.value,
            selectedFilter = selectedFilter,
            showMockBanner = showMockBanner,
            isOffline = isOfflineProvider(),
            pendingSyncCount = pendingSyncCount,
            pendingDeleteNote = pendingDeleteNote,
            errorCode = learningError?.code,
            message = mapErrorMessage(error),
        )
    }

    private fun recomputeUiStateIfLoaded() {
        val notes = loadedNotes ?: return
        val offline = isOfflineProvider()
        if (notes.isEmpty()) {
            _uiState.value = NotesUiState.Empty(
                courseId = courseId,
                courseTitle = courseTitle,
                searchQuery = rawSearchQuery.value,
                selectedFilter = selectedFilter,
                showMockBanner = showMockBanner,
                isOffline = offline,
                pendingSyncCount = pendingSyncCount,
                pendingDeleteNote = pendingDeleteNote,
                readyDocuments = readyDocuments,
                reason = NotesEmptyReason.NO_NOTES,
            )
            return
        }

        val filtered = filterNotes(notes, appliedSearchQuery, selectedFilter)
        if (filtered.isEmpty()) {
            _uiState.value = NotesUiState.Empty(
                courseId = courseId,
                courseTitle = courseTitle,
                searchQuery = rawSearchQuery.value,
                selectedFilter = selectedFilter,
                showMockBanner = showMockBanner,
                isOffline = offline,
                pendingSyncCount = pendingSyncCount,
                pendingDeleteNote = pendingDeleteNote,
                readyDocuments = readyDocuments,
                reason = NotesEmptyReason.NO_FILTERED_RESULTS,
            )
        } else {
            _uiState.value = NotesUiState.Success(
                courseId = courseId,
                courseTitle = courseTitle,
                searchQuery = rawSearchQuery.value,
                selectedFilter = selectedFilter,
                showMockBanner = showMockBanner,
                isOffline = offline,
                pendingSyncCount = pendingSyncCount,
                pendingDeleteNote = pendingDeleteNote,
                notes = filtered,
                readyDocuments = readyDocuments,
                documentTitlesById = readyDocuments.associate { it.documentId to it.fileName },
            )
        }
    }

    private fun updateUiStateCopy(
        searchQuery: String = rawSearchQuery.value,
        selectedFilter: NoteFilter = this.selectedFilter,
        isOffline: Boolean = isOfflineProvider(),
        pendingSyncCount: Int = this.pendingSyncCount,
        pendingDeleteNote: NoteItem? = this.pendingDeleteNote,
    ) {
        _uiState.value = when (val current = _uiState.value) {
            is NotesUiState.Loading -> current.copy(
                searchQuery = searchQuery,
                selectedFilter = selectedFilter,
                isOffline = isOffline,
                pendingSyncCount = pendingSyncCount,
                pendingDeleteNote = pendingDeleteNote,
            )

            is NotesUiState.Success -> current.copy(
                searchQuery = searchQuery,
                selectedFilter = selectedFilter,
                isOffline = isOffline,
                pendingSyncCount = pendingSyncCount,
                pendingDeleteNote = pendingDeleteNote,
            )

            is NotesUiState.Empty -> current.copy(
                searchQuery = searchQuery,
                selectedFilter = selectedFilter,
                isOffline = isOffline,
                pendingSyncCount = pendingSyncCount,
                pendingDeleteNote = pendingDeleteNote,
            )

            is NotesUiState.Error -> current.copy(
                searchQuery = searchQuery,
                selectedFilter = selectedFilter,
                isOffline = isOffline,
                pendingSyncCount = pendingSyncCount,
                pendingDeleteNote = pendingDeleteNote,
            )
        }
    }

    private fun mapErrorMessage(error: Throwable): String {
        val learningError = error as? LearningException
        return when (learningError?.code) {
            LearningErrorCode.UNAUTHENTICATED -> "Vui lòng đăng nhập lại để xem ghi chú."
            LearningErrorCode.PERMISSION_DENIED -> "Bạn không có quyền truy cập ghi chú này."
            LearningErrorCode.INVALID_ARGUMENT -> learningError.message
            LearningErrorCode.NOT_FOUND -> "Không tìm thấy ghi chú."
            LearningErrorCode.RESOURCE_EXHAUSTED -> "Hệ thống đang quá tải. Vui lòng thử lại sau."
            LearningErrorCode.UNAVAILABLE -> learningError.message
            null -> error.message?.takeIf { it.isNotBlank() }
                ?: "Đã có lỗi xảy ra. Vui lòng thử lại."
        }
    }

    companion object {
        const val NEW_NOTE_ID: String = "new"
        const val DEFAULT_SEARCH_DEBOUNCE_MS: Long = 250L
    }
}
