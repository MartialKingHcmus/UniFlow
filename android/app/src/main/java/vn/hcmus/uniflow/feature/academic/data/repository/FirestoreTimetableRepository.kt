package vn.hcmus.uniflow.feature.academic.data.repository

import com.google.android.gms.tasks.Task
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.MetadataChanges
import com.google.firebase.firestore.QuerySnapshot
import com.google.firebase.firestore.Source
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import vn.hcmus.uniflow.core.auth.AuthRepository
import vn.hcmus.uniflow.feature.academic.data.mapper.FirestoreClassSessionMapper
import vn.hcmus.uniflow.feature.academic.domain.model.ClassSessionDraft
import vn.hcmus.uniflow.feature.academic.domain.model.TimetableSnapshot
import vn.hcmus.uniflow.feature.academic.domain.repository.TimetableRepository
import vn.hcmus.uniflow.feature.academic.domain.usecase.DetectScheduleConflict

class FirestoreTimetableRepository(
    private val db: FirebaseFirestore,
    private val auth: AuthRepository,
) : TimetableRepository {
    private val mutex = Mutex()

    override fun observe(ownerUid: String): Flow<TimetableSnapshot> = callbackFlow {
        requireOwner(ownerUid)
        val listener = classes(ownerUid).addSnapshotListener(MetadataChanges.INCLUDE) { snapshot, error ->
            if (auth.currentUid() != ownerUid) {
                close()
            } else if (error != null) {
                close(mapFirestoreError(error, "Không tải được thời khóa biểu"))
            } else if (snapshot != null && !snapshot.metadata.hasPendingWrites()) {
                trySend(snapshot.toTimetable(ownerUid))
            }
        }
        awaitClose { listener.remove() }
    }

    override suspend fun save(
        ownerUid: String, draft: ClassSessionDraft, editingId: String?, title: String, expectedVersion: Long?,
    ) {
        mutex.withLock {
            requireOwner(ownerUid)
            if (editingId != null && editingId.isBlank()) {
                throw IllegalArgumentException("Mã ca học không hợp lệ")
            }
            DetectScheduleConflict.validate(draft)?.let { throw IllegalArgumentException(it) }
            try {
                val snapshot = classes(ownerUid).get(Source.SERVER).awaitResult()
                val current = snapshot.toTimetable(ownerUid)
                if (editingId != null && current.classes.none { it.id == editingId }) {
                    throw NoSuchElementException("Ca học không tồn tại hoặc chỉ đọc được dưới dạng lịch cũ")
                }
                val conflicts = DetectScheduleConflict.conflicts(draft, current, editingId)
                require(conflicts.isEmpty()) { "Trùng lịch với ${conflicts.size} ca học đã lưu" }

                val reference = if (editingId == null) events(ownerUid).document() else events(ownerUid).document(editingId)
                val data = FirestoreClassSessionMapper.toData(reference.id, draft, title) +
                    ("updatedAt" to FieldValue.serverTimestamp())
                requireOwner(ownerUid)
                if (editingId == null) {
                    reference.set(data + ("createdAt" to FieldValue.serverTimestamp())).awaitResult()
                } else {
                    val observed = snapshot.documents.first { it.id == editingId }.data
                    db.runTransaction { transaction ->
                        requireOwner(ownerUid)
                        val stored = transaction.get(reference)
                        check(stored.exists() && stored.data == observed) {
                            "Ca học đã thay đổi. Tải lại thời khóa biểu trước khi lưu."
                        }
                        check(stored.get("version") == expectedVersion) {
                            "Ca học đã thay đổi. Tải lại thời khóa biểu trước khi lưu."
                        }
                        val versionedData = if (expectedVersion == null) data
                            else data + ("version" to expectedVersion + 1)
                        transaction.update(reference, versionedData)
                    }.awaitResult()
                }
            } catch (error: FirebaseFirestoreException) {
                throw mapFirestoreError(error, "Không lưu được ca học")
            }
        }
    }

    override suspend fun delete(ownerUid: String, sessionId: String) {
        mutex.withLock {
            requireOwner(ownerUid)
            if (sessionId.isBlank()) {
                throw IllegalArgumentException("Mã ca học không hợp lệ")
            }
            try {
                val ref = events(ownerUid).document(sessionId)
                val row = ref.get(Source.SERVER).awaitResult()
                val current = FirestoreClassSessionMapper.fromDocuments(ownerUid, mapOf(sessionId to row.data.orEmpty()))
                if (current.classes.isEmpty()) throw NoSuchElementException("Ca học không tồn tại hoặc chỉ đọc được dưới dạng lịch cũ")
                requireOwner(ownerUid)
                ref.delete().awaitResult()
            } catch (error: FirebaseFirestoreException) {
                throw mapFirestoreError(error, "Không xóa được ca học")
            }
        }
    }

    private fun QuerySnapshot.toTimetable(uid: String): TimetableSnapshot =
        FirestoreClassSessionMapper.fromDocuments(uid, documents.associate { it.id to it.data.orEmpty() })
            .copy(fromCache = metadata.isFromCache)

    private fun events(uid: String) = db.collection("users").document(uid).collection("events")
    private fun classes(uid: String) = events(uid).whereEqualTo("type", "CLASS")

    private fun requireOwner(uid: String) {
        check(uid.isNotBlank() && auth.currentUid() == uid) { "Cần đăng nhập đúng tài khoản" }
    }

    private fun mapFirestoreError(error: FirebaseFirestoreException, fallback: String): IllegalStateException {
        val message = when (error.code) {
            FirebaseFirestoreException.Code.PERMISSION_DENIED -> "Bạn không có quyền truy cập thời khóa biểu này"
            FirebaseFirestoreException.Code.UNAUTHENTICATED -> "Phiên đăng nhập đã hết hạn. Vui lòng đăng nhập lại"
            FirebaseFirestoreException.Code.UNAVAILABLE,
            FirebaseFirestoreException.Code.DEADLINE_EXCEEDED -> "Không thể kết nối máy chủ. Kiểm tra mạng và thử lại"
            FirebaseFirestoreException.Code.NOT_FOUND -> "Ca học không tồn tại hoặc đã bị xóa"
            else -> error.localizedMessage ?: fallback
        }
        return IllegalStateException(message, error)
    }
}

private suspend fun <T> Task<T>.awaitResult(): T = suspendCancellableCoroutine { continuation ->
    addOnCompleteListener { task ->
        if (continuation.isActive) {
            if (task.isSuccessful) continuation.resume(task.result)
            else continuation.resumeWithException(task.exception ?: IllegalStateException("Firestore operation failed"))
        }
    }
}
