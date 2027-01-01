package vn.hcmus.uniflow.feature.learning.domain.model

import java.io.File

sealed interface ViewerContent {
    data class Pdf(
        val file: File,
        val pageCount: Int,
    ) : ViewerContent

    data class Image(
        val file: File,
    ) : ViewerContent

    data class Text(
        val content: String,
        val truncated: Boolean,
    ) : ViewerContent

    data class External(
        val file: File,
        val mimeType: String,
        val fileName: String,
    ) : ViewerContent
}

data class RenderSize(
    val widthPx: Int,
    val heightPx: Int,
)

data class TextPreviewResult(
    val content: String,
    val truncated: Boolean,
)

enum class ViewerFailureReason {
    NOT_FOUND,
    PERMISSION_DENIED,
    UNAUTHENTICATED,
    NOT_READY,
    CORRUPT_PDF,
    PASSWORD_PROTECTED_PDF,
    IMAGE_DECODE_FAILED,
    EXTERNAL_UNAVAILABLE,
    NO_EXTERNAL_APP,
    UNAVAILABLE,
    UNKNOWN,
}

class ViewerException(
    val reason: ViewerFailureReason,
    override val message: String,
    cause: Throwable? = null,
) : Exception(message, cause)
