package vn.hcmus.uniflow.feature.learning.domain.usecase

import java.util.Locale
import vn.hcmus.uniflow.feature.learning.domain.model.ViewerKind

fun detectViewerKind(
    mimeType: String,
    fileName: String,
): ViewerKind {
    val normalizedMime = mimeType.trim().lowercase(Locale.ROOT)
    when {
        normalizedMime == "application/pdf" -> return ViewerKind.PDF
        normalizedMime == "image/jpeg" ||
            normalizedMime == "image/jpg" ||
            normalizedMime == "image/png" ||
            normalizedMime.startsWith("image/") -> return ViewerKind.IMAGE
        normalizedMime == "text/plain" -> return ViewerKind.TEXT
    }

    val ext = fileName.trim().substringAfterLast('.', missingDelimiterValue = "")
        .lowercase(Locale.ROOT)
    return when (ext) {
        "pdf" -> ViewerKind.PDF
        "jpg", "jpeg", "png", "webp" -> ViewerKind.IMAGE
        "txt" -> ViewerKind.TEXT
        else -> ViewerKind.EXTERNAL
    }
}
