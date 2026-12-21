package vn.hcmus.uniflow.core.firebase

import android.net.Uri
import com.google.android.gms.tasks.Task
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.functions.FirebaseFunctions
import com.google.firebase.functions.FirebaseFunctionsException
import com.google.firebase.storage.FirebaseStorage
import com.google.firebase.storage.StorageMetadata
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.launch
import vn.hcmus.uniflow.core.model.*
import java.io.OutputStream
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

class FirebaseProjectFiles(private val projectId: String, private val uid: String,
    private val db: FirebaseFirestore, private val functions: FirebaseFunctions, private val storage: FirebaseStorage,
    private val auth: FirebaseAuth, private val downloadEndpoint: String, private val cacheDirectory: File,
    private val uploadEndpoint: String? = null) : ProjectFileRepository {
    private val documents get() = db.collection("projects").document(projectId).collection("documents")
    private fun session() { check(auth.currentUser?.uid == uid) { "Session changed" } }
    private suspend fun command(action: String, id: String, file: Map<String, Any?>? = null) {
        session()
        functions.projectCallable("projectFileCommand").apply { setTimeout(60, TimeUnit.SECONDS) }
            .call(mapOf("projectId" to projectId, "documentId" to id, "action" to action, "file" to file)).awaitFile()
        session()
    }
    override fun observe(): Flow<List<ProjectDocument>> = callbackFlow {
        session()
        val listener = documents.orderBy("createdAt").addSnapshotListener { snapshot, error ->
            if (auth.currentUser?.uid != uid) close(CancellationException("Session changed"))
            else if (error != null) close(error)
            else trySend(snapshot?.documents.orEmpty().map { document ->
                ProjectDocument(document.id, document.getString("fileName").orEmpty(), document.getString("mimeType").orEmpty(),
                    document.getLong("sizeBytes") ?: 0, document.getString("sha256").orEmpty(), document.getString("storagePath").orEmpty(),
                    document.getString("status").orEmpty(), document.getString("uploadedByUid").orEmpty())
            })
        }
        awaitClose { listener.remove() }
    }
    override suspend fun get(documentId: String): DocumentRef? {
        session()
        val document = documents.document(documentId).get().awaitFile()
        session()
        return if (document.exists() && document.getString("status") == "READY")
            DocumentRef(documentId, document.getString("storagePath").orEmpty(), FileScope.PROJECT) else null
    }
    override fun upload(input: ProjectFileInput): Flow<ProjectFileProgress> = flow {
        command("prepare", input.id, mapOf("fileName" to input.fileName, "mimeType" to input.mimeType,
            "sizeBytes" to input.sizeBytes, "sha256" to input.sha256))
        // A previous request may have uploaded successfully before its response was lost.
        try {
            command("finalize", input.id)
            emit(ProjectFileProgress.Ready)
            return@flow
        } catch (error: FirebaseFunctionsException) {
            if (error.code != FirebaseFunctionsException.Code.NOT_FOUND) throw error
        }
        if (uploadEndpoint != null) {
            uploadToSupabase(input).collect { emit(it) }
        } else {
          val path = "projectUploads/$projectId/${input.id}/${input.fileName}"
          callbackFlow<ProjectFileProgress.Uploading> {
            val task = storage.reference.child(path).putFile(Uri.fromFile(input.file),
                StorageMetadata.Builder().setContentType(input.mimeType).build())
            task.addOnProgressListener { trySend(ProjectFileProgress.Uploading(it.bytesTransferred, it.totalByteCount)) }
            task.addOnSuccessListener { close() }
            task.addOnFailureListener { close(it) }
            awaitClose { if (!task.isComplete) task.cancel() }
          }.conflate().collect { emit(it) }
        }
        emit(ProjectFileProgress.Verifying)
        command("finalize", input.id)
        emit(ProjectFileProgress.Ready)
    }.flowOn(Dispatchers.IO)
    override suspend fun delete(documentId: String) { command("delete", documentId) }

    private fun uploadToSupabase(input: ProjectFileInput): Flow<ProjectFileProgress.Uploading> = flow {
        session()
        val token = requireNotNull(auth.currentUser).getIdToken(false).awaitFile().token ?: error("Sign in required")
        session()
        val connection = URL("$uploadEndpoint?projectId=$projectId&documentId=${input.id}").openConnection() as HttpURLConnection
        connection.requestMethod = "POST"; connection.doOutput = true; connection.instanceFollowRedirects = false
        connection.connectTimeout = 15000; connection.readTimeout = 90000
        connection.setRequestProperty("Authorization", "Bearer $token")
        connection.setRequestProperty("Content-Type", input.mimeType)
        connection.setFixedLengthStreamingMode(input.sizeBytes)
        val cancellation = CoroutineScope(kotlinx.coroutines.currentCoroutineContext()).launch(start = CoroutineStart.UNDISPATCHED) {
            try { awaitCancellation() } finally { connection.disconnect() }
        }
        try {
            emit(ProjectFileProgress.Uploading(0, input.sizeBytes))
            input.file.inputStream().use { source -> connection.outputStream.use { output ->
                val buffer = ByteArray(65536); var sent = 0L
                while (true) {
                    kotlinx.coroutines.currentCoroutineContext().ensureActive(); session()
                    val count = source.read(buffer); if (count < 0) break
                    output.write(buffer, 0, count); sent += count
                    emit(ProjectFileProgress.Uploading(sent, input.sizeBytes))
                }
            } }
            val status = connection.responseCode
            if (status != 200) {
                val payload = connection.errorStream?.bufferedReader()?.use { it.readText().take(8192) }
                val code = runCatching { org.json.JSONObject(payload.orEmpty()).getJSONObject("error").getString("status") }.getOrNull()
                throw ProjectTransferException(runCatching {
                    FirebaseFunctionsException.Code.valueOf(code.orEmpty())
                }.getOrDefault(FirebaseFunctionsException.Code.UNAVAILABLE))
            }
            connection.inputStream.close(); session()
        } finally { cancellation.cancel(); connection.disconnect() }
    }

    override suspend fun download(documentId: String, destination: () -> OutputStream) = withContext(Dispatchers.IO) {
        session()
        val document = documents.document(documentId).get().awaitFile()
        check(document.getString("status") == "READY") { "File unavailable" }
        val size = requireNotNull(document.getLong("sizeBytes"))
        check(size in 1 until MAX_PROJECT_FILE_BYTES)
        val expectedHash = document.getString("sha256")
        val token = requireNotNull(auth.currentUser).getIdToken(false).awaitFile().token ?: error("Sign in required")
        session()
        val connection = URL("$downloadEndpoint?projectId=$projectId&documentId=$documentId").openConnection() as HttpURLConnection
        connection.instanceFollowRedirects = false
        connection.connectTimeout = 15000; connection.readTimeout = 60000
        connection.setRequestProperty("Authorization", "Bearer $token")
        val scratch = File.createTempFile("project-download-", ".tmp", cacheDirectory)
        val cancellation = CoroutineScope(kotlinx.coroutines.currentCoroutineContext()).launch(start = CoroutineStart.UNDISPATCHED) {
            try { awaitCancellation() } finally { connection.disconnect() }
        }
        try {
            check(connection.responseCode == 200) { "Download unavailable (${connection.responseCode})" }
            val hash = MessageDigest.getInstance("SHA-256"); var copied = 0L
            connection.inputStream.use { source -> scratch.outputStream().use { output ->
                val buffer = ByteArray(8192)
                while (true) {
                    kotlinx.coroutines.currentCoroutineContext().ensureActive()
                    val count = source.read(buffer); if (count < 0) break
                    copied += count; check(copied <= size && copied < MAX_PROJECT_FILE_BYTES)
                    hash.update(buffer, 0, count); output.write(buffer, 0, count)
                }
            } }
            check(copied == size && hash.digest().joinToString("") { "%02x".format(it) } == expectedHash) { "File verification failed" }
            session()
            scratch.inputStream().use { source -> destination().use { output ->
                val buffer = ByteArray(8192)
                while (true) {
                    kotlinx.coroutines.currentCoroutineContext().ensureActive()
                    val count = source.read(buffer); if (count < 0) break
                    output.write(buffer, 0, count)
                }
            } }
        } finally { cancellation.cancel(); connection.disconnect(); scratch.delete() }
    }
}

private suspend fun <T> Task<T>.awaitFile(): T = suspendCancellableCoroutine { continuation ->
    addOnSuccessListener { if (continuation.isActive) continuation.resume(it) }
    addOnFailureListener { if (continuation.isActive) continuation.resumeWithException(it) }
    addOnCanceledListener { continuation.cancel(CancellationException("Transfer cancelled")) }
}
