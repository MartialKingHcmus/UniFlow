package vn.hcmus.uniflow.feature.learning.data.repository

import java.util.Locale
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import vn.hcmus.uniflow.feature.learning.data.datasource.local.mock.MockSeed
import vn.hcmus.uniflow.feature.learning.data.datasource.local.mock.MockSession
import vn.hcmus.uniflow.feature.learning.domain.model.FlashcardSet
import vn.hcmus.uniflow.feature.learning.domain.model.FlashcardStatus
import vn.hcmus.uniflow.feature.learning.domain.model.LearningErrorCode
import vn.hcmus.uniflow.feature.learning.domain.model.LearningException
import vn.hcmus.uniflow.feature.learning.domain.model.LearningHistoryEntry
import vn.hcmus.uniflow.feature.learning.domain.model.LearningHistoryType
import vn.hcmus.uniflow.feature.learning.domain.model.NoteDraft
import vn.hcmus.uniflow.feature.learning.domain.model.NoteItem
import vn.hcmus.uniflow.feature.learning.domain.model.QuizAttempt
import vn.hcmus.uniflow.feature.learning.domain.model.QuizSet
import vn.hcmus.uniflow.feature.learning.domain.model.SyncState
import vn.hcmus.uniflow.feature.learning.domain.repository.LearningRepository
import vn.hcmus.uniflow.feature.learning.domain.usecase.QuizValidator
import vn.hcmus.uniflow.feature.learning.domain.usecase.validateFlashcardSet
import vn.hcmus.uniflow.feature.learning.domain.usecase.validateNote

class FakeLearningRepository(
    private val behaviorProvider: () -> FakeBehavior = { FakeBehavior() },
    private val uidProvider: () -> String = { MockSession.currentUid },
    initialNotes: List<NoteItem> = MockSeed.notes,
    private val validCourseIdsProvider: () -> Set<String> = {
        MockSeed.courses.mapTo(mutableSetOf()) { it.courseId }
    },
    private val clock: () -> Long = { System.currentTimeMillis() },
    initialFlashcardSets: List<FlashcardSet> = MockSeed.flashcardSets,
    initialQuizSets: List<QuizSet> = MockSeed.quizSets,
    initialQuizAttempts: List<QuizAttempt> = MockSeed.quizAttempts,
    initialHistory: List<LearningHistoryEntry> = MockSeed.learningHistory,
) : LearningRepository {

    private val notesState = MutableStateFlow(initialNotes)
    private val flashcardSetsState = MutableStateFlow(initialFlashcardSets)
    private val quizSetsState = MutableStateFlow(initialQuizSets)
    private val quizAttemptsState = MutableStateFlow(initialQuizAttempts)
    private val historyState = MutableStateFlow(initialHistory)

    override fun observeNoteCount(courseId: String): Flow<Result<Int>> {
        if (courseId.isBlank()) {
            return invalidCourseIdFlow()
        }
        return flow {
            val uid = uidProvider()
            val behavior = behaviorProvider()
            val accessError = simulateAndValidateAccess(behavior, uid)
            if (accessError != null) {
                emit(Result.failure(accessError))
                return@flow
            }
            if (behavior.forceEmpty) {
                emit(Result.success(0))
                return@flow
            }
            emitAll(
                notesState.map { allNotes ->
                    val count = allNotes.count {
                        it.ownerUid == uid && it.courseId == courseId && !it.pendingDelete
                    }
                    Result.success(count)
                }
            )
        }
    }

    override fun observeQuizProgressPercent(courseId: String): Flow<Result<Int?>> {
        if (courseId.isBlank()) {
            return invalidCourseIdFlow()
        }
        return flow {
            val uid = uidProvider()
            val behavior = behaviorProvider()
            val accessError = simulateAndValidateAccess(behavior, uid)
            if (accessError != null) {
                emit(Result.failure(accessError))
                return@flow
            }
            emitAll(
                quizAttemptsState.map { allAttempts ->
                    val courseAttempts = allAttempts
                        .filter { it.ownerUid == uid && it.courseId == courseId && it.totalQuestions > 0 }
                        .sortedByDescending { it.completedAt }
                    val latest = courseAttempts.firstOrNull()
                    val percent = if (latest != null) {
                        latest.scorePercent.coerceIn(0, 100)
                    } else {
                        val record = MockSeed.quizProgress.firstOrNull {
                            it.ownerUid == uid && it.courseId == courseId
                        }
                        if (record == null || record.totalQuestions <= 0) {
                            null
                        } else {
                            ((record.completedQuestions * 100) / record.totalQuestions).coerceIn(0, 100)
                        }
                    }
                    Result.success(percent)
                }
            )
        }
    }

    override fun observeNotes(courseId: String): Flow<Result<List<NoteItem>>> {
        if (courseId.isBlank()) {
            return invalidCourseIdFlow()
        }
        return flow {
            val uid = uidProvider()
            val behavior = behaviorProvider()
            val accessError = simulateAndValidateAccess(
                behavior = behavior.copy(delayMs = behavior.noteDelayMs),
                uid = uid,
            )
            if (accessError != null) {
                emit(Result.failure(accessError))
                return@flow
            }
            if (behavior.forceEmpty) {
                emit(Result.success(emptyList()))
                return@flow
            }
            emitAll(
                notesState.map { allNotes ->
                    val filtered = allNotes
                        .filter { it.ownerUid == uid && it.courseId == courseId && !it.pendingDelete }
                        .sortedByDescending { it.updatedAt }
                    Result.success(filtered)
                }
            )
        }
    }

    override fun observePendingSyncCount(courseId: String): Flow<Result<Int>> {
        if (courseId.isBlank()) {
            return invalidCourseIdFlow()
        }
        return flow {
            val uid = uidProvider()
            val behavior = behaviorProvider()
            val accessError = simulateAndValidateAccess(
                behavior = behavior.copy(delayMs = 0L),
                uid = uid,
            )
            if (accessError != null) {
                emit(Result.failure(accessError))
                return@flow
            }
            emitAll(
                notesState.map { allNotes ->
                    val count = allNotes.count {
                        it.ownerUid == uid &&
                            it.courseId == courseId &&
                            (it.pendingDelete || it.syncState == SyncState.PENDING_SYNC)
                    }
                    Result.success(count)
                }
            )
        }
    }

    override suspend fun getNote(noteId: String): Result<NoteItem> {
        val uid = requireAuthenticatedUid().getOrElse { return Result.failure(it) }
        if (noteId.isBlank()) {
            return invalidArgument("Mã ghi chú không hợp lệ.")
        }
        val behavior = behaviorProvider()
        if (behavior.noteDelayMs > 0L) {
            delay(behavior.noteDelayMs)
        }
        if (behavior.failLoad) {
            return Result.failure(
                LearningException(
                    code = LearningErrorCode.UNAVAILABLE,
                    message = "Không thể tải ghi chú lúc này. Vui lòng thử lại.",
                )
            )
        }
        val found = notesState.value.firstOrNull { it.noteId == noteId && !it.pendingDelete }
            ?: return notFound("Không tìm thấy ghi chú.")
        if (found.ownerUid != uid) {
            return permissionDenied("Bạn không có quyền thao tác trên ghi chú này.")
        }
        return Result.success(found)
    }

    override suspend fun upsertNote(note: NoteItem): Result<NoteItem> {
        val uid = requireAuthenticatedUid().getOrElse { return Result.failure(it) }
        if (note.noteId.isBlank()) {
            return invalidArgument("Mã ghi chú không hợp lệ.")
        }
        if (note.courseId.isBlank() || note.courseId !in validCourseIdsProvider()) {
            return invalidArgument("Mã môn học không hợp lệ.")
        }

        val validation = validateNote(
            NoteDraft(
                noteId = note.noteId,
                courseId = note.courseId,
                documentId = note.documentId,
                title = note.title,
                content = note.content,
            )
        )
        if (validation.isFailure) {
            return Result.failure(validation.exceptionOrNull()!!)
        }
        val validDraft = validation.getOrThrow()

        val behavior = behaviorProvider()
        if (behavior.noteDelayMs > 0L) {
            delay(behavior.noteDelayMs)
        }
        if (behavior.failNoteSave) {
            return Result.failure(
                LearningException(
                    code = LearningErrorCode.UNAVAILABLE,
                    message = "Không thể lưu ghi chú lúc này. Bản nháp vẫn được giữ lại.",
                )
            )
        }

        val now = clock()
        val targetSyncState = if (behavior.offline) SyncState.PENDING_SYNC else SyncState.CONFIRMED
        var savedItem: NoteItem? = null
        var isUpdate = false
        var errorResult: LearningException? = null

        notesState.update { current ->
            val existing = current.firstOrNull { it.noteId == note.noteId }
            when {
                existing != null && existing.ownerUid != uid -> {
                    errorResult = LearningException(
                        code = LearningErrorCode.PERMISSION_DENIED,
                        message = "Bạn không có quyền chỉnh sửa ghi chú này.",
                    )
                    current
                }
                existing != null -> {
                    isUpdate = true
                    val updated = existing.copy(
                        documentId = validDraft.documentId,
                        title = validDraft.title,
                        content = validDraft.content,
                        syncState = targetSyncState,
                        updatedAt = now,
                        version = existing.version + 1,
                        pendingDelete = false,
                    )
                    savedItem = updated
                    current.map { if (it.noteId == updated.noteId) updated else it }
                }
                else -> {
                    val created = NoteItem(
                        noteId = note.noteId,
                        ownerUid = uid,
                        courseId = note.courseId,
                        documentId = validDraft.documentId,
                        title = validDraft.title,
                        content = validDraft.content,
                        syncState = targetSyncState,
                        createdAt = now,
                        updatedAt = now,
                        version = 1,
                        pendingDelete = false,
                    )
                    savedItem = created
                    current + created
                }
            }
        }

        errorResult?.let { return Result.failure(it) }
        val finalNote = requireNotNull(savedItem)
        appendHistoryInternal(
            LearningHistoryEntry(
                entryId = "hist_note_${finalNote.noteId}_v${finalNote.version}",
                requestId = "req_note_${finalNote.noteId}_v${finalNote.version}",
                ownerUid = uid,
                courseId = finalNote.courseId,
                type = if (isUpdate) LearningHistoryType.NOTE_UPDATED else LearningHistoryType.NOTE_CREATED,
                title = if (isUpdate) "Cập nhật ghi chú: ${finalNote.title}" else "Tạo ghi chú: ${finalNote.title}",
                summary = if (finalNote.documentId != null) {
                    "Liên kết tài liệu ${finalNote.documentId}"
                } else {
                    "Ghi chú tự do trong môn học"
                },
                scorePercent = null,
                createdAt = now,
            )
        )
        return Result.success(finalNote)
    }

    override suspend fun deleteNote(noteId: String): Result<Unit> {
        val uid = requireAuthenticatedUid().getOrElse { return Result.failure(it) }
        if (noteId.isBlank()) {
            return invalidArgument("Mã ghi chú không hợp lệ.")
        }
        val existing = notesState.value.firstOrNull { it.noteId == noteId && !it.pendingDelete }
            ?: return notFound("Không tìm thấy ghi chú.")
        if (existing.ownerUid != uid) {
            return permissionDenied("Bạn không có quyền thao tác trên ghi chú này.")
        }

        val behavior = behaviorProvider()
        if (behavior.noteDelayMs > 0L) {
            delay(behavior.noteDelayMs)
        }
        if (behavior.failNoteDelete) {
            return Result.failure(
                LearningException(
                    code = LearningErrorCode.UNAVAILABLE,
                    message = "Không thể xóa ghi chú lúc này. Vui lòng thử lại.",
                )
            )
        }

        if (behavior.offline) {
            val now = clock()
            notesState.update { current ->
                current.map { item ->
                    if (item.noteId == noteId) {
                        item.copy(
                            pendingDelete = true,
                            syncState = SyncState.PENDING_SYNC,
                            updatedAt = now,
                            version = item.version + 1,
                        )
                    } else {
                        item
                    }
                }
            }
        } else {
            notesState.update { current ->
                current.filterNot { it.noteId == noteId }
            }
        }
        return Result.success(Unit)
    }

    override suspend fun syncPending(): Result<Int> {
        val uid = requireAuthenticatedUid().getOrElse { return Result.failure(it) }
        if (uid != MockSession.DEFAULT_UID) {
            return permissionDenied("Bạn không có quyền đồng bộ dữ liệu này.")
        }
        val behavior = behaviorProvider()
        if (behavior.noteDelayMs > 0L) {
            delay(behavior.noteDelayMs)
        }
        if (behavior.offline) {
            return Result.failure(
                LearningException(
                    code = LearningErrorCode.UNAVAILABLE,
                    message = "Đang ngoại tuyến, chưa thể đồng bộ thay đổi.",
                )
            )
        }

        var syncedCount = 0
        notesState.update { current ->
            syncedCount = current.count {
                it.ownerUid == uid && (it.pendingDelete || it.syncState == SyncState.PENDING_SYNC)
            }
            current.mapNotNull { item ->
                when {
                    item.ownerUid != uid -> item
                    item.pendingDelete -> null
                    item.syncState == SyncState.PENDING_SYNC -> item.copy(syncState = SyncState.CONFIRMED)
                    else -> item
                }
            }
        }
        return Result.success(syncedCount)
    }

    // --- Screen 2.5: Flashcards (F2.10) ---

    override fun observeFlashcardSets(courseId: String): Flow<Result<List<FlashcardSet>>> {
        if (courseId.isBlank()) {
            return invalidCourseIdFlow()
        }
        return flow {
            val uid = uidProvider()
            val behavior = behaviorProvider()
            val accessError = simulateAndValidateAccess(behavior, uid)
            if (accessError != null) {
                emit(Result.failure(accessError))
                return@flow
            }
            if (behavior.forceEmpty) {
                emit(Result.success(emptyList()))
                return@flow
            }
            emitAll(
                flashcardSetsState.map { allSets ->
                    val filtered = allSets
                        .filter { it.ownerUid == uid && it.courseId == courseId }
                        .sortedByDescending { it.updatedAt }
                    Result.success(filtered)
                }
            )
        }
    }

    override suspend fun upsertFlashcardSet(set: FlashcardSet): Result<FlashcardSet> {
        val uid = requireAuthenticatedUid().getOrElse { return Result.failure(it) }
        if (set.setId.isBlank()) {
            return invalidArgument("Mã bộ flashcard không hợp lệ.")
        }
        if (set.courseId.isBlank() || set.courseId !in validCourseIdsProvider()) {
            return invalidArgument("Mã môn học không hợp lệ.")
        }
        val validated = validateFlashcardSet(set.title, set.cards)
        if (validated.isFailure) {
            return Result.failure(validated.exceptionOrNull()!!)
        }
        val (cleanTitle, cleanCards) = validated.getOrThrow()

        val behavior = behaviorProvider()
        if (behavior.delayMs > 0L) {
            delay(behavior.delayMs)
        }

        val now = clock()
        var saved: FlashcardSet? = null
        var errorResult: LearningException? = null

        flashcardSetsState.update { current ->
            val existing = current.firstOrNull { it.setId == set.setId }
            when {
                existing != null && existing.ownerUid != uid -> {
                    errorResult = LearningException(
                        code = LearningErrorCode.PERMISSION_DENIED,
                        message = "Bạn không có quyền chỉnh sửa bộ thẻ này.",
                    )
                    current
                }
                existing != null -> {
                    val updated = existing.copy(
                        documentId = set.documentId,
                        title = cleanTitle,
                        cards = cleanCards,
                        updatedAt = now,
                    )
                    saved = updated
                    current.map { if (it.setId == updated.setId) updated else it }
                }
                else -> {
                    val created = FlashcardSet(
                        setId = set.setId,
                        ownerUid = uid,
                        courseId = set.courseId,
                        documentId = set.documentId,
                        title = cleanTitle,
                        cards = cleanCards,
                        createdAt = now,
                        updatedAt = now,
                    )
                    saved = created
                    current + created
                }
            }
        }

        errorResult?.let { return Result.failure(it) }
        return Result.success(requireNotNull(saved))
    }

    override suspend fun updateFlashcardStatus(
        setId: String,
        cardId: String,
        status: FlashcardStatus,
    ): Result<FlashcardSet> {
        val uid = requireAuthenticatedUid().getOrElse { return Result.failure(it) }
        if (setId.isBlank() || cardId.isBlank()) {
            return invalidArgument("Mã bộ thẻ hoặc mã thẻ không hợp lệ.")
        }

        val now = clock()
        var updatedSet: FlashcardSet? = null
        var errorResult: LearningException? = null

        flashcardSetsState.update { current ->
            val existing = current.firstOrNull { it.setId == setId }
            when {
                existing == null -> {
                    errorResult = LearningException(
                        code = LearningErrorCode.NOT_FOUND,
                        message = "Không tìm thấy bộ flashcard.",
                    )
                    current
                }
                existing.ownerUid != uid -> {
                    errorResult = LearningException(
                        code = LearningErrorCode.PERMISSION_DENIED,
                        message = "Bạn không có quyền cập nhật bộ thẻ này.",
                    )
                    current
                }
                existing.cards.none { it.cardId == cardId } -> {
                    errorResult = LearningException(
                        code = LearningErrorCode.NOT_FOUND,
                        message = "Không tìm thấy thẻ cần cập nhật.",
                    )
                    current
                }
                else -> {
                    val updated = existing.copy(
                        cards = existing.cards.map { card ->
                            if (card.cardId == cardId) card.copy(status = status) else card
                        },
                        updatedAt = now,
                    )
                    updatedSet = updated
                    current.map { if (it.setId == setId) updated else it }
                }
            }
        }

        errorResult?.let { return Result.failure(it) }
        val finalSet = requireNotNull(updatedSet)
        val knownCount = finalSet.cards.count { it.status == FlashcardStatus.KNOWN }
        val total = finalSet.cards.size
        val percent = if (total > 0) (knownCount * 100) / total else 0
        appendHistoryInternal(
            LearningHistoryEntry(
                entryId = "hist_fc_${finalSet.setId}_${cardId}_$now",
                requestId = "req_fc_${finalSet.setId}_${cardId}_${status.name}_$now",
                ownerUid = uid,
                courseId = finalSet.courseId,
                type = LearningHistoryType.FLASHCARD_REVIEWED,
                title = "Ôn tập bộ thẻ: ${finalSet.title}",
                summary = "Đã nhớ $knownCount/$total thẻ",
                scorePercent = percent,
                createdAt = now,
            )
        )
        return Result.success(finalSet)
    }

    override suspend fun deleteFlashcardSet(setId: String): Result<Unit> {
        val uid = requireAuthenticatedUid().getOrElse { return Result.failure(it) }
        if (setId.isBlank()) {
            return invalidArgument("Mã bộ flashcard không hợp lệ.")
        }
        val existing = flashcardSetsState.value.firstOrNull { it.setId == setId }
            ?: return notFound("Không tìm thấy bộ flashcard.")
        if (existing.ownerUid != uid) {
            return permissionDenied("Bạn không có quyền xóa bộ thẻ này.")
        }
        flashcardSetsState.update { current -> current.filterNot { it.setId == setId } }
        return Result.success(Unit)
    }

    // --- Screen 2.5: Quiz (F2.09) ---

    override fun observeQuizSets(courseId: String): Flow<Result<List<QuizSet>>> {
        if (courseId.isBlank()) {
            return invalidCourseIdFlow()
        }
        return flow {
            val uid = uidProvider()
            val behavior = behaviorProvider()
            val accessError = simulateAndValidateAccess(behavior, uid)
            if (accessError != null) {
                emit(Result.failure(accessError))
                return@flow
            }
            if (behavior.forceEmpty) {
                emit(Result.success(emptyList()))
                return@flow
            }
            emitAll(
                quizSetsState.map { allQuizzes ->
                    val filtered = allQuizzes
                        .filter { it.ownerUid == uid && it.courseId == courseId }
                        .sortedByDescending { it.updatedAt }
                    Result.success(filtered)
                }
            )
        }
    }

    override suspend fun upsertQuizSet(quizSet: QuizSet): Result<QuizSet> {
        val uid = requireAuthenticatedUid().getOrElse { return Result.failure(it) }
        if (quizSet.quizId.isBlank()) {
            return invalidArgument("Mã bộ quiz không hợp lệ.")
        }
        if (quizSet.courseId.isBlank() || quizSet.courseId !in validCourseIdsProvider()) {
            return invalidArgument("Mã môn học không hợp lệ.")
        }
        val validated = QuizValidator.validateQuizSet(quizSet.title, quizSet.questions)
        if (validated.isFailure) {
            return Result.failure(validated.exceptionOrNull()!!)
        }
        val (cleanTitle, cleanQuestions) = validated.getOrThrow()

        val behavior = behaviorProvider()
        if (behavior.delayMs > 0L) {
            delay(behavior.delayMs)
        }

        val now = clock()
        var saved: QuizSet? = null
        var errorResult: LearningException? = null

        quizSetsState.update { current ->
            val existing = current.firstOrNull { it.quizId == quizSet.quizId }
            when {
                existing != null && existing.ownerUid != uid -> {
                    errorResult = LearningException(
                        code = LearningErrorCode.PERMISSION_DENIED,
                        message = "Bạn không có quyền chỉnh sửa bộ quiz này.",
                    )
                    current
                }
                existing != null -> {
                    val updated = existing.copy(
                        documentId = quizSet.documentId,
                        title = cleanTitle,
                        questions = cleanQuestions,
                        updatedAt = now,
                    )
                    saved = updated
                    current.map { if (it.quizId == updated.quizId) updated else it }
                }
                else -> {
                    val created = QuizSet(
                        quizId = quizSet.quizId,
                        ownerUid = uid,
                        courseId = quizSet.courseId,
                        documentId = quizSet.documentId,
                        title = cleanTitle,
                        questions = cleanQuestions,
                        createdAt = now,
                        updatedAt = now,
                    )
                    saved = created
                    current + created
                }
            }
        }

        errorResult?.let { return Result.failure(it) }
        return Result.success(requireNotNull(saved))
    }

    override suspend fun deleteQuizSet(quizId: String): Result<Unit> {
        val uid = requireAuthenticatedUid().getOrElse { return Result.failure(it) }
        if (quizId.isBlank()) {
            return invalidArgument("Mã bộ quiz không hợp lệ.")
        }
        val existing = quizSetsState.value.firstOrNull { it.quizId == quizId }
            ?: return notFound("Không tìm thấy bộ quiz.")
        if (existing.ownerUid != uid) {
            return permissionDenied("Bạn không có quyền xóa bộ quiz này.")
        }
        quizSetsState.update { current -> current.filterNot { it.quizId == quizId } }
        return Result.success(Unit)
    }

    override fun observeQuizAttempts(courseId: String): Flow<Result<List<QuizAttempt>>> {
        if (courseId.isBlank()) {
            return invalidCourseIdFlow()
        }
        return flow {
            val uid = uidProvider()
            val behavior = behaviorProvider()
            val accessError = simulateAndValidateAccess(behavior, uid)
            if (accessError != null) {
                emit(Result.failure(accessError))
                return@flow
            }
            if (behavior.forceEmpty) {
                emit(Result.success(emptyList()))
                return@flow
            }
            emitAll(
                quizAttemptsState.map { allAttempts ->
                    val filtered = allAttempts
                        .filter { it.ownerUid == uid && it.courseId == courseId }
                        .sortedByDescending { it.completedAt }
                    Result.success(filtered)
                }
            )
        }
    }

    override suspend fun submitQuizAttempt(attempt: QuizAttempt): Result<QuizAttempt> {
        val uid = requireAuthenticatedUid().getOrElse { return Result.failure(it) }
        if (attempt.requestId.isBlank()) {
            return invalidArgument("requestId không được để trống.")
        }
        if (attempt.courseId.isBlank() || attempt.courseId !in validCourseIdsProvider()) {
            return invalidArgument("Mã môn học không hợp lệ.")
        }
        if (attempt.quizId.isBlank()) {
            return invalidArgument("Mã bộ quiz không hợp lệ.")
        }

        val existingByRequest = quizAttemptsState.value.firstOrNull {
            it.ownerUid == uid && it.requestId == attempt.requestId
        }
        if (existingByRequest != null) {
            return Result.success(existingByRequest)
        }

        val savedAttempt = attempt.copy(
            ownerUid = uid,
            completedAt = if (attempt.completedAt > 0L) attempt.completedAt else clock(),
        )
        quizAttemptsState.update { current ->
            if (current.any { it.ownerUid == uid && it.requestId == savedAttempt.requestId }) {
                current
            } else {
                current + savedAttempt
            }
        }

        appendHistoryInternal(
            LearningHistoryEntry(
                entryId = "hist_quiz_${savedAttempt.attemptId}",
                requestId = savedAttempt.requestId,
                ownerUid = uid,
                courseId = savedAttempt.courseId,
                type = LearningHistoryType.QUIZ_COMPLETED,
                title = "Hoàn thành quiz: ${savedAttempt.quizTitle}",
                summary = "Đúng ${savedAttempt.correctCount}/${savedAttempt.totalQuestions} câu (${savedAttempt.scorePercent}%) trong ${formatDurationMinSec(savedAttempt.durationSeconds)}",
                scorePercent = savedAttempt.scorePercent,
                createdAt = savedAttempt.completedAt,
            )
        )
        return Result.success(savedAttempt)
    }

    // --- Screen 2.5: Learning History (F2.12) ---

    override fun observeLearningHistory(courseId: String): Flow<Result<List<LearningHistoryEntry>>> {
        if (courseId.isBlank()) {
            return invalidCourseIdFlow()
        }
        return flow {
            val uid = uidProvider()
            val behavior = behaviorProvider()
            val accessError = simulateAndValidateAccess(behavior, uid)
            if (accessError != null) {
                emit(Result.failure(accessError))
                return@flow
            }
            if (behavior.forceEmpty) {
                emit(Result.success(emptyList()))
                return@flow
            }
            emitAll(
                historyState.map { allEntries ->
                    val filtered = allEntries
                        .filter { it.ownerUid == uid && it.courseId == courseId }
                        .sortedByDescending { it.createdAt }
                    Result.success(filtered)
                }
            )
        }
    }

    override suspend fun recordHistory(entry: LearningHistoryEntry): Result<LearningHistoryEntry> {
        val uid = requireAuthenticatedUid().getOrElse { return Result.failure(it) }
        if (entry.requestId.isBlank()) {
            return invalidArgument("requestId không được để trống.")
        }
        if (entry.courseId.isBlank() || entry.courseId !in validCourseIdsProvider()) {
            return invalidArgument("Mã môn học không hợp lệ.")
        }
        val normalized = entry.copy(
            ownerUid = uid,
            createdAt = if (entry.createdAt > 0L) entry.createdAt else clock(),
        )
        val stored = appendHistoryInternal(normalized)
        return Result.success(stored)
    }

    private fun appendHistoryInternal(entry: LearningHistoryEntry): LearningHistoryEntry {
        var result: LearningHistoryEntry = entry
        historyState.update { current ->
            val existing = current.firstOrNull {
                it.ownerUid == entry.ownerUid && it.requestId == entry.requestId
            }
            if (existing != null) {
                result = existing
                current
            } else {
                result = entry
                current + entry
            }
        }
        return result
    }

    private fun requireAuthenticatedUid(): Result<String> {
        val uid = uidProvider()
        val hasAnyOwnedData = notesState.value.any { it.ownerUid == uid } ||
            flashcardSetsState.value.any { it.ownerUid == uid } ||
            quizSetsState.value.any { it.ownerUid == uid } ||
            quizAttemptsState.value.any { it.ownerUid == uid } ||
            historyState.value.any { it.ownerUid == uid }
        return when {
            uid.isBlank() -> Result.failure(
                LearningException(
                    code = LearningErrorCode.UNAUTHENTICATED,
                    message = "Phiên đăng nhập chưa sẵn sàng.",
                )
            )
            uid != MockSession.DEFAULT_UID && !hasAnyOwnedData -> Result.failure(
                LearningException(
                    code = LearningErrorCode.PERMISSION_DENIED,
                    message = "Bạn không có quyền truy cập dữ liệu học tập này.",
                )
            )
            else -> Result.success(uid)
        }
    }

    private fun <T> invalidCourseIdFlow(): Flow<Result<T>> = flowOf(
        Result.failure(
            LearningException(
                code = LearningErrorCode.INVALID_ARGUMENT,
                message = "Mã môn học không hợp lệ.",
            )
        )
    )

    private fun <T> permissionDenied(message: String): Result<T> = Result.failure(
        LearningException(
            code = LearningErrorCode.PERMISSION_DENIED,
            message = message,
        )
    )

    private fun <T> notFound(message: String): Result<T> = Result.failure(
        LearningException(
            code = LearningErrorCode.NOT_FOUND,
            message = message,
        )
    )

    private fun <T> invalidArgument(message: String): Result<T> = Result.failure(
        LearningException(
            code = LearningErrorCode.INVALID_ARGUMENT,
            message = message,
        )
    )

    private fun formatDurationMinSec(seconds: Long): String {
        val safe = seconds.coerceAtLeast(0L)
        val mins = safe / 60L
        val secs = safe % 60L
        return String.format(Locale.ROOT, "%02d:%02d", mins, secs)
    }
}
