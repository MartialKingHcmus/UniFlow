package vn.hcmus.uniflow.feature.learning.domain.storage

import java.io.File
import java.io.InputStream
import kotlinx.coroutines.flow.Flow
import vn.hcmus.uniflow.core.model.DocumentRef

data class UploadRequest(
    val documentId: String,
    val ownerUid: String,
    val storagePath: String,
    val fileName: String,
    val mimeType: String,
    val sizeBytes: Long,
    val openInputStream: () -> InputStream?,
)

data class StoredFileInfo(
    val ref: DocumentRef,
    val sizeBytes: Long,
    val cachedFile: File?,
)

interface LearningFileRepository {
    fun upload(request: UploadRequest): Flow<UploadState>

    suspend fun get(ref: DocumentRef): Result<StoredFileInfo>

    suspend fun download(ref: DocumentRef): Result<File>

    suspend fun openToCache(ref: DocumentRef): Result<File>

    suspend fun delete(ref: DocumentRef): Result<Unit>
}
