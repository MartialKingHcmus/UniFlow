package vn.hcmus.uniflow.feature.learning.ui.viewmodel

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import java.util.UUID
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import vn.hcmus.uniflow.feature.learning.data.datasource.local.mock.MockSeed
import vn.hcmus.uniflow.feature.learning.data.datasource.local.mock.MockSession
import vn.hcmus.uniflow.feature.learning.domain.model.DocumentItem
import vn.hcmus.uniflow.feature.learning.domain.model.MarkdownFormat
import vn.hcmus.uniflow.feature.learning.domain.model.NoteDraft
import vn.hcmus.uniflow.feature.learning.domain.model.SyncState
import vn.hcmus.uniflow.feature.learning.domain.model.TextSelectionRange
import vn.hcmus.uniflow.feature.learning.domain.repository.LearningRepository
import vn.hcmus.uniflow.feature.learning.domain.usecase.ObserveDocumentsUseCase
import vn.hcmus.uniflow.feature.learning.domain.usecase.SaveNoteUseCase
import vn.hcmus.uniflow.feature.learning.domain.usecase.applyMarkdownFormat
import vn.hcmus.uniflow.feature.learning.ui.state.NoteEditorEffect
import vn.hcmus.uniflow.feature.learning.ui.state.NoteEditorUiEvent
import vn.hcmus.uniflow.feature.learning.ui.state.NoteEditorUiState

class NoteEditorViewModel(
    private val courseId: String,
    private val noteIdArg: String,
    private val initialDocumentId: String?,
    private val learningRepository: LearningRepository,
    private val observeDocumentsUseCase: ObserveDocumentsUseCase,
    private val saveNoteUseCase: SaveNoteUseCase,
    private val savedStateHandle: SavedStateHandle? = null,
    private val courseTitle: String = MockSeed.findCourseById(courseId)?.let {
        "${it.code} · ${it.title}"
    } ?: "Soạn ghi chú",
    private val isOfflineProvider: () -> Boolean = { false },
    private val showMockBanner: Boolean = false,
    private val ownerUidProvider: () -> String = { MockSession.currentUid },
    externalScope: CoroutineScope? = null,
) : ViewModel() {

    private val scope: CoroutineScope = externalScope ?: viewModelScope
    private val isNewNote: Boolean = noteIdArg == NotesViewModel.NEW_NOTE_ID || noteIdArg.isBlank()

    private val resolvedNoteId: String = savedStateHandle?.get<String>(KEY_NOTE_ID)
        ?: if (isNewNote) {
            "note_${UUID.randomUUID().toString().replace("-", "").take(12)}"
        } else {
            noteIdArg
        }

    private var baselineTitle: String = ""
    private var baselineContent: String = ""
    private var baselineDocumentId: String? = initialDocumentId?.takeIf { it.isNotBlank() }
    private var currentSyncState: SyncState = SyncState.CONFIRMED
    private var availableDocuments: List<DocumentItem> = emptyList()
    private var docsLoaded: Boolean = false
    private var loadJob: Job? = null
    private var docsJob: Job? = null

    private val _uiState = MutableStateFlow<NoteEditorUiState>(
        NoteEditorUiState.Loading(
            courseId = courseId,
            courseTitle = courseTitle,
            isNewNote = isNewNote,
            showMockBanner = showMockBanner,
        )
    )
    val uiState: StateFlow<NoteEditorUiState> = _uiState.asStateFlow()

    private val _effects = MutableSharedFlow<NoteEditorEffect>(extraBufferCapacity = 16)
    val effects: SharedFlow<NoteEditorEffect> = _effects.asSharedFlow()

    init {
        savedStateHandle?.set(KEY_NOTE_ID, resolvedNoteId)
        observeCourseDocuments()
        loadInitialNote()
    }

    fun onEvent(event: NoteEditorUiEvent) {
        when (event) {
            NoteEditorUiEvent.RetryLoad -> loadInitialNote()

            is NoteEditorUiEvent.TitleChanged -> {
                updateEditing { state ->
                    persistDraft(title = event.title, content = state.content, docId = state.documentId)
                    state.copy(
                        title = event.title,
                        inlineError = null,
                        isDirty = computeDirty(event.title, state.content, state.documentId),
                    )
                }
            }

            is NoteEditorUiEvent.ContentChanged -> {
                updateEditing { state ->
                    persistDraft(title = state.title, content = event.content, docId = state.documentId)
                    state.copy(
                        content = event.content,
                        selection = TextSelectionRange(event.selectionStart, event.selectionEnd),
                        inlineError = null,
                        isDirty = computeDirty(state.title, event.content, state.documentId),
                    )
                }
            }

            is NoteEditorUiEvent.FormatClicked -> {
                updateEditing { state ->
                    val formatted = applyMarkdownFormat(
                        text = state.content,
                        selection = TextSelectionRange(event.selectionStart, event.selectionEnd),
                        format = event.format,
                    )
                    persistDraft(title = state.title, content = formatted.text, docId = state.documentId)
                    state.copy(
                        content = formatted.text,
                        selection = formatted.selection,
                        inlineError = null,
                        isDirty = computeDirty(state.title, formatted.text, state.documentId),
                    )
                }
            }

            is NoteEditorUiEvent.TogglePreview -> {
                updateEditing { state ->
                    savedStateHandle?.set(KEY_PREVIEW_MODE, event.preview)
                    state.copy(isPreviewMode = event.preview)
                }
            }

            NoteEditorUiEvent.OpenDocumentPicker -> {
                updateEditing { it.copy(showDocumentPicker = true) }
            }

            NoteEditorUiEvent.DismissDocumentPicker -> {
                updateEditing { it.copy(showDocumentPicker = false) }
            }

            is NoteEditorUiEvent.SelectLinkedDocument -> {
                updateEditing { state ->
                    val cleanDocId = event.documentId?.takeIf { it.isNotBlank() }
                    persistDraft(title = state.title, content = state.content, docId = cleanDocId)
                    val (docName, available) = resolveLinkInfo(cleanDocId)
                    state.copy(
                        documentId = cleanDocId,
                        linkedDocumentName = docName,
                        isLinkedDocumentAvailable = available,
                        showDocumentPicker = false,
                        inlineError = null,
                        isDirty = computeDirty(state.title, state.content, cleanDocId),
                    )
                }
            }

            NoteEditorUiEvent.LinkedDocumentClicked -> {
                val editing = _uiState.value as? NoteEditorUiState.Editing ?: return
                val docId = editing.documentId ?: return
                if (editing.isLinkedDocumentAvailable) {
                    _effects.tryEmit(NoteEditorEffect.NavigateToDocumentViewer(docId))
                } else {
                    _effects.tryEmit(
                        NoteEditorEffect.ShowSnackbar("Tài liệu không còn khả dụng")
                    )
                }
            }

            NoteEditorUiEvent.SaveClicked -> performSave(navigateAfter = false)

            NoteEditorUiEvent.AttemptNavigateBack -> {
                val editing = _uiState.value as? NoteEditorUiState.Editing
                if (editing != null && editing.isDirty) {
                    _uiState.value = editing.copy(showUnsavedDialog = true)
                } else {
                    _effects.tryEmit(NoteEditorEffect.NavigateBack)
                }
            }

            NoteEditorUiEvent.SaveAndNavigateBack -> {
                updateEditing { it.copy(showUnsavedDialog = false) }
                performSave(navigateAfter = true)
            }

            NoteEditorUiEvent.DiscardAndNavigateBack -> {
                updateEditing { it.copy(showUnsavedDialog = false) }
                clearSavedDraft()
                _effects.tryEmit(NoteEditorEffect.NavigateBack)
            }

            NoteEditorUiEvent.DismissUnsavedDialog -> {
                updateEditing { it.copy(showUnsavedDialog = false) }
            }
        }
    }

    private fun observeCourseDocuments() {
        docsJob?.cancel()
        docsJob = scope.launch {
            observeDocumentsUseCase(courseId).collect { result ->
                availableDocuments = result.getOrDefault(emptyList())
                docsLoaded = true
                updateEditing { state ->
                    val (docName, available) = resolveLinkInfo(state.documentId)
                    state.copy(
                        availableDocuments = availableDocuments,
                        linkedDocumentName = docName,
                        isLinkedDocumentAvailable = available,
                    )
                }
            }
        }
    }

    private fun loadInitialNote() {
        loadJob?.cancel()
        _uiState.value = NoteEditorUiState.Loading(
            courseId = courseId,
            courseTitle = courseTitle,
            isNewNote = isNewNote,
            showMockBanner = showMockBanner,
        )

        loadJob = scope.launch {
            val hasRestoredDraft = savedStateHandle?.contains(KEY_CONTENT) == true ||
                savedStateHandle?.contains(KEY_TITLE) == true

            if (isNewNote) {
                val title = savedStateHandle?.get<String>(KEY_TITLE).orEmpty()
                val content = savedStateHandle?.get<String>(KEY_CONTENT).orEmpty()
                val docId = if (hasRestoredDraft) {
                    savedStateHandle?.get<String>(KEY_DOCUMENT_ID)?.takeIf { it.isNotBlank() }
                } else {
                    initialDocumentId?.takeIf { it.isNotBlank() }
                }
                val preview = savedStateHandle?.get<Boolean>(KEY_PREVIEW_MODE) ?: false
                baselineTitle = ""
                baselineContent = ""
                baselineDocumentId = initialDocumentId?.takeIf { it.isNotBlank() }
                val (docName, available) = resolveLinkInfo(docId)
                _uiState.value = NoteEditorUiState.Editing(
                    courseId = courseId,
                    courseTitle = courseTitle,
                    isNewNote = true,
                    showMockBanner = showMockBanner,
                    noteId = resolvedNoteId,
                    title = title,
                    content = content,
                    selection = TextSelectionRange(content.length, content.length),
                    documentId = docId,
                    linkedDocumentName = docName,
                    isLinkedDocumentAvailable = available,
                    availableDocuments = availableDocuments,
                    isPreviewMode = preview,
                    isDirty = computeDirty(title, content, docId),
                    syncState = SyncState.CONFIRMED,
                    isOffline = isOfflineProvider(),
                )
                return@launch
            }

            val loaded = learningRepository.getNote(noteIdArg).getOrElse { error ->
                _uiState.value = NoteEditorUiState.Error(
                    courseId = courseId,
                    courseTitle = courseTitle,
                    isNewNote = false,
                    showMockBanner = showMockBanner,
                    message = error.message ?: "Không thể tải ghi chú.",
                )
                return@launch
            }

            if (loaded.courseId != courseId) {
                _uiState.value = NoteEditorUiState.Error(
                    courseId = courseId,
                    courseTitle = courseTitle,
                    isNewNote = false,
                    showMockBanner = showMockBanner,
                    message = "Ghi chú không thuộc môn học hiện tại.",
                )
                return@launch
            }

            baselineTitle = loaded.title
            baselineContent = loaded.content
            baselineDocumentId = loaded.documentId
            currentSyncState = loaded.syncState

            val title = if (hasRestoredDraft) {
                savedStateHandle?.get<String>(KEY_TITLE) ?: loaded.title
            } else {
                loaded.title
            }
            val content = if (hasRestoredDraft) {
                savedStateHandle?.get<String>(KEY_CONTENT) ?: loaded.content
            } else {
                loaded.content
            }
            val docId = if (hasRestoredDraft) {
                savedStateHandle?.get<String>(KEY_DOCUMENT_ID)?.takeIf { it.isNotBlank() }
            } else {
                loaded.documentId
            }
            val preview = savedStateHandle?.get<Boolean>(KEY_PREVIEW_MODE) ?: false
            val (docName, available) = resolveLinkInfo(docId)

            _uiState.value = NoteEditorUiState.Editing(
                courseId = courseId,
                courseTitle = courseTitle,
                isNewNote = false,
                showMockBanner = showMockBanner,
                noteId = loaded.noteId,
                title = title,
                content = content,
                selection = TextSelectionRange(content.length, content.length),
                documentId = docId,
                linkedDocumentName = docName,
                isLinkedDocumentAvailable = available,
                availableDocuments = availableDocuments,
                isPreviewMode = preview,
                isDirty = computeDirty(title, content, docId),
                syncState = loaded.syncState,
                isOffline = isOfflineProvider(),
            )
        }
    }

    private fun performSave(navigateAfter: Boolean) {
        val current = _uiState.value as? NoteEditorUiState.Editing ?: return
        if (current.isSaving) return

        updateEditing { it.copy(isSaving = true, inlineError = null) }

        scope.launch {
            val result = saveNoteUseCase(
                draft = NoteDraft(
                    noteId = current.noteId,
                    courseId = courseId,
                    documentId = current.documentId,
                    title = current.title,
                    content = current.content,
                ),
                ownerUid = ownerUidProvider(),
            )

            result.onSuccess { saved ->
                baselineTitle = saved.title
                baselineContent = saved.content
                baselineDocumentId = saved.documentId
                currentSyncState = saved.syncState
                clearSavedDraft()

                updateEditing { state ->
                    state.copy(
                        title = saved.title,
                        content = saved.content,
                        documentId = saved.documentId,
                        isSaving = false,
                        inlineError = null,
                        isDirty = false,
                        syncState = saved.syncState,
                        isOffline = isOfflineProvider(),
                    )
                }

                val snackbarMsg = if (saved.syncState == SyncState.PENDING_SYNC) {
                    "Đã lưu cục bộ (chờ đồng bộ)"
                } else {
                    "Đã lưu ghi chú"
                }
                _effects.tryEmit(NoteEditorEffect.ShowSnackbar(snackbarMsg))
                if (navigateAfter) {
                    _effects.tryEmit(NoteEditorEffect.NavigateBack)
                }
            }.onFailure { error ->
                // Preserve title, content, and documentId intact so the user never loses a draft.
                updateEditing { state ->
                    state.copy(
                        isSaving = false,
                        inlineError = error.message ?: "Không thể lưu ghi chú. Vui lòng thử lại.",
                        isOffline = isOfflineProvider(),
                    )
                }
            }
        }
    }

    private fun resolveLinkInfo(documentId: String?): Pair<String?, Boolean> {
        if (documentId.isNullOrBlank()) return null to false
        val matched = availableDocuments.firstOrNull { it.documentId == documentId }
        return if (matched != null) {
            matched.fileName to true
        } else if (!docsLoaded) {
            "Đang kiểm tra tài liệu..." to true
        } else {
            "Tài liệu không còn khả dụng" to false
        }
    }

    private fun computeDirty(
        title: String,
        content: String,
        documentId: String?,
    ): Boolean {
        return title.trim() != baselineTitle.trim() ||
            content != baselineContent ||
            documentId != baselineDocumentId
    }

    private fun persistDraft(
        title: String,
        content: String,
        docId: String?,
    ) {
        savedStateHandle?.set(KEY_TITLE, title)
        savedStateHandle?.set(KEY_CONTENT, content)
        savedStateHandle?.set(KEY_DOCUMENT_ID, docId)
    }

    private fun clearSavedDraft() {
        savedStateHandle?.remove<String>(KEY_TITLE)
        savedStateHandle?.remove<String>(KEY_CONTENT)
        savedStateHandle?.remove<String>(KEY_DOCUMENT_ID)
        savedStateHandle?.remove<Boolean>(KEY_PREVIEW_MODE)
    }

    private inline fun updateEditing(
        transform: (NoteEditorUiState.Editing) -> NoteEditorUiState.Editing,
    ) {
        val current = _uiState.value as? NoteEditorUiState.Editing ?: return
        _uiState.value = transform(current)
    }

    companion object {
        private const val KEY_NOTE_ID = "editor_note_id"
        private const val KEY_TITLE = "editor_title"
        private const val KEY_CONTENT = "editor_content"
        private const val KEY_DOCUMENT_ID = "editor_doc_id"
        private const val KEY_PREVIEW_MODE = "editor_preview_mode"
    }
}
