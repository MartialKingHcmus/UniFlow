package vn.hcmus.uniflow.feature.performance.domain.usecase

import vn.hcmus.uniflow.feature.performance.domain.model.CurriculumDraftItem

data class PageRangeSpec(
    val start: Int,
    val end: Int
)

data class CurriculumAiDraftResponse(
    val items: List<CurriculumDraftItem>,
    val warnings: List<String> = emptyList(),
    val sourceFileId: String? = null,
    val fallbackNote: String? = null
)

/**
 * Draft Edge AI extraction boundary for `17` PDF/Image curriculum imports
 * (`POST /v1/ai/curriculum-extract` — NOT deployed on Cloud yet; PR #34 only contains Tutor PoC 3
 * fixtures). Future hosted integration should pass authenticated private [docId]/[versionId] refs.
 * CSV parsing remains 100% offline in [ImportCurriculumUseCase].
 */
interface CurriculumAiExtractor {
    suspend fun extractFromDocument(
        fileName: String,
        mimeType: String,
        bytes: ByteArray,
        majorHint: String? = null,
        cohortHint: String? = null,
        docId: String? = null,
        versionId: String? = null
    ): Result<CurriculumAiDraftResponse>
}

class UnavailableCurriculumAiExtractor : CurriculumAiExtractor {
    override suspend fun extractFromDocument(
        fileName: String,
        mimeType: String,
        bytes: ByteArray,
        majorHint: String?,
        cohortHint: String?,
        docId: String?,
        versionId: String?
    ): Result<CurriculumAiDraftResponse> = Result.failure(
        IllegalStateException(
            "Dịch vụ AI trích xuất PDF/ảnh qua Edge chưa sẵn sàng. Hãy dùng tệp CSV theo mẫu hoặc nhập thủ công."
        )
    )
}
