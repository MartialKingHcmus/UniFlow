package vn.hcmus.uniflow.feature.academic.data.repository

import com.google.android.gms.tasks.Task
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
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
                close(error)
            } else if (snapshot != null && !snapshot.metadata.hasPendingWrites()) {
                trySend(snapshot.toTimetable(ownerUid))
            }
        }
        awaitClose { listener.remove() }
    }

    override suspend fun save(ownerUid: String, draft: ClassSessionDraft, editingId: String?) {
        mutex.withLock {
            requireOwner(ownerUid)
            DetectScheduleConflict.validate(draft)?.let { throw IllegalArgumentException(it) }
            val current = classes(ownerUid).get(Source.SERVER).awaitResult().toTimetable(ownerUid)
            if (editingId != null && current.classes.none { it.id == editingId }) {
                throw NoSuchElementException("Ca học không tồn tại hoặc chỉ đọc được dưới dạng lịch cũ")
            }
            val conflicts = DetectScheduleConflict.conflicts(draft, current, editingId)
            require(conflicts.isEmpty()) { "Trùng lịch với ${conflicts.size} ca học đã lưu" }

            val reference = if (editingId == null) events(ownerUid).document() else events(ownerUid).document(editingId)
            val data = FirestoreClassSessionMapper.toData(reference.id, draft) +
                ("updatedAt" to FieldValue.serverTimestamp())
            requireOwner(ownerUid)
            if (editingId == null) {
                reference.set(data + ("createdAt" to FieldValue.serverTimestamp())).awaitResult()
            } else {
                reference.update(data).awaitResult()
            }
        }
    }

    override suspend fun delete(ownerUid: String, sessionId: String) {
        mutex.withLock {
            requireOwner(ownerUid)
            val ref = events(ownerUid).document(sessionId)
            val row = ref.get(Source.SERVER).awaitResult()
            val current = FirestoreClassSessionMapper.fromDocuments(ownerUid, mapOf(sessionId to row.data.orEmpty()))
            if (current.classes.isEmpty()) throw NoSuchElementException("Ca học không tồn tại hoặc chỉ đọc được dưới dạng lịch cũ")
            requireOwner(ownerUid)
            ref.delete().awaitResult()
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
}

private suspend fun <T> Task<T>.awaitResult(): T = suspendCancellableCoroutine { continuation ->
    addOnCompleteListener { task ->
        if (continuation.isActive) {
            if (task.isSuccessful) continuation.resume(task.result)
            else continuation.resumeWithException(task.exception ?: IllegalStateException("Firestore operation failed"))
        }
    }
}
