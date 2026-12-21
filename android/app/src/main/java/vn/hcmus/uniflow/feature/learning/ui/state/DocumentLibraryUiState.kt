package vn.hcmus.uniflow.feature.learning.ui.state

import vn.hcmus.uniflow.feature.learning.domain.model.DocumentFilter
import vn.hcmus.uniflow.feature.learning.domain.model.DocumentItem
import vn.hcmus.uniflow.feature.learning.domain.model.DocumentSort
import vn.hcmus.uniflow.feature.learning.domain.model.LearningErrorCode

enum class DocumentLibraryEmptyReason {
    NO_DOCUMENTS,
    NO_FILTERED_RESULTS,
}

sealed interface DocumentLibraryUiState {
    val courseId: String
    val courseTitle: String
    val searchQuery: String
    val selectedFilter: DocumentFilter
    val selectedSort: DocumentSort
    val showMockBanner: Boolean
    val uploads: List<UploadItemUiState>
    val pendingRenameDoc: DocumentItem?
    val pendingDeleteDoc: DocumentItem?

    data class Loading(
        override val courseId: String,
        override val courseTitle: String,
        override val searchQuery: String = "",
        override val selectedFilter: DocumentFilter = DocumentFilter.ALL,
        override val selectedSort: DocumentSort = DocumentSort.NEWEST,
        override val showMockBanner: Boolean = false,
        override val uploads: List<UploadItemUiState> = emptyList(),
        override val pendingRenameDoc: DocumentItem? = null,
        override val pendingDeleteDoc: DocumentItem? = null,
    ) : DocumentLibraryUiState

    data class Success(
        override val courseId: String,
        override val courseTitle: String,
        override val searchQuery: String,
        override val selectedFilter: DocumentFilter,
        override val selectedSort: DocumentSort,
        override val showMockBanner: Boolean,
        override val uploads: List<UploadItemUiState>,
        override val pendingRenameDoc: DocumentItem? = null,
        override val pendingDeleteDoc: DocumentItem? = null,
        val documents: List<DocumentItem>,
    ) : DocumentLibraryUiState

    data class Empty(
        override val courseId: String,
        override val courseTitle: String,
        override val searchQuery: String,
        override val selectedFilter: DocumentFilter,
        override val selectedSort: DocumentSort,
        override val showMockBanner: Boolean,
        override val uploads: List<UploadItemUiState>,
        override val pendingRenameDoc: DocumentItem? = null,
        override val pendingDeleteDoc: DocumentItem? = null,
        val reason: DocumentLibraryEmptyReason,
    ) : DocumentLibraryUiState

    data class Error(
        override val courseId: String,
        override val courseTitle: String,
        override val searchQuery: String,
        override val selectedFilter: DocumentFilter,
        override val selectedSort: DocumentSort,
        override val showMockBanner: Boolean,
        override val uploads: List<UploadItemUiState>,
        override val pendingRenameDoc: DocumentItem? = null,
        override val pendingDeleteDoc: DocumentItem? = null,
        val errorCode: LearningErrorCode?,
        val message: String,
    ) : DocumentLibraryUiState
}
