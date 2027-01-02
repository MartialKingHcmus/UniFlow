package vn.hcmus.uniflow.feature.learning.domain.model

data class NoteSource(val documentId: String, val versionId: String, val pageNumber: Int)

enum class NoteSourceStatus {
    CHECKING, CURRENT, NEWER_VERSION, DELETING, DELETED, UNKNOWN,
}

/** Values match the existing owner-only Firestore Rules and V2 schema. */
enum class NoteUnderstanding {
    UNRESOLVED, REVIEW_NEEDED, CLARIFIED,
}

object SourceNoteLimits {
    const val TITLE = 120
    const val TOPIC = 120
    const val BODY = 20_000
}

data class SourceNoteDraft(
    val title: String,
    val body: String,
    val topic: String = "",
    val understanding: NoteUnderstanding = NoteUnderstanding.UNRESOLVED,
) {
    fun validated(): SourceNoteDraft {
        val draft = copy(title = title.trim(), body = body.trim(), topic = topic.trim())
        require(draft.title.length in 1..SourceNoteLimits.TITLE) { "Tiêu đề ghi chú không hợp lệ." }
        require(draft.body.length in 1..SourceNoteLimits.BODY) { "Nội dung ghi chú không hợp lệ." }
        require(draft.topic.length <= SourceNoteLimits.TOPIC) { "Chủ đề ghi chú quá dài." }
        return draft
    }
}

data class SourceNote(
    val id: String,
    val title: String,
    val body: String,
    val source: NoteSource,
    val sourceStatus: NoteSourceStatus = NoteSourceStatus.CHECKING,
    val topic: String = "",
    val understanding: NoteUnderstanding = NoteUnderstanding.UNRESOLVED,
    val version: Long = 1,
    val updatedAtMillis: Long = 0,
    val pendingSync: Boolean = false,
    val currentSourceVersionId: String? = null,
) {
    fun toDraft() = SourceNoteDraft(title, body, topic, understanding)
}

data class SourceNotesSnapshot(
    val notes: List<SourceNote>,
    val fromCache: Boolean,
    val pendingSync: Boolean,
)

class SourceNoteConflictException : Exception("Ghi chú đã thay đổi trên thiết bị khác.")

internal fun visibleSourceNotes(
    notes: List<SourceNote>,
    clarificationOnly: Boolean,
    topic: String?,
): List<SourceNote> {
    val filtered = notes.filter {
        (topic == null || it.topic == topic) &&
            (!clarificationOnly || it.understanding != NoteUnderstanding.CLARIFIED)
    }
    val newest = compareByDescending<SourceNote> { it.updatedAtMillis }.thenBy { it.id }
    return filtered.sortedWith(
        if (clarificationOnly) compareBy<SourceNote> { it.understanding.ordinal }.then(newest) else newest
    )
}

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
