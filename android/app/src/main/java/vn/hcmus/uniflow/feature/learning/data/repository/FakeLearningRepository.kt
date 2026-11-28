package vn.hcmus.uniflow.feature.learning.data.repository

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
import vn.hcmus.uniflow.feature.learning.domain.model.LearningErrorCode
import vn.hcmus.uniflow.feature.learning.domain.model.LearningException
import vn.hcmus.uniflow.feature.learning.domain.model.NoteDraft
import vn.hcmus.uniflow.feature.learning.domain.model.NoteItem
import vn.hcmus.uniflow.feature.learning.domain.model.SyncState
import vn.hcmus.uniflow.feature.learning.domain.repository.LearningRepository
import vn.hcmus.uniflow.feature.learning.domain.usecase.validateNote

class FakeLearningRepository(
    private val behaviorProvider: () -> FakeBehavior = { FakeBehavior() },
    private val uidProvider: () -> String = { MockSession.currentUid },
    initialNotes: List<NoteItem> = MockSeed.notes,
    private val validCourseIdsProvider: () -> Set<String> = {
        MockSeed.courses.mapTo(mutableSetOf()) { it.courseId }
    },
    private val clock: () -> Long = { System.currentTimeMillis() },
) : LearningRepository {

    private val notesState = MutableStateFlow(initialNotes)

    override fun observeNoteCount(courseId: String): Flow<Result<Int>> {
        if (courseId.isBlank()) {
            return flowOf(
                Result.failure(
                    LearningException(
                        code = LearningErrorCode.INVALID_ARGUMENT,
                        message = "Mã môn học không hợp lệ.",
                    )
                )
            )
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

    override fun observeQuizProgressPercent(courseId: String): Flow<Result<Int?>> = flow {
        if (courseId.isBlank()) {
            emit(
                Result.failure(
                    LearningException(
                        code = LearningErrorCode.INVALID_ARGUMENT,
                        message = "Mã môn học không hợp lệ.",
                    )
                )
            )
            return@flow
        }
        val uid = uidProvider()
        val behavior = behaviorProvider()
        val accessError = simulateAndValidateAccess(behavior, uid)
        if (accessError != null) {
            emit(Result.failure(accessError))
            return@flow
        }
        val record = MockSeed.quizProgress.firstOrNull {
            it.ownerUid == uid && it.courseId == courseId
        }
        val percent = if (record == null || record.totalQuestions <= 0) {
            null
        } else {
            ((record.completedQuestions * 100) / record.totalQuestions).coerceIn(0, 100)
        }
        emit(Result.success(percent))
    }

    override fun observeNotes(courseId: String): Flow<Result<List<NoteItem>>> {
        if (courseId.isBlank()) {
            return flowOf(
                Result.failure(
                    LearningException(
                        code = LearningErrorCode.INVALID_ARGUMENT,
                        message = "Mã môn học không hợp lệ.",
                    )
                )
            )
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
                    val visible = allNotes
                        .filter { it.ownerUid == uid && it.courseId == courseId && !it.pendingDelete }
                        .sortedByDescending { it.updatedAt }
                    Result.success(visible)
                }
            )
        }
    }

    override fun observePendingSyncCount(courseId: String): Flow<Result<Int>> {
        if (courseId.isBlank()) {
            return flowOf(Result.success(0))
        }
        return notesState.map { allNotes ->
            val uid = uidProvider()
            if (uid.isBlank() || uid != MockSession.DEFAULT_UID) {
                Result.success(0)
            } else {
                val pending = allNotes.count {
                    it.ownerUid == uid &&
                        it.courseId == courseId &&
                        (it.syncState == SyncState.PENDING_SYNC || it.pendingDelete)
                }
                Result.success(pending)
            }
        }
    }

    override suspend fun getNote(noteId: String): Result<NoteItem> {
        val uid = requireAuthenticatedUid().getOrElse { return Result.failure(it) }
        if (noteId.isBlank()) {
            return invalidArgument("Mã ghi chú không hợp lệ.")
        }
        val item = notesState.value.firstOrNull { it.noteId == noteId && !it.pendingDelete }
            ?: return notFound()
        if (item.ownerUid != uid) {
            return permissionDenied()
        }
        return Result.success(item)
    }

    override suspend fun upsertNote(note: NoteItem): Result<NoteItem> {
        val uid = requireAuthenticatedUid().getOrElse { return Result.failure(it) }
        if (note.noteId.isBlank() || note.courseId.isBlank()) {
            return invalidArgument("Thông tin ghi chú không hợp lệ.")
        }
        if (note.ownerUid != uid) {
            return permissionDenied()
        }
        if (note.courseId !in validCourseIdsProvider()) {
            return invalidArgument("Môn học không tồn tại hoặc không hợp lệ.")
        }

        val validated = validateNote(
            NoteDraft(
                noteId = note.noteId,
                courseId = note.courseId,
                documentId = note.documentId,
                title = note.title,
                content = note.content,
            )
        ).getOrElse { return Result.failure(it) }

        val behavior = behaviorProvider()
        if (behavior.noteDelayMs > 0L) {
            delay(behavior.noteDelayMs)
        }
        if (behavior.failNoteSave) {
            return Result.failure(
                LearningException(
                    code = LearningErrorCode.UNAVAILABLE,
                    message = "Không thể lưu ghi chú lúc này. Nội dung của bạn vẫn được giữ lại.",
                )
            )
        }

        val syncState = if (behavior.offline) SyncState.PENDING_SYNC else SyncState.CONFIRMED
        val now = clock()
        var errorResult: LearningException? = null
        var savedItem: NoteItem? = null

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
                existing != null && existing.courseId != note.courseId -> {
                    errorResult = LearningException(
                        code = LearningErrorCode.INVALID_ARGUMENT,
                        message = "Ghi chú không thuộc môn học hiện tại.",
                    )
                    current
                }
                existing != null -> {
                    val updated = existing.copy(
                        documentId = validated.documentId,
                        title = validated.title,
                        content = validated.content,
                        syncState = syncState,
                        pendingDelete = false,
                        updatedAt = now,
                        version = existing.version + 1,
                    )
                    savedItem = updated
                    current.map { if (it.noteId == updated.noteId) updated else it }
                }
                else -> {
                    val created = NoteItem(
                        noteId = validated.noteId,
                        ownerUid = uid,
                        courseId = validated.courseId,
                        documentId = validated.documentId,
                        title = validated.title,
                        content = validated.content,
                        syncState = syncState,
                        pendingDelete = false,
                        createdAt = now,
                        updatedAt = now,
                        version = 1,
                    )
                    savedItem = created
                    current + created
                }
            }
        }

        errorResult?.let { return Result.failure(it) }
        return Result.success(requireNotNull(savedItem))
    }

    override suspend fun deleteNote(noteId: String): Result<Unit> {
        val uid = requireAuthenticatedUid().getOrElse { return Result.failure(it) }
        if (noteId.isBlank()) {
            return invalidArgument("Mã ghi chú không hợp lệ.")
        }
        val existing = notesState.value.firstOrNull { it.noteId == noteId && !it.pendingDelete }
            ?: return notFound()
        if (existing.ownerUid != uid) {
            return permissionDenied()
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
            return permissionDenied()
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

    private fun requireAuthenticatedUid(): Result<String> {
        val uid = uidProvider()
        return when {
            uid.isBlank() -> Result.failure(
                LearningException(
                    code = LearningErrorCode.UNAUTHENTICATED,
                    message = "Phiên đăng nhập chưa sẵn sàng.",
                )
            )
            uid != MockSession.DEFAULT_UID && notesState.value.none { it.ownerUid == uid } -> Result.failure(
                LearningException(
                    code = LearningErrorCode.PERMISSION_DENIED,
                    message = "Bạn không có quyền truy cập dữ liệu học tập này.",
                )
            )
            else -> Result.success(uid)
        }
    }

    private fun <T> permissionDenied(): Result<T> = Result.failure(
        LearningException(
            code = LearningErrorCode.PERMISSION_DENIED,
            message = "Bạn không có quyền thao tác trên ghi chú này.",
        )
    )

    private fun <T> notFound(): Result<T> = Result.failure(
        LearningException(
            code = LearningErrorCode.NOT_FOUND,
            message = "Không tìm thấy ghi chú.",
        )
    )

    private fun <T> invalidArgument(message: String): Result<T> = Result.failure(
        LearningException(
            code = LearningErrorCode.INVALID_ARGUMENT,
            message = message,
        )
    )
}
