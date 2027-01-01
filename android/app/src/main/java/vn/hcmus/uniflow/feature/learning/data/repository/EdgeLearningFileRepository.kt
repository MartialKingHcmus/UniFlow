package vn.hcmus.uniflow.feature.learning.data.repository

import java.io.File
import java.security.MessageDigest
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import vn.hcmus.uniflow.core.model.DocumentRef
import vn.hcmus.uniflow.feature.learning.data.datasource.remote.FileUploadIntent
import vn.hcmus.uniflow.feature.learning.data.datasource.remote.LearningFilesApi
import vn.hcmus.uniflow.feature.learning.data.datasource.remote.learningResult
import vn.hcmus.uniflow.feature.learning.domain.repository.DocumentRepository
import vn.hcmus.uniflow.feature.learning.domain.storage.LearningFileRepository
import vn.hcmus.uniflow.feature.learning.domain.storage.StorageException
import vn.hcmus.uniflow.feature.learning.domain.storage.StoredFileInfo
import vn.hcmus.uniflow.feature.learning.domain.storage.UploadRequest
import vn.hcmus.uniflow.feature.learning.domain.storage.UploadState

internal class EdgeLearningFileRepository(
    private val ownerUid: String,
    private val currentUid: () -> String?,
    private val cacheDir: File,
    private val documents: DocumentRepository,
    private val api: LearningFilesApi,
) : LearningFileRepository {
    private class Attempt {
        val lock = Mutex()
        var intent: FileUploadIntent? = null
        var bytesUploaded = false
        var complete = false
    }

    private val attempts = ConcurrentHashMap<String, Attempt>()
    override val managesMetadata = true

    override fun upload(request: UploadRequest): Flow<UploadState> = flow {
        emit(UploadState.Validating)
        try {
            requireOwner()
            require(request.ownerUid == ownerUid)
            val attempt = attempts.getOrPut(request.documentId) { Attempt() }
            attempt.lock.withLock {
                requireOwner()
                val intent = if (attempt.bytesUploaded) checkNotNull(attempt.intent) else {
                    uploadBytes(request, attempt) { emit(UploadState.Progress(it)) }
                }
                if (!attempt.complete) {
                    requireOwner()
                    emit(UploadState.Progress(90))
                    api.finalize(intent, "${request.documentId}-finalize")
                    attempt.complete = true
                }
                requireOwner()
                emit(UploadState.Success(intent.objectPath, request.sizeBytes))
                attempts.remove(request.documentId, attempt)
            }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: Exception) {
            val storageError = error as? StorageException
            emit(UploadState.Failed(storageError?.code ?: "UNAVAILABLE",
                storageError?.message ?: "Không thể tải tài liệu lên. Hãy thử lại."))
        }
    }.flowOn(Dispatchers.IO)

    private suspend fun uploadBytes(request: UploadRequest, attempt: Attempt, progress: suspend (Int) -> Unit): FileUploadIntent {
        val temporary = File.createTempFile("learning-upload-", ".tmp", cacheDir)
        try {
            val digest = MessageDigest.getInstance("SHA-256")
            val input = request.openInputStream() ?: throw StorageException("NOT_FOUND", "Không thể đọc tệp.")
            input.use {
                temporary.outputStream().use { output ->
                    val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
                    var copied = 0L
                    while (true) {
                        currentCoroutineContext().ensureActive()
                        val count = input.read(buffer)
                        if (count < 0) break
                        copied += count
                        if (copied > request.sizeBytes) throw StorageException("INVALID_ARGUMENT", "Kích thước tệp đã thay đổi.")
                        digest.update(buffer, 0, count)
                        output.write(buffer, 0, count)
                    }
                    if (copied != request.sizeBytes) throw StorageException("INVALID_ARGUMENT", "Kích thước tệp đã thay đổi.")
                }
            }
            requireOwner()
            val sha256 = digest.digest().joinToString("") { "%02x".format(it.toInt() and 0xff) }
            val intent = api.reserve(request, sha256, "${request.documentId}-upload")
            attempt.intent = intent
            progress(35)
            requireOwner()
            api.upload(intent, temporary, request.mimeType)
            attempt.bytesUploaded = true
            return intent
        } finally {
            temporary.delete()
        }
    }

    override suspend fun get(ref: DocumentRef): Result<StoredFileInfo> = learningResult {
        requireOwner()
        val document = documents.get(ref.documentId).getOrThrow()
        requireOwner()
        StoredFileInfo(ref, document.sizeBytes, null)
    }

    override suspend fun download(ref: DocumentRef): Result<File> = openToCache(ref)
    override suspend fun openToCache(ref: DocumentRef): Result<File> = openToCache(ref, null)

    override suspend fun openToCache(ref: DocumentRef, versionId: String?): Result<File> = withContext(Dispatchers.IO) {
        learningResult {
            requireOwner()
            val document = if (versionId == null) documents.get(ref.documentId).getOrThrow()
                else documents.getVersion(ref.documentId, versionId).getOrThrow()
            val version = document.sourceVersionId ?: throw StorageException("NOT_FOUND", "Chưa có phiên bản tài liệu.")
            require(listOf(ownerUid, ref.documentId, version).all { it.matches(Regex("[A-Za-z0-9_-]+")) })
            val directory = File(cacheDir, "learning/$ownerUid/${ref.documentId}/$version")
            check(directory.isDirectory || directory.mkdirs() || directory.isDirectory)
            val suffix = document.fileName.substringAfterLast('.', "").takeIf { it.matches(Regex("[A-Za-z0-9]{1,12}")) }
                ?: "bin"
            val target = File(directory, "document.$suffix")
            requireOwner()
            if (!target.isFile || target.length() != document.sizeBytes) {
                val temporary = File.createTempFile("download-", ".tmp", directory)
                try {
                    api.download(ref.documentId, version, temporary, document.sizeBytes)
                    requireOwner()
                    check(temporary.renameTo(target) || target.length() == document.sizeBytes)
                } finally {
                    temporary.delete()
                }
            }
            requireOwner()
            target
        }
    }

    override suspend fun delete(ref: DocumentRef): Result<Unit> = learningResult {
        delete(ref, documents.get(ref.documentId).getOrThrow().version).getOrThrow()
    }

    override suspend fun delete(ref: DocumentRef, expectedVersion: Int): Result<Unit> = withContext(Dispatchers.IO) {
        learningResult {
            requireOwner()
            api.delete(ref.documentId, expectedVersion, "${ref.documentId}-delete-$expectedVersion")
            requireOwner()
        }
    }

    private suspend fun requireOwner() {
        currentCoroutineContext().ensureActive()
        if (currentUid() != ownerUid) throw StorageException("UNAUTHENTICATED", "Phiên đăng nhập đã thay đổi.")
    }
}
