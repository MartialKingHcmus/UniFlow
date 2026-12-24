package vn.hcmus.uniflow.feature.learning.data.datasource.local

import java.io.File
import vn.hcmus.uniflow.feature.learning.domain.model.ViewerFailureReason
import vn.hcmus.uniflow.feature.learning.domain.repository.ExternalDocumentOpener
import vn.hcmus.uniflow.feature.learning.domain.repository.ExternalOpenResult

/**
 * Placeholder opener until FileProvider is declared in AndroidManifest.xml (REQUEST #4).
 * Once FileProvider is configured, wrap [file] with FileProvider.getUriForFile(...) and
 * launch Intent(Intent.ACTION_VIEW) with FLAG_GRANT_READ_URI_PERMISSION, mapping
 * ActivityNotFoundException to ViewerFailureReason.NO_EXTERNAL_APP
 * ("Thiếu ứng dụng để mở loại tệp này").
 */
class AndroidExternalDocumentOpener : ExternalDocumentOpener {
    override fun open(
        file: File,
        mimeType: String,
        fileName: String,
    ): ExternalOpenResult {
        return ExternalOpenResult.Failed(
            reason = ViewerFailureReason.EXTERNAL_UNAVAILABLE,
            message = "Chưa thể mở bằng ứng dụng ngoài (cần cấu hình FileProvider).",
        )
    }
}
