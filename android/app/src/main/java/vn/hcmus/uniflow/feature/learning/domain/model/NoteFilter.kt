package vn.hcmus.uniflow.feature.learning.domain.model

sealed interface NoteFilter {
    data object All : NoteFilter

    data object Unlinked : NoteFilter

    data class ByDocument(val documentId: String) : NoteFilter
}
