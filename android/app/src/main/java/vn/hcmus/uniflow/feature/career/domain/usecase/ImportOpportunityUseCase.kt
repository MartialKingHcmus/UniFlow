package vn.hcmus.uniflow.feature.career.domain.usecase

import java.util.UUID
import vn.hcmus.uniflow.feature.career.domain.model.Opportunity
import vn.hcmus.uniflow.feature.career.domain.model.OpportunityCategory
import vn.hcmus.uniflow.feature.career.domain.model.OpportunityStatus
import vn.hcmus.uniflow.feature.career.domain.model.OpportunityVisibility
import vn.hcmus.uniflow.feature.career.domain.repository.CareerRepository

data class ImportOpportunityInput(
    val ownerUid: String,
    val title: String,
    val organizer: String,
    val category: OpportunityCategory,
    val sourceUrl: String,
    val summary: String,
    val deadlineDate: String?
)

class ImportOpportunityUseCase(
    private val repository: CareerRepository
) {
    suspend operator fun invoke(
        input: ImportOpportunityInput,
        existingOpportunities: List<Opportunity>,
        nowEpochMs: Long = System.currentTimeMillis()
    ): Result<Opportunity> {
        val cleanTitle = input.title.trim()
        if (cleanTitle.isEmpty()) {
            return Result.failure(IllegalArgumentException("Tiêu đề cơ hội không được để trống"))
        }
        val cleanOrganizer = input.organizer.trim()
        if (cleanOrganizer.isEmpty()) {
            return Result.failure(IllegalArgumentException("Đơn vị tổ chức / nguồn không được để trống"))
        }
        val cleanUrl = input.sourceUrl.trim()
        if (!CareerValidators.isValidHttpUrl(cleanUrl)) {
            return Result.failure(IllegalArgumentException("URL nguồn phải hợp lệ (http:// hoặc https://)"))
        }
        val cleanDeadline = input.deadlineDate?.trim()?.takeIf { it.isNotEmpty() }
        if (cleanDeadline != null && !CareerValidators.isValidIsoDate(cleanDeadline)) {
            return Result.failure(IllegalArgumentException("Hạn nộp phải đúng định dạng YYYY-MM-DD"))
        }

        val canonicalUrl = CareerValidators.canonicalizeUrl(cleanUrl)
        val duplicate = existingOpportunities.any { existing ->
            CareerValidators.canonicalizeUrl(existing.sourceUrl) == canonicalUrl
        }
        if (duplicate) {
            return Result.failure(IllegalStateException("Cơ hội có URL này đã tồn tại trong danh sách"))
        }

        val opportunity = Opportunity(
            id = "opp_${UUID.randomUUID()}",
            title = cleanTitle,
            category = input.category,
            organizer = cleanOrganizer,
            sourceId = "manual_import",
            externalId = null,
            sourceUrl = canonicalUrl,
            summary = input.summary.trim().ifEmpty { "Đã nhập thủ công từ nguồn người dùng cung cấp." },
            deadlineDate = cleanDeadline,
            status = OpportunityStatus.APPROVED,
            visibility = OpportunityVisibility.PRIVATE,
            ownerUid = input.ownerUid,
            createdAtEpochMs = nowEpochMs,
            isSampleFixture = false
        )
        repository.saveOpportunity(opportunity)
        return Result.success(opportunity)
    }
}
