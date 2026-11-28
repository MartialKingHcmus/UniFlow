package vn.hcmus.uniflow.feature.learning.domain.usecase

import vn.hcmus.uniflow.feature.learning.domain.model.NoteDraft
import vn.hcmus.uniflow.feature.learning.domain.model.NoteItem
import vn.hcmus.uniflow.feature.learning.domain.model.SyncState
import vn.hcmus.uniflow.feature.learning.domain.repository.LearningRepository

class SaveNoteUseCase(
    private val learningRepository: LearningRepository,
    private val clock: () -> Long = { System.currentTimeMillis() },
) {
    suspend operator fun invoke(
        draft: NoteDraft,
        ownerUid: String,
    ): Result<NoteItem> {
        val validDraft = validateNote(draft).getOrElse { return Result.failure(it) }
        val existing = learningRepository.getNote(validDraft.noteId).getOrNull()
        val now = clock()

        val item = NoteItem(
            noteId = validDraft.noteId,
            ownerUid = existing?.ownerUid ?: ownerUid,
            courseId = validDraft.courseId,
            documentId = validDraft.documentId?.takeIf { it.isNotBlank() },
            title = validDraft.title,
            content = validDraft.content,
            syncState = SyncState.CONFIRMED,
            pendingDelete = false,
            createdAt = existing?.createdAt ?: now,
            updatedAt = now,
            version = existing?.version ?: 1,
        )
        return learningRepository.upsertNote(item)
    }
}
