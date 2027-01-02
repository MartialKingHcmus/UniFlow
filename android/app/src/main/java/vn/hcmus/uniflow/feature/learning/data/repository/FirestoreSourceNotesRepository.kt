package vn.hcmus.uniflow.feature.learning.data.repository

import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldPath
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.MetadataChanges
import com.google.firebase.firestore.Source
import java.util.UUID
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import vn.hcmus.uniflow.feature.learning.data.datasource.remote.awaitLearning
import vn.hcmus.uniflow.feature.learning.data.datasource.remote.learningResult
import vn.hcmus.uniflow.feature.learning.domain.model.LearningErrorCode
import vn.hcmus.uniflow.feature.learning.domain.model.LearningException
import vn.hcmus.uniflow.feature.learning.domain.model.NoteSource
import vn.hcmus.uniflow.feature.learning.domain.model.NoteUnderstanding
import vn.hcmus.uniflow.feature.learning.domain.model.SourceNote
import vn.hcmus.uniflow.feature.learning.domain.model.SourceNoteConflictException
import vn.hcmus.uniflow.feature.learning.domain.model.SourceNoteDraft
import vn.hcmus.uniflow.feature.learning.domain.model.SourceNotesSnapshot
import vn.hcmus.uniflow.feature.learning.domain.model.resolveNoteSourceStatus
import vn.hcmus.uniflow.feature.learning.domain.repository.LearningRepository

class FirestoreSourceNotesRepository(
    private val firestore: FirebaseFirestore,
    private val ownerUid: String,
    private val currentUid: () -> String?,
) : LearningRepository {
    internal val ownerSessionKey: String get() = ownerUid
    private val user = firestore.collection("users").document(ownerUid)
    private val notes = user.collection("notes")
    private val documents = user.collection("documents")

    fun observe(courseId: String): Flow<Result<List<SourceNote>>> =
        observeState(courseId).map { result -> result.map { it.notes } }

    @OptIn(ExperimentalCoroutinesApi::class)
    fun observeState(courseId: String): Flow<Result<SourceNotesSnapshot>> = observeNotes(courseId).flatMapLatest { result ->
        if (currentUid() != ownerUid) return@flatMapLatest flowOf(Result.failure(sessionChanged()))
        val saved = result.getOrElse { return@flatMapLatest flowOf(Result.failure(it)) }
        if (saved.notes.isEmpty()) return@flatMapLatest flowOf(result)
        val sources = saved.notes.map { it.source.documentId }.distinct().chunked(30)
        combine(sources.map(::observeSourceDocuments)) { batches ->
            if (currentUid() != ownerUid) {
                Result.failure(sessionChanged())
            } else {
                val byId = batches.fold(emptyMap<String, SourceDocument>()) { combined, batch -> combined + batch }
                Result.success(saved.copy(notes = saved.notes.map { note ->
                    val doc = byId[note.source.documentId]
                    note.copy(
                        sourceStatus = resolveNoteSourceStatus(note.source.versionId, doc?.status, doc?.currentVersionId),
                        currentSourceVersionId = doc?.currentVersionId,
                    )
                }))
            }
        }.onStart { emit(if (currentUid() == ownerUid) result else Result.failure(sessionChanged())) }
    }

    private data class SourceDocument(val status: String?, val currentVersionId: String?)

    // Read only the distinct source documents referenced by this course's notes.
    // A server-confirmed tombstone can be shown as deleted. Cache-only snapshots
    // (including initial empty snapshots) and read errors must not claim deletion.
    private fun observeSourceDocuments(ids: List<String>): Flow<Map<String, SourceDocument>> = callbackFlow {
        if (currentUid() != ownerUid) {
            trySend(emptyMap())
            close()
            return@callbackFlow
        }
        val listener = documents.whereIn(FieldPath.documentId(), ids)
            .addSnapshotListener(MetadataChanges.INCLUDE) { snapshot, error ->
                when {
                    currentUid() != ownerUid -> {
                        trySend(emptyMap())
                        close()
                    }
                    error != null || snapshot == null || snapshot.metadata.isFromCache -> trySend(emptyMap())
                    else -> trySend(snapshot.documents.mapNotNull { doc ->
                        if (doc.getString("ownerUid") != ownerUid || doc.getString("provider") != "SUPABASE") {
                            return@mapNotNull null
                        }
                        doc.id to SourceDocument(doc.getString("status"), doc.getString("currentVersionId"))
                    }.toMap())
                }
            }
        awaitClose { listener.remove() }
    }

    private fun observeNotes(courseId: String): Flow<Result<SourceNotesSnapshot>> = callbackFlow {
        if (currentUid() != ownerUid) {
            trySend(Result.failure(sessionChanged()))
            close()
            return@callbackFlow
        }
        val listener = notes.whereEqualTo("courseId", courseId)
            .addSnapshotListener(MetadataChanges.INCLUDE) { snapshot, error ->
                when {
                    currentUid() != ownerUid -> {
                        trySend(Result.failure(sessionChanged()))
                        close()
                    }
                    error != null -> trySend(Result.failure(error))
                    snapshot != null -> trySend(Result.success(SourceNotesSnapshot(
                        notes = snapshot.documents.mapNotNull(::parseNote),
                        fromCache = snapshot.metadata.isFromCache,
                        pendingSync = snapshot.metadata.hasPendingWrites(),
                    )))
                }
            }
        awaitClose { listener.remove() }
    }

    private fun parseNote(row: DocumentSnapshot): SourceNote? {
        if (row.getString("ownerUid") != ownerUid) return null
        val documentId = row.getString("docId")?.takeIf { it.matches(Regex("[A-Za-z0-9_-]+")) } ?: return null
        val versionId = row.getString("sourceVersionId") ?: return null
        val pageNumber = row.getLong("pageNumber")?.takeIf { it in 1..Int.MAX_VALUE }?.toInt() ?: return null
        val version = row.getLong("version")?.takeIf { it >= 1 } ?: return null
        val understanding = NoteUnderstanding.entries.find { it.name == row.getString("status") } ?: return null
        return SourceNote(
            id = row.id,
            title = row.getString("title").orEmpty(),
            body = row.getString("body").orEmpty(),
            source = NoteSource(documentId, versionId, pageNumber),
            topic = row.getString("topic").orEmpty(),
            understanding = understanding,
            version = version,
            updatedAtMillis = row.getTimestamp("updatedAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                ?.toDate()?.time ?: 0L,
            pendingSync = row.metadata.hasPendingWrites(),
        )
    }

    suspend fun create(courseId: String, source: NoteSource, title: String, body: String): Result<Unit> =
        create(courseId, source, SourceNoteDraft(title, body))

    suspend fun create(
        courseId: String,
        source: NoteSource,
        draft: SourceNoteDraft,
        noteId: String = UUID.randomUUID().toString(),
    ): Result<Unit> = learningResult {
        requireOwner()
        require(courseId.isNotBlank() && source.documentId.matches(Regex("[A-Za-z0-9_-]+")) &&
            source.versionId.matches(Regex("v[1-9][0-9]*")) && source.pageNumber > 0)
        requireId(noteId)
        val content = draft.validated()
        val ref = notes.document(noteId)
        try {
            // The caller retains noteId for the draft so a retry cannot create a second note.
            ref.set(mutableFields(content, 1L) + mapOf(
                "ownerUid" to ownerUid,
                "courseId" to courseId,
                "docId" to source.documentId,
                "sourceVersionId" to source.versionId,
                "pageNumber" to source.pageNumber,
                "createdAt" to FieldValue.serverTimestamp(),
            )).awaitLearning()
        } catch (error: FirebaseFirestoreException) {
            if (error.code != FirebaseFirestoreException.Code.PERMISSION_DENIED) throw error
            val existing = serverNote(noteId)
            // A previous acknowledged write may have completed as the screen left.
            // An identical create retry is success only for that exact owner, course and anchor.
            if (existing == null || existing.getString("courseId") != courseId ||
                parseNote(existing)?.let { it.version == 1L && it.source == source && it.toDraft() == content } != true) {
                if (existing?.exists() == true) throw SourceNoteConflictException()
                throw error
            }
        }
        requireOwner()
    }

    suspend fun update(noteId: String, expectedVersion: Long, draft: SourceNoteDraft): Result<Unit> = learningResult {
        requireOwner()
        requireId(noteId)
        require(expectedVersion in 1 until Long.MAX_VALUE)
        val content = draft.validated()
        try {
            // Direct update participates in Firebase's offline queue. Rules enforce
            // version = current + 1 and immutable course/owner/source fields at commit.
            notes.document(noteId).update(mutableFields(content, expectedVersion + 1)).awaitLearning()
        } catch (error: FirebaseFirestoreException) {
            if (error.code != FirebaseFirestoreException.Code.PERMISSION_DENIED) throw error
            val existing = serverNote(noteId)
            if (existing != null) {
                if (!existing.exists()) throw missingNote()
                val current = parseNote(existing)
                if (current != null && current.version == expectedVersion + 1 && current.toDraft() == content) {
                    // Same mutation already committed; safe to acknowledge the retry.
                } else if (current != null && current.version != expectedVersion) {
                    throw SourceNoteConflictException()
                } else throw error
            } else throw error
        }
        requireOwner()
    }

    suspend fun delete(noteId: String, expectedVersion: Long): Result<Unit> = learningResult {
        requireOwner()
        requireId(noteId)
        require(expectedVersion >= 1)
        // Destructive actions require an online transaction; never delete a newer
        // edit just because the confirmation was opened over a stale snapshot.
        firestore.runTransaction { transaction ->
            requireOwner()
            val ref = notes.document(noteId)
            val row = transaction.get(ref)
            if (!row.exists()) throw missingNote()
            if (row.getString("ownerUid") != ownerUid) throw sessionChanged()
            if (row.getLong("version") != expectedVersion) throw SourceNoteConflictException()
            transaction.delete(ref)
            Unit
        }.awaitLearning()
        requireOwner()
    }

    private fun mutableFields(draft: SourceNoteDraft, version: Long): Map<String, Any> = mapOf(
        "title" to draft.title,
        "body" to draft.body,
        "topic" to draft.topic,
        "status" to draft.understanding.name,
        "version" to version,
        "updatedAt" to FieldValue.serverTimestamp(),
    )

    private suspend fun serverNote(noteId: String): DocumentSnapshot? {
        requireOwner()
        val snapshot = try {
            notes.document(noteId).get(Source.SERVER).awaitLearning()
        } catch (_: FirebaseFirestoreException) {
            null
        }
        requireOwner()
        return snapshot
    }

    private fun requireId(noteId: String) = require(noteId.matches(Regex("[A-Za-z0-9_-]{1,128}")))
    private fun requireOwner() {
        if (currentUid() != ownerUid) throw sessionChanged()
    }
    private fun missingNote() = LearningException(LearningErrorCode.NOT_FOUND, "Không còn ghi chú này.")

    override fun observeNoteCount(courseId: String): Flow<Result<Int>> =
        observeNotes(courseId).map { result -> result.map { it.notes.size } }

    override fun observeQuizProgressPercent(courseId: String): Flow<Result<Int?>> = flowOf(Result.success(null))

    private fun sessionChanged() = LearningException(LearningErrorCode.UNAUTHENTICATED, "Phiên đăng nhập đã thay đổi.")
}
