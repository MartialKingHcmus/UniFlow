package vn.hcmus.uniflow.feature.project.domain

import vn.hcmus.uniflow.core.model.MAX_PROJECT_FILE_BYTES
import java.util.Locale

enum class ProjectFileInputIssue { NAME, TYPE, EMPTY, TOO_LARGE }
class ProjectFileInputException(val issue: ProjectFileInputIssue) : IllegalArgumentException(issue.name)

object ProjectFileInputValidation {
    fun mimeType(name: String): String {
        if (name.length !in 1..160 || name.lastIndexOf('.') <= 0 || name != name.trim() ||
            name.any { it == '/' || it == '\\' || it.code < 32 || it.code == 127 }) {
            throw ProjectFileInputException(ProjectFileInputIssue.NAME)
        }
        return when (name.substringAfterLast('.', "").lowercase(Locale.ROOT)) {
            "pdf" -> "application/pdf"; "txt" -> "text/plain"; "png" -> "image/png"; "jpg", "jpeg" -> "image/jpeg"
            "webp" -> "image/webp"; "zip" -> "application/zip"
            "docx" -> "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
            "xlsx" -> "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
            "pptx" -> "application/vnd.openxmlformats-officedocument.presentationml.presentation"
            else -> throw ProjectFileInputException(ProjectFileInputIssue.TYPE)
        }
    }
    fun size(bytes: Long, complete: Boolean = true) {
        if (bytes >= MAX_PROJECT_FILE_BYTES) throw ProjectFileInputException(ProjectFileInputIssue.TOO_LARGE)
        if (bytes < 0 || complete && bytes == 0L) throw ProjectFileInputException(ProjectFileInputIssue.EMPTY)
    }
}
