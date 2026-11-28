package vn.hcmus.uniflow.feature.learning.ui.state

import vn.hcmus.uniflow.feature.learning.domain.model.NoteFilter
import vn.hcmus.uniflow.feature.learning.domain.model.NoteItem

sealed interface NotesUiEvent {
    data class SearchQueryChanged(val query: String) : NotesUiEvent

    data object ClearSearchAndFilter : NotesUiEvent

    data class FilterSelected(val filter: NoteFilter) : NotesUiEvent

    data object RetryLoad : NotesUiEvent

    data object SyncNow : NotesUiEvent

    data object CreateNoteClicked : NotesUiEvent

    data class NoteClicked(val noteId: String) : NotesUiEvent

    data class DocumentChipClicked(val documentId: String) : NotesUiEvent

    data class RequestDelete(val note: NoteItem) : NotesUiEvent

    data class ConfirmDelete(val noteId: String) : NotesUiEvent

    data object DismissDeleteDialog : NotesUiEvent
}

sealed interface NotesEffect {
    data class NavigateToNoteEditor(val noteId: String) : NotesEffect

    data class NavigateToDocumentViewer(val documentId: String) : NotesEffect

    data class ShowSnackbar(val message: String) : NotesEffect
}
