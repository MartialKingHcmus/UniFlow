package vn.hcmus.uniflow.feature.learning.domain.repository

import java.io.File
import vn.hcmus.uniflow.feature.learning.domain.model.ViewerFailureReason

sealed interface ExternalOpenResult {
    data object Opened : ExternalOpenResult

    data class Failed(
        val reason: ViewerFailureReason,
        val message: String,
    ) : ExternalOpenResult
}

interface ExternalDocumentOpener {
    fun open(file: File, mimeType: String, fileName: String): ExternalOpenResult
}
