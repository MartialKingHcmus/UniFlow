package vn.hcmus.uniflow.feature.learning.data.repository

import java.io.File
import java.io.InputStream
import java.io.IOException
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import vn.hcmus.uniflow.core.model.DocumentRef
import vn.hcmus.uniflow.core.model.FileScope
import vn.hcmus.uniflow.feature.learning.domain.model.DocumentLimits
import vn.hcmus.uniflow.feature.learning.domain.storage.LearningFileRepository
import vn.hcmus.uniflow.feature.learning.domain.storage.StorageErrorCodes
import vn.hcmus.uniflow.feature.learning.domain.storage.StorageException
import vn.hcmus.uniflow.feature.learning.domain.storage.StoredFileInfo
import vn.hcmus.uniflow.feature.learning.domain.storage.UploadRequest
import vn.hcmus.uniflow.feature.learning.domain.storage.UploadState

class FakeLearningFileRepository(
    private val cacheRootProvider: () -> File,
    private val uidProvider: () -> String,
    private val failUploadProvider: () -> Boolean = { false },
    private val failDeleteProvider: () -> Boolean = { false },
    private val stepDelayMsProvider: () -> Long = { DEFAULT_STEP_DELAY_MS },
    private val assetStreamProvider: ((storagePath: String) -> InputStream?)? = null,
    private val failOpenProvider: () -> Boolean = { false },
    private val missingFileProvider: () -> Boolean = { false },
    private val corruptPdfProvider: () -> Boolean = { false },
) : LearningFileRepository {

    private data class StoredEntry(
        val ref: DocumentRef,
        val ownerUid: String,
        val sizeBytes: Long,
        val file: File,
        val fromAsset: Boolean = false,
    )

    private data class CacheKey(val uid: String, val documentId: String)

    private val storedEntries = ConcurrentHashMap<CacheKey, StoredEntry>()
    private val cacheMutex = Mutex()

    override fun upload(request: UploadRequest): Flow<UploadState> = flow {
        emit(UploadState.Validating)

        val currentUid = uidProvider()
        if (currentUid.isBlank()) {
            emit(
                UploadState.Failed(
                    code = StorageErrorCodes.UNAUTHENTICATED,
                    message = "Phiên đăng nhập chưa sẵn sàng.",
                )
            )
            return@flow
        }
        val ref = DocumentRef(request.documentId, request.storagePath, FileScope.PRIVATE)
        val key = CacheKey(currentUid, request.documentId)
        if (request.ownerUid != currentUid || !isOwnedByUid(ref, currentUid) ||
            storedEntries[key]?.ref?.let { it != ref } == true
        ) {
            emit(
                UploadState.Failed(
                    code = StorageErrorCodes.PERMISSION_DENIED,
                    message = "Bạn không có quyền tải tệp vào đường dẫn này.",
                )
            )
            return@flow
        }
        if (request.documentId.isBlank() || request.storagePath.isBlank() || request.fileName.isBlank()) {
            emit(
                UploadState.Failed(
                    code = StorageErrorCodes.INVALID_ARGUMENT,
                    message = "Thông tin tệp tải lên không hợp lệ.",
                )
            )
            return@flow
        }

        if (request.sizeBytes > DocumentLimits.MAX_FILE_SIZE_BYTES) {
            emit(UploadState.Failed(StorageErrorCodes.INVALID_ARGUMENT, DocumentLimits.SIZE_ERROR))
            return@flow
        }
        val docDir = documentCacheDir(key)
        val targetFile = File(docDir, ref.storagePath.substringAfterLast('/'))

        try {
            val copiedBytes = withContext(Dispatchers.IO) {
                docDir.mkdirs()
                val stream = request.openInputStream()
                if (stream != null) {
                    stream.use { input ->
                        targetFile.outputStream().use { output ->
                            val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
                            var total = 0L
                            while (total <= DocumentLimits.MAX_FILE_SIZE_BYTES) {
                                val count = input.read(buffer)
                                if (count < 0) break
                                total += count
                                if (total <= DocumentLimits.MAX_FILE_SIZE_BYTES) output.write(buffer, 0, count)
                            }
                            total
                        }
                    }
                } else if (storedEntries[key]?.file == targetFile && targetFile.exists()) {
                    targetFile.length()
                } else {
                    -1L
                }
            }

            if (copiedBytes > DocumentLimits.MAX_FILE_SIZE_BYTES) {
                withContext(Dispatchers.IO) { docDir.deleteRecursively() }
                storedEntries.remove(key)
                emit(UploadState.Failed(StorageErrorCodes.INVALID_ARGUMENT, DocumentLimits.SIZE_ERROR))
                return@flow
            }

            if (copiedBytes <= 0L) {
                withContext(Dispatchers.IO) { docDir.deleteRecursively() }
                emit(
                    UploadState.Failed(
                        code = StorageErrorCodes.INVALID_ARGUMENT,
                        message = "Không đọc được nội dung tệp để tải lên.",
                    )
                )
                return@flow
            }

            val stepDelay = stepDelayMsProvider().coerceAtLeast(0L)
            for (percent in listOf(20, 45, 70)) {
                if (stepDelay > 0L) delay(stepDelay)
                emit(UploadState.Progress(percent))
            }

            if (failUploadProvider()) {
                withContext(Dispatchers.IO) { docDir.deleteRecursively() }
                storedEntries.remove(key)
                emit(
                    UploadState.Failed(
                        code = StorageErrorCodes.UNAVAILABLE,
                        message = "Không thể tải tệp lên. Vui lòng thử lại.",
                    )
                )
                return@flow
            }

            for (percent in listOf(90, 100)) {
                if (stepDelay > 0L) delay(stepDelay)
                emit(UploadState.Progress(percent))
            }

            if (uidProvider() != currentUid) {
                withContext(Dispatchers.IO) { docDir.deleteRecursively() }
                storedEntries.remove(key)
                emit(UploadState.Failed(StorageErrorCodes.PERMISSION_DENIED, "Tài khoản đã thay đổi."))
                return@flow
            }
            storedEntries[key] = StoredEntry(
                ref = ref,
                ownerUid = request.ownerUid,
                sizeBytes = copiedBytes,
                file = targetFile,
            )
            emit(UploadState.Success(storagePath = request.storagePath, sizeBytes = copiedBytes))
        } catch (ce: CancellationException) {
            withContext(NonCancellable + Dispatchers.IO) {
                docDir.deleteRecursively()
                storedEntries.remove(key)
            }
            throw ce
        }
    }

    override suspend fun get(ref: DocumentRef): Result<StoredFileInfo> {
        val entry = validateAccess(ref).getOrElse { return Result.failure(it) }
        return Result.success(
            StoredFileInfo(
                ref = entry.ref,
                sizeBytes = entry.sizeBytes,
                cachedFile = entry.file.takeIf { it.exists() },
            )
        )
    }

    override suspend fun download(ref: DocumentRef): Result<File> {
        val entry = validateAccess(ref).getOrElse { return Result.failure(it) }
        if (!entry.file.exists()) {
            return Result.failure(
                StorageException(
                    code = StorageErrorCodes.NOT_FOUND,
                    message = "Không tìm thấy tệp trong bộ nhớ đệm.",
                )
            )
        }
        return Result.success(entry.file)
    }

    override suspend fun openToCache(ref: DocumentRef): Result<File> {
        val currentUid = uidProvider()
        if (currentUid.isBlank()) {
            return Result.failure(
                StorageException(
                    code = StorageErrorCodes.UNAUTHENTICATED,
                    message = "Phiên đăng nhập chưa sẵn sàng.",
                )
            )
        }
        if (ref.documentId.isBlank() || ref.storagePath.isBlank()) {
            return Result.failure(
                StorageException(
                    code = StorageErrorCodes.INVALID_ARGUMENT,
                    message = "Tham chiếu tài liệu không hợp lệ.",
                )
            )
        }
        val key = CacheKey(currentUid, ref.documentId)
        val existingEntry = storedEntries[key]
        if ((existingEntry != null && (existingEntry.ownerUid != currentUid || existingEntry.ref != ref)) ||
            !isOwnedByUid(ref, currentUid)
        ) {
            return Result.failure(
                StorageException(
                    code = StorageErrorCodes.PERMISSION_DENIED,
                    message = "Bạn không có quyền truy cập tệp này.",
                )
            )
        }
        if (failOpenProvider()) {
            return Result.failure(
                StorageException(
                    code = StorageErrorCodes.UNAVAILABLE,
                    message = "Không thể mở tài liệu lúc này. Vui lòng thử lại.",
                )
            )
        }
        if (missingFileProvider()) {
            return Result.failure(
                StorageException(
                    code = StorageErrorCodes.NOT_FOUND,
                    message = "Không tìm thấy tệp tài liệu.",
                )
            )
        }

        return try {
            cacheMutex.withLock {
                withContext(Dispatchers.IO) {
                    checkCacheOwner(currentUid)
                    val docDir = documentCacheDir(key)
                    if (corruptPdfProvider() && ref.storagePath.endsWith(".pdf", ignoreCase = true)) {
                        val corruptFile = File(docDir, CORRUPT_TEST_FILE_NAME)
                        writeCacheFile("NOT_A_VALID_PDF_CORRUPT_CONTENT".byteInputStream(), corruptFile, currentUid)
                        return@withContext Result.success(corruptFile)
                    }

                    val entry = storedEntries[key]
                    if (entry != null && entry.file.isFile && entry.file.length() == entry.sizeBytes) {
                        return@withContext Result.success(entry.file)
                    }
                    if (entry != null && !entry.fromAsset) {
                        return@withContext Result.failure(
                            StorageException(
                                code = StorageErrorCodes.UNAVAILABLE,
                                message = "Bản sao của tệp tải lên bị thiếu hoặc chưa đầy đủ.",
                            )
                        )
                    }

                    val input = assetStreamProvider?.invoke(ref.storagePath) ?: return@withContext Result.failure(
                        StorageException(
                            code = StorageErrorCodes.NOT_FOUND,
                            message = "Không tìm thấy tệp mẫu trong bộ nhớ đệm hoặc assets.",
                        )
                    )
                    val target = File(docDir, ref.storagePath.substringAfterLast('/'))
                    val size = writeCacheFile(input, target, currentUid)
                    storedEntries[key] = StoredEntry(ref, currentUid, size, target, fromAsset = true)
                    Result.success(target)
                }
            }
        } catch (error: StorageException) {
            Result.failure(error)
        } catch (error: IOException) {
            Result.failure(
                StorageException(
                    code = StorageErrorCodes.UNAVAILABLE,
                    message = "Không thể đọc hoặc ghi tệp trong bộ nhớ đệm. Vui lòng thử lại.",
                    cause = error,
                )
            )
        }
    }

    private suspend fun writeCacheFile(input: InputStream, target: File, ownerUid: String): Long {
        var temp: File? = null
        try {
            val size = input.use { stream ->
                val directory = target.parentFile ?: throw IOException("Missing cache directory")
                if (!directory.isDirectory && !directory.mkdirs()) throw IOException("Cannot create cache directory")
                val pending = File.createTempFile(".download-", ".tmp", directory)
                temp = pending
                pending.outputStream().use { output -> stream.copyTo(output) }
            }
            currentCoroutineContext().ensureActive()
            checkCacheOwner(ownerUid)
            // A legacy, unverified file cannot become visible as a successful cache entry.
            if (target.exists() && !target.delete()) throw IOException("Cannot replace invalid cache file")
            if (!checkNotNull(temp).renameTo(target)) throw IOException("Cannot publish cache file")
            return size
        } finally {
            temp?.delete()
        }
    }

    private fun checkCacheOwner(ownerUid: String) {
        if (uidProvider() != ownerUid) {
            throw StorageException(StorageErrorCodes.PERMISSION_DENIED, "Tài khoản đã thay đổi.")
        }
    }

    override suspend fun delete(ref: DocumentRef): Result<Unit> {
        val currentUid = uidProvider()
        if (currentUid.isBlank()) {
            return Result.failure(
                StorageException(
                    code = StorageErrorCodes.UNAUTHENTICATED,
                    message = "Phiên đăng nhập chưa sẵn sàng.",
                )
            )
        }
        if (ref.documentId.isBlank()) {
            return Result.failure(
                StorageException(
                    code = StorageErrorCodes.INVALID_ARGUMENT,
                    message = "Mã tài liệu không hợp lệ.",
                )
            )
        }
        val key = CacheKey(currentUid, ref.documentId)
        val existing = storedEntries[key]
        if (!isOwnedByUid(ref, currentUid) || (existing != null && existing.ref != ref)) {
            return Result.failure(
                StorageException(
                    code = StorageErrorCodes.PERMISSION_DENIED,
                    message = "Bạn không có quyền xóa tệp này.",
                )
            )
        }
        if (failDeleteProvider()) {
            return Result.failure(
                StorageException(
                    code = StorageErrorCodes.UNAVAILABLE,
                    message = "Không thể xóa dữ liệu tệp lúc này. Vui lòng thử lại.",
                )
            )
        }
        withContext(Dispatchers.IO) {
            cacheMutex.withLock {
                documentCacheDir(key).deleteRecursively()
                storedEntries.remove(key)
            }
        }
        return Result.success(Unit)
    }

    private fun validateAccess(ref: DocumentRef): Result<StoredEntry> {
        val currentUid = uidProvider()
        if (currentUid.isBlank()) {
            return Result.failure(
                StorageException(
                    code = StorageErrorCodes.UNAUTHENTICATED,
                    message = "Phiên đăng nhập chưa sẵn sàng.",
                )
            )
        }
        if (ref.documentId.isBlank()) {
            return Result.failure(
                StorageException(
                    code = StorageErrorCodes.INVALID_ARGUMENT,
                    message = "Mã tài liệu không hợp lệ.",
                )
            )
        }
        if (!isOwnedByUid(ref, currentUid)) {
            return Result.failure(StorageException(StorageErrorCodes.PERMISSION_DENIED, "Không có quyền đọc tệp."))
        }
        val entry = storedEntries[CacheKey(currentUid, ref.documentId)]
            ?: return Result.failure(
                StorageException(
                    code = StorageErrorCodes.NOT_FOUND,
                    message = "Không tìm thấy tệp.",
                )
            )
        if (entry.ownerUid != currentUid || entry.ref != ref) {
            return Result.failure(
                StorageException(
                    code = StorageErrorCodes.PERMISSION_DENIED,
                    message = "Bạn không có quyền truy cập tệp này.",
                )
            )
        }
        return Result.success(entry)
    }

    private fun documentCacheDir(key: CacheKey): File =
        cacheRootProvider().resolve("documents").resolve(key.uid).resolve(key.documentId)

    private fun isOwnedByUid(ref: DocumentRef, uid: String): Boolean {
        if (ref.scope != FileScope.PRIVATE) return false
        val parts = ref.storagePath.split('/')
        return parts.size == 5 && parts[0] == "users" && parts[1] == uid &&
            parts[2] == "documents" && parts[3] == ref.documentId &&
            parts.all { it.isNotBlank() && it != "." && it != ".." &&
                it.none { ch -> ch == '\\' || ch.isISOControl() } }
    }

    companion object {
        const val DEFAULT_STEP_DELAY_MS: Long = 250L
        private const val CORRUPT_TEST_FILE_NAME = "corrupt_test.pdf"
    }
}
