package vn.hcmus.uniflow.feature.learning.domain.usecase

import vn.hcmus.uniflow.feature.learning.domain.model.NoteFilter
import vn.hcmus.uniflow.feature.learning.domain.model.NoteItem

fun filterNotes(
    notes: List<NoteItem>,
    query: String,
    filter: NoteFilter,
): List<NoteItem> {
    return notes.asSequence()
        .filter { !it.pendingDelete }
        .filter { note ->
            when (filter) {
                NoteFilter.All -> true
                NoteFilter.Unlinked -> note.documentId.isNullOrBlank()
                is NoteFilter.ByDocument -> note.documentId == filter.documentId
            }
        }
        .filter { note -> matchesVietnameseQuery(query, note.title, note.content) }
        .sortedWith(
            compareByDescending<NoteItem> { it.updatedAt }
                .thenBy { it.noteId }
        )
        .toList()
}
