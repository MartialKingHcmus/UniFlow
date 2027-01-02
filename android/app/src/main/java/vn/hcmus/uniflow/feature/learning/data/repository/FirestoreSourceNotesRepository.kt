package vn.hcmus.uniflow.feature.learning.data.repository

import com.google.firebase.firestore.FieldPath
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.MetadataChanges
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
import vn.hcmus.uniflow.feature.learning.domain.model.SourceNote
import vn.hcmus.uniflow.feature.learning.domain.model.resolveNoteSourceStatus
import vn.hcmus.uniflow.feature.learning.domain.repository.LearningRepository

class FirestoreSourceNotesRepository(
    firestore: FirebaseFirestore,
    private val ownerUid: String,
    private val currentUid: () -> String?,
) : LearningRepository {
    private val user = firestore.collection("users").document(ownerUid)
    private val notes = user.collection("notes")
    private val documents = user.collection("documents")

    @OptIn(ExperimentalCoroutinesApi::class)
    fun observe(courseId: String): Flow<Result<List<SourceNote>>> = observeNotes(courseId).flatMapLatest { result ->
        if (currentUid() != ownerUid) return@flatMapLatest flowOf(Result.failure(sessionChanged()))
        val saved = result.getOrElse { return@flatMapLatest flowOf(Result.failure(it)) }
        if (saved.isEmpty()) return@flatMapLatest flowOf(result)
        val sources = saved.map { it.source.documentId }.distinct().chunked(30)
        combine(sources.map(::observeSourceDocuments)) { batches ->
            if (currentUid() != ownerUid) {
                Result.failure(sessionChanged())
            } else {
                val byId = batches.fold(emptyMap<String, SourceDocument>()) { combined, batch -> combined + batch }
                Result.success(saved.map { note ->
                    val doc = byId[note.source.documentId]
                    note.copy(sourceStatus = resolveNoteSourceStatus(note.source.versionId, doc?.status, doc?.currentVersionId))
                })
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

    private fun observeNotes(courseId: String): Flow<Result<List<SourceNote>>> = callbackFlow {
        if (currentUid() != ownerUid) {
            trySend(Result.failure(sessionChanged()))
            close()
            return@callbackFlow
        }
        val listener = notes.whereEqualTo("courseId", courseId).addSnapshotListener { snapshot, error ->
            when {
                currentUid() != ownerUid -> {
                    trySend(Result.failure(sessionChanged()))
                    close()
                }
                error != null -> trySend(Result.failure(error))
                snapshot != null -> trySend(Result.success(
                    snapshot.documents.sortedByDescending { it.getTimestamp("updatedAt") }.mapNotNull { row ->
                        val documentId = row.getString("docId")?.takeIf { it.matches(Regex("[A-Za-z0-9_-]+")) }
                            ?: return@mapNotNull null
                        val versionId = row.getString("sourceVersionId") ?: return@mapNotNull null
                        val pageNumber = row.getLong("pageNumber")?.takeIf { it in 1..Int.MAX_VALUE }?.toInt()
                            ?: return@mapNotNull null
                        SourceNote(row.id, row.getString("title").orEmpty(), row.getString("body").orEmpty(),
                            NoteSource(documentId, versionId, pageNumber))
                    },
                ))
            }
        }
        awaitClose { listener.remove() }
    }

    suspend fun create(courseId: String, source: NoteSource, title: String, body: String): Result<Unit> = learningResult {
        if (currentUid() != ownerUid) throw sessionChanged()
        require(courseId.isNotBlank() && source.pageNumber > 0 && title.trim().length in 1..120 && body.trim().length in 1..20000)
        notes.document().set(mapOf(
            "ownerUid" to ownerUid,
            "courseId" to courseId,
            "docId" to source.documentId,
            "sourceVersionId" to source.versionId,
            "pageNumber" to source.pageNumber,
            "topic" to "",
            "title" to title.trim(),
            "body" to body.trim(),
            "status" to "UNRESOLVED",
            "version" to 1,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
        )).awaitLearning()
        if (currentUid() != ownerUid) throw sessionChanged()
    }

    override fun observeNoteCount(courseId: String): Flow<Result<Int>> =
        observeNotes(courseId).map { result -> result.map { it.size } }

    override fun observeQuizProgressPercent(courseId: String): Flow<Result<Int?>> = flowOf(Result.success(null))

    private fun sessionChanged() = LearningException(LearningErrorCode.UNAUTHENTICATED, "Phiên đăng nhập đã thay đổi.")
}
