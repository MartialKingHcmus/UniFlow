package vn.hcmus.uniflow.feature.learning.data.repository

import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.map
import vn.hcmus.uniflow.feature.learning.data.datasource.remote.awaitLearning
import vn.hcmus.uniflow.feature.learning.data.datasource.remote.learningResult
import vn.hcmus.uniflow.feature.learning.domain.model.DocumentItem
import vn.hcmus.uniflow.feature.learning.domain.model.DocumentStatus
import vn.hcmus.uniflow.feature.learning.domain.model.LearningErrorCode
import vn.hcmus.uniflow.feature.learning.domain.model.LearningException
import vn.hcmus.uniflow.feature.learning.domain.repository.DocumentRepository

class FirestoreLearningDocumentRepository(
    firestore: FirebaseFirestore,
    private val ownerUid: String,
    private val currentUid: () -> String?,
) : DocumentRepository {
    private val documents = firestore.collection("users").document(ownerUid).collection("documents")

    override fun observeReadyDocumentCount(courseId: String): Flow<Result<Int>> =
        observeReadyDocuments(courseId).map { it.map(List<DocumentItem>::size) }

    override fun observeReadyDocuments(courseId: String): Flow<Result<List<DocumentItem>>> = callbackFlow {
        if (currentUid() != ownerUid) {
            trySend(Result.failure(accountChanged()))
            close()
            return@callbackFlow
        }
        val listener = documents.whereEqualTo("courseId", courseId).addSnapshotListener { snapshot, error ->
            when {
                currentUid() != ownerUid -> {
                    trySend(Result.failure(accountChanged()))
                    close()
                }
                error != null -> trySend(Result.failure(error))
                snapshot != null -> {
                    trySend(Result.success(snapshot.documents.mapNotNull(::document)
                        .filter { it.status == DocumentStatus.READY }))
                }
            }
        }
        awaitClose { listener.remove() }
    }

    override suspend fun get(documentId: String): Result<DocumentItem> = learningResult {
        requireOwner()
        val snapshot = documents.document(documentId).get().awaitLearning()
        requireOwner()
        document(snapshot) ?: missingDocument()
    }

    override suspend fun getVersion(documentId: String, versionId: String): Result<DocumentItem> = learningResult {
        val parent = get(documentId).getOrThrow()
        if (parent.status != DocumentStatus.READY || !versionId.matches(Regex("v[1-9][0-9]*"))) missingDocument()
        val version = documents.document(documentId).collection("versions").document(versionId).get().awaitLearning()
        requireOwner()
        if (version.getString("ownerUid") != ownerUid || version.getString("status") != "READY") missingDocument()
        parent.copy(
            fileName = version.getString("fileName") ?: missingDocument(),
            mimeType = version.getString("mimeType") ?: missingDocument(),
            sizeBytes = version.getLong("sizeBytes") ?: missingDocument(),
            storagePath = version.getString("objectPath") ?: missingDocument(),
            sourceVersionId = versionId,
        )
    }

    private fun document(snapshot: DocumentSnapshot): DocumentItem? {
        val data = snapshot.data ?: return null
        if (data["provider"] != "SUPABASE" || data["ownerUid"] != ownerUid) return null
        val status = when (data["status"]) {
            "READY" -> DocumentStatus.READY
            "PENDING" -> DocumentStatus.PENDING
            "FAILED" -> DocumentStatus.FAILED
            "DELETING" -> DocumentStatus.DELETING
            else -> return null
        }
        return DocumentItem(
            documentId = snapshot.id,
            ownerUid = ownerUid,
            courseId = data["courseId"] as? String ?: "",
            fileName = data["fileName"] as? String ?: return null,
            storagePath = "users/${ownerUid}/docs/${snapshot.id}",
            mimeType = data["mimeType"] as? String ?: return null,
            sizeBytes = (data["sizeBytes"] as? Number)?.toLong() ?: return null,
            status = status,
            version = (data["version"] as? Number)?.toInt() ?: 1,
            createdAt = snapshot.getTimestamp("createdAt")?.toDate()?.time ?: 0L,
            updatedAt = snapshot.getTimestamp("updatedAt")?.toDate()?.time ?: 0L,
            sourceVersionId = data["currentVersionId"] as? String,
        )
    }

    private fun requireOwner() {
        if (currentUid() != ownerUid) throw accountChanged()
    }

    private fun accountChanged() = LearningException(LearningErrorCode.UNAUTHENTICATED, "Phiên đăng nhập đã thay đổi.")
    private fun missingDocument(): Nothing = throw LearningException(LearningErrorCode.NOT_FOUND, "Không tìm thấy tài liệu.")
    private fun serverManaged(): Result<Nothing> = Result.failure(
        LearningException(LearningErrorCode.PERMISSION_DENIED, "Thay đổi metadata này cần File API."),
    )

    override suspend fun createPending(item: DocumentItem): Result<DocumentItem> = serverManaged()
    override suspend fun markReady(documentId: String, sizeBytes: Long?): Result<DocumentItem> = serverManaged()
    override suspend fun markFailed(documentId: String): Result<DocumentItem> = serverManaged()
    override suspend fun rename(documentId: String, newFileName: String): Result<DocumentItem> = serverManaged()
    override suspend fun requestDelete(documentId: String): Result<DocumentItem> = serverManaged()
    override suspend fun finalizeDelete(documentId: String): Result<Unit> = serverManaged()
    override suspend fun hasExternalReferences(documentId: String): Result<Boolean> = serverManaged()
}
