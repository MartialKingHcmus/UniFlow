package vn.hcmus.uniflow.feature.learning.ui.state

import java.io.InputStream
import vn.hcmus.uniflow.feature.learning.domain.model.DocumentFilter
import vn.hcmus.uniflow.feature.learning.domain.model.DocumentItem
import vn.hcmus.uniflow.feature.learning.domain.model.DocumentSort

data class SelectedUploadInput(
    val fileName: String,
    val mimeType: String,
    val sizeBytes: Long,
    val headBytes: ByteArray? = null,
    val openInputStream: () -> InputStream?,
)

sealed interface DocumentLibraryUiEvent {
    data class SearchQueryChanged(val query: String) : DocumentLibraryUiEvent

    data object ClearSearchAndFilter : DocumentLibraryUiEvent

    data class FilterSelected(val filter: DocumentFilter) : DocumentLibraryUiEvent

    data class SortSelected(val sort: DocumentSort) : DocumentLibraryUiEvent

    data object RetryLoad : DocumentLibraryUiEvent

    data class UploadSelected(val input: SelectedUploadInput) : DocumentLibraryUiEvent

    data class CancelUpload(val documentId: String) : DocumentLibraryUiEvent

    data class RetryUpload(val documentId: String) : DocumentLibraryUiEvent

    data class DismissFailedUpload(val documentId: String) : DocumentLibraryUiEvent

    data class RequestRename(val document: DocumentItem) : DocumentLibraryUiEvent

    data class ConfirmRename(val documentId: String, val newFileName: String) : DocumentLibraryUiEvent

    data object DismissRenameDialog : DocumentLibraryUiEvent

    data class RequestDelete(val document: DocumentItem) : DocumentLibraryUiEvent

    data class ConfirmDelete(val documentId: String) : DocumentLibraryUiEvent

    data object DismissDeleteDialog : DocumentLibraryUiEvent

    data class RetryDelete(val documentId: String) : DocumentLibraryUiEvent

    data class DocumentClicked(val documentId: String) : DocumentLibraryUiEvent
}

sealed interface DocumentLibraryEffect {
    data class NavigateToDocumentViewer(val documentId: String) : DocumentLibraryEffect

    data class ShowSnackbar(
        val message: String,
        val actionLabel: String? = null,
        val retryDeleteDocumentId: String? = null,
    ) : DocumentLibraryEffect
}
