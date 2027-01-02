package vn.hcmus.uniflow.feature.learning.domain.model

data class NoteSource(val documentId: String, val versionId: String, val pageNumber: Int)

enum class NoteSourceStatus {
    CHECKING, CURRENT, NEWER_VERSION, DELETING, DELETED, UNKNOWN,
}

data class SourceNote(
    val id: String,
    val title: String,
    val body: String,
    val source: NoteSource,
    val sourceStatus: NoteSourceStatus = NoteSourceStatus.CHECKING,
)

/** Source status is advisory; opening a source still checks the pinned version via File API. */
internal fun resolveNoteSourceStatus(
    pinnedVersionId: String,
    documentStatus: String?,
    currentVersionId: String?,
): NoteSourceStatus {
    if (documentStatus == "DELETED") return NoteSourceStatus.DELETED
    if (documentStatus == "DELETING") return NoteSourceStatus.DELETING
    if (documentStatus != "READY") return NoteSourceStatus.UNKNOWN
    fun versionNumber(value: String?): Long? =
        value?.takeIf { it.matches(Regex("v[1-9][0-9]*")) }?.drop(1)?.toLongOrNull()
    val pinned = versionNumber(pinnedVersionId) ?: return NoteSourceStatus.UNKNOWN
    val current = versionNumber(currentVersionId) ?: return NoteSourceStatus.UNKNOWN
    return when {
        current > pinned -> NoteSourceStatus.NEWER_VERSION
        current == pinned -> NoteSourceStatus.CURRENT
        else -> NoteSourceStatus.UNKNOWN
    }
}
