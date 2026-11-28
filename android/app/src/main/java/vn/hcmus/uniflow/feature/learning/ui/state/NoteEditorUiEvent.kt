package vn.hcmus.uniflow.feature.learning.ui.state

import vn.hcmus.uniflow.feature.learning.domain.model.MarkdownFormat

sealed interface NoteEditorUiEvent {
    data class TitleChanged(val title: String) : NoteEditorUiEvent

    data class ContentChanged(
        val content: String,
        val selectionStart: Int,
        val selectionEnd: Int,
    ) : NoteEditorUiEvent

    data class FormatClicked(
        val format: MarkdownFormat,
        val selectionStart: Int,
        val selectionEnd: Int,
    ) : NoteEditorUiEvent

    data class TogglePreview(val preview: Boolean) : NoteEditorUiEvent

    data object OpenDocumentPicker : NoteEditorUiEvent

    data object DismissDocumentPicker : NoteEditorUiEvent

    data class SelectLinkedDocument(val documentId: String?) : NoteEditorUiEvent

    data object LinkedDocumentClicked : NoteEditorUiEvent

    data object SaveClicked : NoteEditorUiEvent

    data object AttemptNavigateBack : NoteEditorUiEvent

    data object SaveAndNavigateBack : NoteEditorUiEvent

    data object DiscardAndNavigateBack : NoteEditorUiEvent

    data object DismissUnsavedDialog : NoteEditorUiEvent

    data object RetryLoad : NoteEditorUiEvent
}

sealed interface NoteEditorEffect {
    data object NavigateBack : NoteEditorEffect

    data class NavigateToDocumentViewer(val documentId: String) : NoteEditorEffect

    data class ShowSnackbar(val message: String) : NoteEditorEffect
}
