package vn.hcmus.uniflow.feature.learning.data.repository

import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import vn.hcmus.uniflow.feature.learning.data.datasource.remote.awaitLearning
import vn.hcmus.uniflow.feature.learning.data.datasource.remote.learningResult
import vn.hcmus.uniflow.feature.learning.domain.model.LearningErrorCode
import vn.hcmus.uniflow.feature.learning.domain.model.LearningException
import vn.hcmus.uniflow.feature.learning.domain.model.NoteSource
import vn.hcmus.uniflow.feature.learning.domain.model.SourceNote
import vn.hcmus.uniflow.feature.learning.domain.repository.LearningRepository

class FirestoreSourceNotesRepository(
    firestore: FirebaseFirestore,
    private val ownerUid: String,
    private val currentUid: () -> String?,
) : LearningRepository {
    private val notes = firestore.collection("users").document(ownerUid).collection("notes")

    fun observe(courseId: String): Flow<Result<List<SourceNote>>> = callbackFlow {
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
                        val documentId = row.getString("docId") ?: return@mapNotNull null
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
        observe(courseId).map { result -> result.map { it.size } }

    override fun observeQuizProgressPercent(courseId: String): Flow<Result<Int?>> = flowOf(Result.success(null))

    private fun sessionChanged() = LearningException(LearningErrorCode.UNAUTHENTICATED, "Phiên đăng nhập đã thay đổi.")
}
