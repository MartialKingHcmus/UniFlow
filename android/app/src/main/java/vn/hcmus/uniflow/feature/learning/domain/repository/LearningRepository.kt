package vn.hcmus.uniflow.feature.learning.domain.repository

import kotlinx.coroutines.flow.Flow
import vn.hcmus.uniflow.feature.learning.domain.model.NoteItem

interface LearningRepository {
    fun observeNoteCount(courseId: String): Flow<Result<Int>>

    fun observeQuizProgressPercent(courseId: String): Flow<Result<Int?>>

    fun observeNotes(courseId: String): Flow<Result<List<NoteItem>>>

    fun observePendingSyncCount(courseId: String): Flow<Result<Int>>

    suspend fun getNote(noteId: String): Result<NoteItem>

    suspend fun upsertNote(note: NoteItem): Result<NoteItem>

    suspend fun deleteNote(noteId: String): Result<Unit>

    suspend fun syncPending(): Result<Int>
}
