package vn.hcmus.uniflow.feature.learning.ui.state

import vn.hcmus.uniflow.feature.learning.domain.storage.UploadState

data class UploadItemUiState(
    val documentId: String,
    val fileName: String,
    val sizeBytes: Long,
    val mimeType: String,
    val state: UploadState,
)
