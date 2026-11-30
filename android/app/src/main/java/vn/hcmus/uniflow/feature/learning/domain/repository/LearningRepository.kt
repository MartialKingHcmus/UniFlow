package vn.hcmus.uniflow.feature.learning.domain.repository

import kotlinx.coroutines.flow.Flow
import vn.hcmus.uniflow.feature.learning.domain.model.FlashcardSet
import vn.hcmus.uniflow.feature.learning.domain.model.FlashcardStatus
import vn.hcmus.uniflow.feature.learning.domain.model.LearningHistoryEntry
import vn.hcmus.uniflow.feature.learning.domain.model.NoteItem
import vn.hcmus.uniflow.feature.learning.domain.model.QuizAttempt
import vn.hcmus.uniflow.feature.learning.domain.model.QuizSet

interface LearningRepository {
    fun observeNoteCount(courseId: String): Flow<Result<Int>>

    fun observeQuizProgressPercent(courseId: String): Flow<Result<Int?>>

    fun observeNotes(courseId: String): Flow<Result<List<NoteItem>>>

    fun observePendingSyncCount(courseId: String): Flow<Result<Int>>

    suspend fun getNote(noteId: String): Result<NoteItem>

    suspend fun upsertNote(note: NoteItem): Result<NoteItem>

    suspend fun deleteNote(noteId: String): Result<Unit>

    suspend fun syncPending(): Result<Int>

    // --- Screen 2.5: Flashcards (F2.10) ---
    fun observeFlashcardSets(courseId: String): Flow<Result<List<FlashcardSet>>>

    suspend fun upsertFlashcardSet(set: FlashcardSet): Result<FlashcardSet>

    suspend fun updateFlashcardStatus(
        setId: String,
        cardId: String,
        status: FlashcardStatus,
    ): Result<FlashcardSet>

    suspend fun deleteFlashcardSet(setId: String): Result<Unit>

    // --- Screen 2.5: Quiz (F2.09) ---
    fun observeQuizSets(courseId: String): Flow<Result<List<QuizSet>>>

    suspend fun upsertQuizSet(quizSet: QuizSet): Result<QuizSet>

    suspend fun deleteQuizSet(quizId: String): Result<Unit>

    fun observeQuizAttempts(courseId: String): Flow<Result<List<QuizAttempt>>>

    /**
     * Records a completed quiz attempt idempotently by [QuizAttempt.requestId].
     */
    suspend fun submitQuizAttempt(attempt: QuizAttempt): Result<QuizAttempt>

    // --- Screen 2.5: Learning History (F2.12) ---
    fun observeLearningHistory(courseId: String): Flow<Result<List<LearningHistoryEntry>>>

    /**
     * Records a learning history entry idempotently by [LearningHistoryEntry.requestId].
     */
    suspend fun recordHistory(entry: LearningHistoryEntry): Result<LearningHistoryEntry>
}
