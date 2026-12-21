package vn.hcmus.uniflow.core.model

import kotlinx.coroutines.flow.Flow
import java.io.File
import java.io.OutputStream

const val MAX_PROJECT_FILE_BYTES = 20L * 1024 * 1024

data class ProjectDocument(val id: String, val fileName: String, val mimeType: String, val sizeBytes: Long,
    val sha256: String, val storagePath: String, val status: String, val uploadedByUid: String)
data class ProjectFileInput(val id: String, val file: File, val fileName: String, val mimeType: String,
    val sizeBytes: Long, val sha256: String)
sealed interface ProjectFileProgress {
    data class Uploading(val bytes: Long, val total: Long) : ProjectFileProgress
    data object Verifying : ProjectFileProgress
    data object Ready : ProjectFileProgress
}

/** Additive project-scoped lifecycle. Personal FileRepository implementations stay compatible. */
interface ProjectFileRepository : FileRepository {
    fun observe(): Flow<List<ProjectDocument>>
    fun upload(input: ProjectFileInput): Flow<ProjectFileProgress>
    suspend fun delete(documentId: String)
    suspend fun download(documentId: String, destination: () -> OutputStream)
}
