package vn.hcmus.uniflow.feature.learning.data.repository

import java.io.File
import java.io.InputStream
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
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
    )

    private data class CacheKey(val uid: String, val documentId: String)

    private val storedEntries = ConcurrentHashMap<CacheKey, StoredEntry>()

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

        val docDir = documentCacheDir(key)
        if (corruptPdfProvider() && ref.storagePath.endsWith(".pdf", ignoreCase = true)) {
            val corruptFile = withContext(Dispatchers.IO) {
                docDir.mkdirs()
                File(docDir, CORRUPT_TEST_FILE_NAME).apply {
                    writeBytes("NOT_A_VALID_PDF_CORRUPT_CONTENT".toByteArray())
                }
            }
            return Result.success(corruptFile)
        }

        val cachedFromEntry = existingEntry?.file?.takeIf {
            it.exists() && it.name != CORRUPT_TEST_FILE_NAME
        }
        if (cachedFromEntry != null) {
            return Result.success(cachedFromEntry)
        }

        val existingDiskFile = withContext(Dispatchers.IO) {
            docDir.listFiles()
                ?.firstOrNull { it.isFile && it.name != CORRUPT_TEST_FILE_NAME && it.length() > 0L }
        }
        if (existingDiskFile != null) {
            storedEntries[key] = StoredEntry(
                ref = ref,
                ownerUid = currentUid,
                sizeBytes = existingDiskFile.length(),
                file = existingDiskFile,
            )
            return Result.success(existingDiskFile)
        }

        val assetStream = assetStreamProvider?.invoke(ref.storagePath)
            ?: return Result.failure(
                StorageException(
                    code = StorageErrorCodes.NOT_FOUND,
                    message = "Không tìm thấy tệp mẫu trong bộ nhớ đệm hoặc assets.",
                )
            )

        val fileName = ref.storagePath.substringAfterLast('/', "document.bin")
        val targetFile = File(docDir, fileName)
        val sizeBytes = withContext(Dispatchers.IO) {
            docDir.mkdirs()
            assetStream.use { input ->
                targetFile.outputStream().use { output ->
                    input.copyTo(output)
                }
            }
            targetFile.length()
        }
        storedEntries[key] = StoredEntry(
            ref = ref,
            ownerUid = currentUid,
            sizeBytes = sizeBytes,
            file = targetFile,
        )
        return Result.success(targetFile)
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
            documentCacheDir(key).deleteRecursively()
        }
        storedEntries.remove(key)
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
