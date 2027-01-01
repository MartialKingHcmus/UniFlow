package vn.hcmus.uniflow.feature.learning.domain.usecase

import java.io.File
import java.io.IOException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import vn.hcmus.uniflow.core.model.DocumentRef
import vn.hcmus.uniflow.core.model.FileScope
import vn.hcmus.uniflow.feature.learning.domain.storage.LearningFileRepository
import vn.hcmus.uniflow.feature.learning.domain.storage.StorageErrorCodes
import vn.hcmus.uniflow.feature.learning.domain.storage.StorageException
import vn.hcmus.uniflow.feature.learning.domain.model.DocumentItem
import vn.hcmus.uniflow.feature.learning.domain.model.DocumentStatus
import vn.hcmus.uniflow.feature.learning.domain.model.LearningErrorCode
import vn.hcmus.uniflow.feature.learning.domain.model.LearningException
import vn.hcmus.uniflow.feature.learning.domain.model.ViewerContent
import vn.hcmus.uniflow.feature.learning.domain.model.ViewerException
import vn.hcmus.uniflow.feature.learning.domain.model.ViewerFailureReason
import vn.hcmus.uniflow.feature.learning.domain.model.ViewerKind
import vn.hcmus.uniflow.feature.learning.domain.model.ViewerLimits
import vn.hcmus.uniflow.feature.learning.domain.repository.DocumentRepository

data class PreparedDocument(
    val document: DocumentItem,
    val content: ViewerContent,
)

class PrepareDocumentForViewingUseCase(
    private val documentRepository: DocumentRepository,
    private val fileRepository: LearningFileRepository,
    private val pdfPageCountProvider: suspend (File) -> Result<Int>,
    private val maxTextBytes: Int = ViewerLimits.MAX_TEXT_PREVIEW_BYTES,
) {
    suspend operator fun invoke(documentId: String): Result<PreparedDocument> = try {
        prepare(documentId)
    } catch (error: IOException) {
        Result.failure(
            ViewerException(
                reason = ViewerFailureReason.UNAVAILABLE,
                message = "Không thể đọc bản sao tài liệu. Vui lòng thử lại.",
                cause = error,
            )
        )
    }

    private suspend fun prepare(documentId: String): Result<PreparedDocument> {
        if (documentId.isBlank()) {
            return Result.failure(
                ViewerException(
                    reason = ViewerFailureReason.NOT_FOUND,
                    message = "Mã tài liệu không hợp lệ.",
                )
            )
        }

        val document = documentRepository.get(documentId).getOrElse { error ->
            return Result.failure(mapLearningError(error))
        }

        if (document.status != DocumentStatus.READY) {
            return Result.failure(
                ViewerException(
                    reason = ViewerFailureReason.NOT_READY,
                    message = "Tài liệu chưa sẵn sàng để xem (trạng thái: ${document.status.name}).",
                )
            )
        }

        val ref = DocumentRef(
            documentId = document.documentId,
            storagePath = document.storagePath,
            scope = FileScope.PRIVATE,
        )
        val cachedFile = fileRepository.openToCache(ref).getOrElse { error ->
            return Result.failure(mapStorageError(error))
        }

        if (!cachedFile.isFile) throw IOException("Cached document is missing")

        val kind = detectViewerKind(document.mimeType, document.fileName)
        val content: ViewerContent = when (kind) {
            ViewerKind.PDF -> {
                if (cachedFile.length() == 0L) {
                    ViewerContent.Pdf(file = cachedFile, pageCount = 0)
                } else {
                    val pageCount = pdfPageCountProvider(cachedFile).getOrElse { error ->
                        if (error is CancellationException || error is IOException) throw error
                        return Result.failure(
                            error as? ViewerException ?: ViewerException(
                                reason = ViewerFailureReason.CORRUPT_PDF,
                                message = error.message ?: "Không thể đọc tệp PDF.",
                                cause = error,
                            )
                        )
                    }
                    ViewerContent.Pdf(file = cachedFile, pageCount = pageCount)
                }
            }

            ViewerKind.IMAGE -> ViewerContent.Image(file = cachedFile)

            ViewerKind.TEXT -> {
                val preview = withContext(Dispatchers.IO) {
                    cachedFile.inputStream().use { stream ->
                        readTextPreview(stream, maxBytes = maxTextBytes)
                    }
                }
                ViewerContent.Text(content = preview.content, truncated = preview.truncated)
            }

            ViewerKind.EXTERNAL -> ViewerContent.External(
                file = cachedFile,
                mimeType = document.mimeType,
                fileName = document.fileName,
            )
        }

        return Result.success(PreparedDocument(document = document, content = content))
    }

    private fun mapLearningError(error: Throwable): ViewerException {
        if (error is CancellationException || error is IOException) throw error
        val code = (error as? LearningException)?.code
        val reason = when (code) {
            LearningErrorCode.UNAUTHENTICATED -> ViewerFailureReason.UNAUTHENTICATED
            LearningErrorCode.PERMISSION_DENIED -> ViewerFailureReason.PERMISSION_DENIED
            LearningErrorCode.NOT_FOUND -> ViewerFailureReason.NOT_FOUND
            LearningErrorCode.INVALID_ARGUMENT -> ViewerFailureReason.NOT_READY
            LearningErrorCode.UNAVAILABLE,
            LearningErrorCode.RESOURCE_EXHAUSTED -> ViewerFailureReason.UNAVAILABLE
            null -> ViewerFailureReason.UNKNOWN
        }
        return ViewerException(
            reason = reason,
            message = error.message ?: "Không thể mở tài liệu.",
            cause = error,
        )
    }

    private fun mapStorageError(error: Throwable): ViewerException {
        if (error is CancellationException || error is IOException) throw error
        val code = (error as? StorageException)?.code
        val reason = when (code) {
            StorageErrorCodes.UNAUTHENTICATED -> ViewerFailureReason.UNAUTHENTICATED
            StorageErrorCodes.PERMISSION_DENIED -> ViewerFailureReason.PERMISSION_DENIED
            StorageErrorCodes.NOT_FOUND -> ViewerFailureReason.NOT_FOUND
            StorageErrorCodes.UNAVAILABLE,
            StorageErrorCodes.RESOURCE_EXHAUSTED -> ViewerFailureReason.UNAVAILABLE
            else -> ViewerFailureReason.UNKNOWN
        }
        return ViewerException(
            reason = reason,
            message = error.message ?: "Không thể tải tệp về bộ nhớ đệm.",
            cause = error,
        )
    }
}
