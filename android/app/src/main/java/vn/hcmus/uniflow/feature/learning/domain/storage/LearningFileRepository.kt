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
    val courseId: String? = null,
    val openInputStream: () -> InputStream?,
)

data class StoredFileInfo(
    val ref: DocumentRef,
    val sizeBytes: Long,
    val cachedFile: File?,
)

interface LearningFileRepository {
    val managesMetadata: Boolean get() = false

    fun upload(request: UploadRequest): Flow<UploadState>

    suspend fun get(ref: DocumentRef): Result<StoredFileInfo>

    suspend fun download(ref: DocumentRef): Result<File>

    suspend fun openToCache(ref: DocumentRef): Result<File>

    suspend fun openToCache(ref: DocumentRef, versionId: String?): Result<File> = openToCache(ref)

    suspend fun delete(ref: DocumentRef): Result<Unit>

    suspend fun delete(ref: DocumentRef, expectedVersion: Int): Result<Unit> = delete(ref)
}
