package vn.hcmus.uniflow.feature.performance.domain.usecase

import vn.hcmus.uniflow.feature.performance.domain.model.ConductEvidenceRef
import kotlin.math.max
import kotlin.math.roundToInt

data class SignedDownloadGrant(
    val signedUrl: String,
    val expiresAtIso: String,
    val contentType: String
)

interface EvidenceStorageGateway {
    suspend fun uploadEvidence(
        termId: String,
        entryId: String,
        fileName: String,
        webpBytes: ByteArray,
        contentType: String = "image/webp"
    ): Result<String>

    suspend fun requestDownloadUrl(
        documentId: String,
        versionId: String? = null,
        purpose: String = "PREVIEW"
    ): Result<SignedDownloadGrant> = Result.failure(
        UnsupportedOperationException("Download URL qua PoC 1 chưa được kích hoạt.")
    )
}

class UnavailableEvidenceStorageGateway : EvidenceStorageGateway {
    override suspend fun uploadEvidence(
        termId: String,
        entryId: String,
        fileName: String,
        webpBytes: ByteArray,
        contentType: String
    ): Result<String> = Result.failure(
        IllegalStateException(
            "Ảnh minh chứng đã nén WebP (${webpBytes.size / 1024} KB) và lưu cục bộ; " +
                "đồng bộ Signed URL lên Supabase Storage sẽ bật sau PoC 1."
        )
    )
}

object EvidenceImageSizing {
    const val DEFAULT_MAX_DIMENSION_PX = 1280
    const val TARGET_MAX_BYTES = 350 * 1024
    const val TIMESTAMP_DISCLAIMER = "Timestamp chỉ phục vụ ghi nhớ, không thay thế xác thực chính thức."

    fun computeScaledSize(width: Int, height: Int, maxDim: Int = DEFAULT_MAX_DIMENSION_PX): Pair<Int, Int> {
        if (width <= 0 || height <= 0) return 1 to 1
        val largest = max(width, height)
        if (largest <= maxDim) return width to height
        val scale = maxDim.toDouble() / largest.toDouble()
        return (width * scale).roundToInt().coerceAtLeast(1) to (height * scale).roundToInt().coerceAtLeast(1)
    }
}
