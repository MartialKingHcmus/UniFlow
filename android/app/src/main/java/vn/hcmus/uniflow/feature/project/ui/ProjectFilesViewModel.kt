package vn.hcmus.uniflow.feature.project.ui

import android.app.Application
import android.net.Uri
import android.provider.OpenableColumns
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.functions.FirebaseFunctionsException
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import vn.hcmus.uniflow.R
import vn.hcmus.uniflow.core.firebase.FirebaseServices
import vn.hcmus.uniflow.core.model.*
import vn.hcmus.uniflow.feature.project.domain.ProjectFileInputValidation
import vn.hcmus.uniflow.feature.project.domain.ProjectFileInputException
import vn.hcmus.uniflow.feature.project.domain.ProjectFileInputIssue
import java.io.File
import java.security.MessageDigest
import java.util.UUID

data class ProjectFilesState(val documents: List<ProjectDocument> = emptyList(), val loading: Boolean = true,
    val busy: Boolean = false, val verifying: Boolean = false, val bytes: Long = 0, val total: Long = 0,
    val error: Int? = null, val message: Int? = null, val canRetry: Boolean = false, val readFailed: Boolean = false)

class ProjectFilesViewModel(application: Application, private val uid: String,
    private val repository: ProjectFileRepository,
    private val sessionUid: () -> String? = { FirebaseServices.authRepository.currentUid() }) : AndroidViewModel(application) {
    private val mutable = MutableStateFlow(ProjectFilesState())
    val state = mutable.asStateFlow()
    private var transfer: Job? = null
    private var cached: ProjectFileInput? = null
    init { viewModelScope.launch {
        repository.observe().catch { mutable.update { it.copy(documents = emptyList(), loading = false, readFailed = true) } }
            .collect { rows -> mutable.update { it.copy(documents = rows, loading = false, readFailed = false) } }
    } }
    fun upload(uri: Uri, documentId: String = UUID.randomUUID().toString()) {
        if (mutable.value.busy) return
        cached?.file?.delete(); cached = null
        mutable.update { it.copy(busy = true, error = null, message = null, bytes = 0, total = 0, canRetry = false) }
        transfer = viewModelScope.launch {
            try {
                check(sessionUid() == uid)
                val input = capture(uri, documentId)
                cached?.file?.delete(); cached = input
                send(input)
            } catch (error: CancellationException) { mutable.update { it.copy(message = R.string.p1_file_cancelled, canRetry = cached != null) }; throw error }
            catch (error: Exception) { mutable.update { it.copy(error = message(error), canRetry = cached != null) } }
            finally { mutable.update { it.copy(busy = false, verifying = false) } }
        }
    }
    fun retry() {
        val input = cached ?: return
        if (mutable.value.busy) return
        mutable.update { it.copy(busy = true, error = null, message = null, bytes = 0, total = input.sizeBytes) }
        transfer = viewModelScope.launch {
            try { send(input) }
            catch (error: CancellationException) { mutable.update { it.copy(message = R.string.p1_file_cancelled, canRetry = cached != null) }; throw error }
            catch (error: Exception) { mutable.update { it.copy(error = message(error), canRetry = true) } }
            finally { mutable.update { it.copy(busy = false, verifying = false) } }
        }
    }
    private suspend fun send(input: ProjectFileInput) {
        repository.upload(input).collect { progress -> when (progress) {
            is ProjectFileProgress.Uploading -> mutable.update { it.copy(bytes = progress.bytes, total = progress.total) }
            ProjectFileProgress.Verifying -> mutable.update { it.copy(verifying = true) }
            ProjectFileProgress.Ready -> {
                input.file.delete(); cached = null
                mutable.update { it.copy(message = R.string.p1_file_ready, canRetry = false) }
            }
        } }
    }
    fun cancel() { if (!mutable.value.verifying) transfer?.cancel() }
    fun delete(document: ProjectDocument) = action {
        repository.delete(document.id)
        if (cached?.id == document.id) { cached?.file?.delete(); cached = null }
        mutable.update { it.copy(message = R.string.p1_file_deleted, canRetry = cached != null) }
    }
    fun download(documentId: String, destination: Uri) = action {
        repository.download(documentId) {
            requireNotNull(getApplication<Application>().contentResolver.openOutputStream(destination, "wt"))
        }
        mutable.update { it.copy(message = R.string.p1_export_success) }
    }
    private fun action(block: suspend () -> Unit) {
        if (mutable.value.busy) return
        mutable.update { it.copy(busy = true, error = null, message = null, bytes = 0, total = 0) }
        transfer = viewModelScope.launch {
            try { block() }
            catch (error: CancellationException) { mutable.update { it.copy(message = R.string.p1_file_cancelled) }; throw error }
            catch (error: Exception) { mutable.update { it.copy(error = message(error)) } }
            finally { mutable.update { it.copy(busy = false) } }
        }
    }
    private suspend fun capture(uri: Uri, documentId: String): ProjectFileInput = withContext(Dispatchers.IO) {
        val context = getApplication<Application>(); val resolver = context.contentResolver
        val name = resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use {
            if (it.moveToFirst()) it.getString(0) else null
        } ?: error("Filename unavailable")
        val mime = ProjectFileInputValidation.mimeType(name)
        val namespace = MessageDigest.getInstance("SHA-256").digest(uid.toByteArray()).joinToString("") { "%02x".format(it) }
        val directory = File(context.cacheDir, "project-upload-$namespace").apply { mkdirs() }
        directory.listFiles()?.filter { it.name.startsWith("upload-") && it.lastModified() < System.currentTimeMillis() - 86400000L }
            ?.forEach { it.delete() }
        val file = File.createTempFile("upload-", ".tmp", directory)
        try {
            var size = 0L; val hash = MessageDigest.getInstance("SHA-256")
            requireNotNull(resolver.openInputStream(uri)).use { input -> file.outputStream().use { output ->
                val buffer = ByteArray(8192)
                while (true) {
                    currentCoroutineContext().ensureActive()
                    val count = input.read(buffer); if (count < 0) break
                    size += count; ProjectFileInputValidation.size(size, complete = false)
                    hash.update(buffer, 0, count); output.write(buffer, 0, count)
                }
            } }
            ProjectFileInputValidation.size(size)
            ProjectFileInput(documentId, file, name, mime, size, hash.digest().joinToString("") { "%02x".format(it) })
        } catch (error: Exception) { file.delete(); throw error }
    }
    private fun message(error: Exception): Int {
        if (error is ProjectFileInputException) return when (error.issue) {
            ProjectFileInputIssue.NAME -> R.string.p1_file_invalid_name
            ProjectFileInputIssue.TYPE -> R.string.p1_file_unsupported
            ProjectFileInputIssue.EMPTY -> R.string.p1_file_empty
            ProjectFileInputIssue.TOO_LARGE -> R.string.p1_file_too_large
        }
        val code = (error as? FirebaseFunctionsException)?.code ?: (error as? vn.hcmus.uniflow.core.firebase.ProjectTransferException)?.code
        if (code == FirebaseFunctionsException.Code.PERMISSION_DENIED) return R.string.p1_file_permission
        if (code == FirebaseFunctionsException.Code.UNAUTHENTICATED) return R.string.message_auth_expired
        if (error is java.io.FileNotFoundException || error is SecurityException) return R.string.p1_file_unreadable
        return if (code == FirebaseFunctionsException.Code.FAILED_PRECONDITION) R.string.p1_file_in_use else if (error is IllegalArgumentException ||
        (code == FirebaseFunctionsException.Code.INVALID_ARGUMENT))
        R.string.p1_file_invalid else R.string.p1_file_failed
    }
    override fun onCleared() { transfer?.cancel(); cached?.file?.delete(); super.onCleared() }
}
