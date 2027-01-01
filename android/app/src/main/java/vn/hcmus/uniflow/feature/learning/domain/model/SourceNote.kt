package vn.hcmus.uniflow.feature.learning.domain.model

data class NoteSource(val documentId: String, val versionId: String, val pageNumber: Int)

data class SourceNote(val id: String, val title: String, val body: String, val source: NoteSource)
