package vn.hcmus.uniflow.feature.learning.ui.state

import vn.hcmus.uniflow.feature.learning.domain.model.DocumentItem
import vn.hcmus.uniflow.feature.learning.domain.model.SyncState
import vn.hcmus.uniflow.feature.learning.domain.model.TextSelectionRange

sealed interface NoteEditorUiState {
    val courseId: String
    val courseTitle: String
    val isNewNote: Boolean
    val showMockBanner: Boolean

    data class Loading(
        override val courseId: String,
        override val courseTitle: String,
        override val isNewNote: Boolean,
        override val showMockBanner: Boolean,
    ) : NoteEditorUiState

    data class Editing(
        override val courseId: String,
        override val courseTitle: String,
        override val isNewNote: Boolean,
        override val showMockBanner: Boolean,
        val noteId: String,
        val title: String,
        val content: String,
        val selection: TextSelectionRange,
        val documentId: String?,
        val linkedDocumentName: String?,
        val isLinkedDocumentAvailable: Boolean,
        val availableDocuments: List<DocumentItem>,
        val isPreviewMode: Boolean = false,
        val isSaving: Boolean = false,
        val inlineError: String? = null,
        val isDirty: Boolean = false,
        val showUnsavedDialog: Boolean = false,
        val showDocumentPicker: Boolean = false,
        val syncState: SyncState = SyncState.CONFIRMED,
        val isOffline: Boolean = false,
    ) : NoteEditorUiState

    data class Error(
        override val courseId: String,
        override val courseTitle: String,
        override val isNewNote: Boolean,
        override val showMockBanner: Boolean,
        val message: String,
    ) : NoteEditorUiState
}
