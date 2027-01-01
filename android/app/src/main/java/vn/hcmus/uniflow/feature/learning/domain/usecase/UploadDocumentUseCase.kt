package vn.hcmus.uniflow.feature.learning.domain.usecase

import java.io.InputStream
import java.util.Locale
import java.util.UUID
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withContext
import vn.hcmus.uniflow.core.model.DocumentRef
import vn.hcmus.uniflow.core.model.FileScope
import vn.hcmus.uniflow.feature.learning.domain.model.DocumentItem
import vn.hcmus.uniflow.feature.learning.domain.model.DocumentStatus
import vn.hcmus.uniflow.feature.learning.domain.model.LearningErrorCode
import vn.hcmus.uniflow.feature.learning.domain.model.LearningException
import vn.hcmus.uniflow.feature.learning.domain.repository.DocumentRepository
import vn.hcmus.uniflow.feature.learning.domain.storage.LearningFileRepository
import vn.hcmus.uniflow.feature.learning.domain.storage.StorageErrorCodes
import vn.hcmus.uniflow.feature.learning.domain.storage.UploadRequest
import vn.hcmus.uniflow.feature.learning.domain.storage.UploadState

data class UploadDocumentParams(
    val courseId: String,
    val ownerUid: String,
    val fileName: String,
    val mimeType: String,
    val sizeBytes: Long,
    val headBytes: ByteArray? = null,
    val openInputStream: () -> InputStream?,
    val existingDocumentId: String? = null,
)

data class UploadDocumentUpdate(
    val documentId: String,
    val state: UploadState,
)

class UploadDocumentUseCase(
    private val documentRepository: DocumentRepository,
    private val fileRepository: LearningFileRepository,
    private val clock: () -> Long = { System.currentTimeMillis() },
) {
    operator fun invoke(params: UploadDocumentParams): Flow<UploadDocumentUpdate> = flow {
        val documentId = params.existingDocumentId
            ?: "doc_${UUID.randomUUID().toString().replace("-", "")}"

        if (params.courseId.isBlank() || params.ownerUid.isBlank()) {
            emit(
                UploadDocumentUpdate(
                    documentId = documentId,
                    state = UploadState.Failed(
                        code = LearningErrorCode.INVALID_ARGUMENT.name,
                        message = "Thiếu thông tin môn học hoặc người dùng.",
                    ),
                )
            )
            return@flow
        }

        validateUpload(
            fileName = params.fileName,
            mimeType = params.mimeType,
            sizeBytes = params.sizeBytes,
            headBytes = params.headBytes,
        ).onFailure { error ->
            val code = (error as? LearningException)?.code?.name ?: LearningErrorCode.INVALID_ARGUMENT.name
            emit(
                UploadDocumentUpdate(
                    documentId = documentId,
                    state = UploadState.Failed(
                        code = code,
                        message = error.message ?: "Tệp không hợp lệ.",
                    ),
                )
            )
            return@flow
        }

        if (fileRepository.managesMetadata) {
            val request = UploadRequest(
                documentId = documentId,
                ownerUid = params.ownerUid,
                storagePath = "",
                fileName = params.fileName.trim(),
                mimeType = params.mimeType.trim().lowercase(Locale.ROOT),
                sizeBytes = params.sizeBytes,
                openInputStream = params.openInputStream,
                courseId = params.courseId,
            )
            fileRepository.upload(request).collect { emit(UploadDocumentUpdate(documentId, it)) }
            return@flow
        }

        val existingItem = if (params.existingDocumentId != null) {
            documentRepository.get(documentId).getOrNull()
        } else {
            null
        }
        val storagePath = existingItem?.storagePath
            ?: buildStoragePath(params.ownerUid, documentId, params.fileName, params.mimeType)
        val now = clock()
        val pendingItem = DocumentItem(
            documentId = documentId,
            ownerUid = params.ownerUid,
            courseId = params.courseId,
            fileName = params.fileName.trim(),
            storagePath = storagePath,
            mimeType = params.mimeType.trim().lowercase(Locale.ROOT),
            sizeBytes = params.sizeBytes,
            status = DocumentStatus.PENDING,
            version = existingItem?.version?.plus(1) ?: 1,
            createdAt = existingItem?.createdAt ?: now,
            updatedAt = now,
        )

        documentRepository.createPending(pendingItem).onFailure { error ->
            val code = (error as? LearningException)?.code?.name ?: StorageErrorCodes.UNAVAILABLE
            emit(
                UploadDocumentUpdate(
                    documentId = documentId,
                    state = UploadState.Failed(
                        code = code,
                        message = error.message ?: "Không thể khởi tạo metadata tài liệu.",
                    ),
                )
            )
            return@flow
        }

        var cleanupNeededOnCancel = true
        try {
            val request = UploadRequest(
                documentId = documentId,
                ownerUid = params.ownerUid,
                storagePath = storagePath,
                fileName = pendingItem.fileName,
                mimeType = pendingItem.mimeType,
                sizeBytes = params.sizeBytes,
                openInputStream = params.openInputStream,
            )

            fileRepository.upload(request).collect { uploadState ->
                when (uploadState) {
                    UploadState.Idle,
                    UploadState.Validating,
                    is UploadState.Progress -> {
                        emit(UploadDocumentUpdate(documentId, uploadState))
                    }

                    is UploadState.Failed -> {
                        cleanupNeededOnCancel = false
                        documentRepository.markFailed(documentId)
                        emit(UploadDocumentUpdate(documentId, uploadState))
                    }

                    UploadState.Cancelled -> {
                        cleanupNeededOnCancel = false
                        cleanupCancelledUpload(documentId, storagePath)
                        emit(UploadDocumentUpdate(documentId, UploadState.Cancelled))
                    }

                    is UploadState.Success -> {
                        cleanupNeededOnCancel = false
                        val markReadyResult = documentRepository.markReady(documentId, uploadState.sizeBytes)
                        markReadyResult.onSuccess {
                            emit(UploadDocumentUpdate(documentId, uploadState))
                        }.onFailure { error ->
                            documentRepository.markFailed(documentId)
                            val code = (error as? LearningException)?.code?.name ?: StorageErrorCodes.UNAVAILABLE
                            emit(
                                UploadDocumentUpdate(
                                    documentId = documentId,
                                    state = UploadState.Failed(
                                        code = code,
                                        message = error.message ?: "Không thể hoàn tất lưu metadata tài liệu.",
                                    ),
                                )
                            )
                        }
                    }
                }
            }
        } catch (ce: CancellationException) {
            if (cleanupNeededOnCancel) {
                withContext(NonCancellable) {
                    cleanupCancelledUpload(documentId, storagePath)
                }
            }
            throw ce
        }
    }.catch { error ->
        if (error is CancellationException) throw error
        val code = (error as? LearningException)?.code?.name ?: StorageErrorCodes.UNAVAILABLE
        emit(
            UploadDocumentUpdate(
                documentId = params.existingDocumentId ?: "",
                state = UploadState.Failed(
                    code = code,
                    message = error.message ?: "Tải tệp lên thất bại.",
                ),
            )
        )
    }

    private suspend fun cleanupCancelledUpload(documentId: String, storagePath: String) {
        fileRepository.delete(
            DocumentRef(
                documentId = documentId,
                storagePath = storagePath,
                scope = FileScope.PRIVATE,
            )
        )
        documentRepository.finalizeDelete(documentId)
    }

    private fun buildStoragePath(
        ownerUid: String,
        documentId: String,
        fileName: String,
        mimeType: String,
    ): String {
        val ext = fileName.substringAfterLast('.', missingDelimiterValue = "")
            .lowercase(Locale.ROOT)
            .ifBlank { extensionFromMime(mimeType) }
        val suffix = if (ext.isNotBlank()) ".$ext" else ""
        return "users/$ownerUid/documents/$documentId/original$suffix"
    }

    private fun extensionFromMime(mimeType: String): String {
        return when (mimeType.trim().lowercase(Locale.ROOT)) {
            "application/pdf" -> "pdf"
            "image/jpeg" -> "jpg"
            "image/png" -> "png"
            "text/plain" -> "txt"
            "text/csv", "text/comma-separated-values" -> "csv"
            "application/vnd.openxmlformats-officedocument.wordprocessingml.document" -> "docx"
            "application/vnd.openxmlformats-officedocument.presentationml.presentation" -> "pptx"
            "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet" -> "xlsx"
            else -> ""
        }
    }
}
