package vn.hcmus.uniflow.core.storage

sealed interface UploadState {
    data object Idle : UploadState

    data object Validating : UploadState

    data class Progress(val percent: Int) : UploadState

    data class Success(
        val storagePath: String,
        val sizeBytes: Long,
    ) : UploadState

    data class Failed(
        val code: String,
        val message: String,
    ) : UploadState

    data object Cancelled : UploadState
}
