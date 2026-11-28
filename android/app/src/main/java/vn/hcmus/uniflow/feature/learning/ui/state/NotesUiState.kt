package vn.hcmus.uniflow.feature.learning.ui.state

import vn.hcmus.uniflow.feature.learning.domain.model.DocumentItem
import vn.hcmus.uniflow.feature.learning.domain.model.LearningErrorCode
import vn.hcmus.uniflow.feature.learning.domain.model.NoteFilter
import vn.hcmus.uniflow.feature.learning.domain.model.NoteItem

enum class NotesEmptyReason {
    NO_NOTES,
    NO_FILTERED_RESULTS,
}

sealed interface NotesUiState {
    val courseId: String
    val courseTitle: String
    val searchQuery: String
    val selectedFilter: NoteFilter
    val showMockBanner: Boolean
    val isOffline: Boolean
    val pendingSyncCount: Int
    val pendingDeleteNote: NoteItem?

    data class Loading(
        override val courseId: String,
        override val courseTitle: String,
        override val searchQuery: String = "",
        override val selectedFilter: NoteFilter = NoteFilter.All,
        override val showMockBanner: Boolean = false,
        override val isOffline: Boolean = false,
        override val pendingSyncCount: Int = 0,
        override val pendingDeleteNote: NoteItem? = null,
    ) : NotesUiState

    data class Success(
        override val courseId: String,
        override val courseTitle: String,
        override val searchQuery: String,
        override val selectedFilter: NoteFilter,
        override val showMockBanner: Boolean,
        override val isOffline: Boolean,
        override val pendingSyncCount: Int,
        override val pendingDeleteNote: NoteItem? = null,
        val notes: List<NoteItem>,
        val readyDocuments: List<DocumentItem>,
        val documentTitlesById: Map<String, String>,
    ) : NotesUiState

    data class Empty(
        override val courseId: String,
        override val courseTitle: String,
        override val searchQuery: String,
        override val selectedFilter: NoteFilter,
        override val showMockBanner: Boolean,
        override val isOffline: Boolean,
        override val pendingSyncCount: Int,
        override val pendingDeleteNote: NoteItem? = null,
        val readyDocuments: List<DocumentItem>,
        val reason: NotesEmptyReason,
    ) : NotesUiState

    data class Error(
        override val courseId: String,
        override val courseTitle: String,
        override val searchQuery: String,
        override val selectedFilter: NoteFilter,
        override val showMockBanner: Boolean,
        override val isOffline: Boolean,
        override val pendingSyncCount: Int,
        override val pendingDeleteNote: NoteItem? = null,
        val errorCode: LearningErrorCode?,
        val message: String,
    ) : NotesUiState
}
