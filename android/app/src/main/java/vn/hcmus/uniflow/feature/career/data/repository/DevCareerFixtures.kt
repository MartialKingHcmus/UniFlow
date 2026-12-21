package vn.hcmus.uniflow.feature.career.data.repository

import vn.hcmus.uniflow.core.model.DocumentRef
import vn.hcmus.uniflow.core.model.FileScope
import vn.hcmus.uniflow.core.model.ProjectSummary
import vn.hcmus.uniflow.feature.career.data.dto.CareerPositionDto
import vn.hcmus.uniflow.feature.career.data.dto.OpportunityDto
import vn.hcmus.uniflow.feature.career.domain.model.OpportunityCategory
import vn.hcmus.uniflow.feature.career.domain.model.OpportunityStatus
import vn.hcmus.uniflow.feature.career.domain.model.OpportunityVisibility

/**
 * Development-only seed data for feature/career.
 * Sample opportunities carry isSampleFixture = true so UI never presents placeholder notices as live verified scholarships.
 */
object DevCareerFixtures {
    const val DEV_USER_UID = "u_dat_24120284"

    fun seedPositions(): List<CareerPositionDto> = listOf(
        CareerPositionDto(
            id = "pos_software_engineer",
            title = "Software Engineer",
            category = "Engineering",
            summary = "Xây dựng ứng dụng mobile/backend, thiết kế hệ thống và kiểm thử phần mềm.",
            suggestedSkills = listOf("Kotlin", "Jetpack Compose", "Git", "REST API", "SQL"),
            resourceUrl = "https://roadmap.sh/android"
        ),
        CareerPositionDto(
            id = "pos_ai_engineer",
            title = "AI Engineer",
            category = "Artificial Intelligence",
            summary = "Phát triển mô hình học máy, xử lý dữ liệu và tích hợp dịch vụ AI.",
            suggestedSkills = listOf("Python", "PyTorch", "Linear Algebra", "Data Processing", "API Integration"),
            resourceUrl = "https://roadmap.sh/ai-data-scientist"
        ),
        CareerPositionDto(
            id = "pos_cloud_engineer",
            title = "Cloud Engineer",
            category = "Infrastructure",
            summary = "Triển khai hạ tầng đám mây, CI/CD, bảo mật và giám sát vận hành.",
            suggestedSkills = listOf("Linux", "Docker", "Firebase", "CI/CD", "Networking"),
            resourceUrl = "https://roadmap.sh/devops"
        ),
        CareerPositionDto(
            id = "pos_business_analyst",
            title = "Business Analyst",
            category = "Product & Analysis",
            summary = "Phân tích nghiệp vụ, viết đặc tả yêu cầu, mô hình hóa quy trình và kiểm chứng giải pháp.",
            suggestedSkills = listOf("Requirements Analysis", "SQL", "UML/BPMN", "Communication", "Figma"),
            resourceUrl = null
        ),
        CareerPositionDto(
            id = "pos_data_analyst",
            title = "Data Analyst",
            category = "Data",
            summary = "Thu thập, làm sạch, phân tích dữ liệu và trực quan hóa báo cáo hỗ trợ ra quyết định.",
            suggestedSkills = listOf("SQL", "Python", "Statistics", "Data Visualization", "Excel"),
            resourceUrl = "https://roadmap.sh/data-analyst"
        ),
        CareerPositionDto(
            id = "pos_cybersecurity",
            title = "Cybersecurity Analyst",
            category = "Security",
            summary = "Đánh giá an toàn ứng dụng, kiểm soát truy cập, phát hiện lỗ hổng và ứng phó sự cố.",
            suggestedSkills = listOf("Network Security", "Linux", "OWASP", "Cryptography", "Security Rules"),
            resourceUrl = "https://roadmap.sh/cyber-security"
        )
    )

    fun seedSampleOpportunities(): List<OpportunityDto> = listOf(
        OpportunityDto(
            id = "opp_sample_ctsv",
            title = "[Mẫu] Thông báo học bổng khuyến khích học tập (Tham khảo CTSV)",
            category = OpportunityCategory.SCHOLARSHIP.name,
            organizer = "Phòng CTSV HCMUS (Mẫu thử)",
            sourceId = "dev_fixture",
            externalId = "sample_1",
            sourceUrl = "https://ctsv.hcmus.edu.vn/category/hoc-bong",
            summary = "Dữ liệu mẫu phát triển P0. Sinh viên có thể tự nhập thông báo thật qua nút Nhập cơ hội.",
            deadlineDate = null,
            status = OpportunityStatus.APPROVED.name,
            visibility = OpportunityVisibility.PUBLIC.name,
            ownerUid = null,
            createdAtEpochMs = 1_700_000_000_000L,
            isSampleFixture = true
        ),
        OpportunityDto(
            id = "opp_sample_fit_contest",
            title = "[Mẫu] Cuộc thi học thuật & Seminar chuyên đề CNTT (Tham khảo FIT)",
            category = OpportunityCategory.COMPETITION.name,
            organizer = "Khoa CNTT HCMUS (Mẫu thử)",
            sourceId = "dev_fixture",
            externalId = "sample_2",
            sourceUrl = "https://www.fit.hcmus.edu.vn/",
            summary = "Dữ liệu mẫu phát triển P0 để kiểm thử tìm kiếm, lọc danh mục và chuẩn bị checklist hồ sơ.",
            deadlineDate = null,
            status = OpportunityStatus.APPROVED.name,
            visibility = OpportunityVisibility.PUBLIC.name,
            ownerUid = null,
            createdAtEpochMs = 1_700_000_100_000L,
            isSampleFixture = true
        ),
        OpportunityDto(
            id = "opp_sample_internship",
            title = "[Mẫu] Chương trình thực tập sinh Android Kotlin (Mẫu thử)",
            category = OpportunityCategory.INTERNSHIP.name,
            organizer = "Đối tác doanh nghiệp (Mẫu thử)",
            sourceId = "dev_fixture",
            externalId = "sample_3",
            sourceUrl = "https://www.fit.hcmus.edu.vn/",
            summary = "Dữ liệu mẫu phục vụ kiểm thử luồng Application Tracking SAVED -> PREPARING -> SUBMITTED -> CLOSED.",
            deadlineDate = null,
            status = OpportunityStatus.APPROVED.name,
            visibility = OpportunityVisibility.PUBLIC.name,
            ownerUid = null,
            createdAtEpochMs = 1_700_000_200_000L,
            isSampleFixture = true
        )
    )

    fun seedProjectSummaries(): List<ProjectSummary> = listOf(
        ProjectSummary(
            projectId = "proj_uniflow_mad",
            title = "UniFlow – Ứng dụng quản lý học tập & phát triển sinh viên",
            deadlineEpochMs = null
        ),
        ProjectSummary(
            projectId = "proj_nmcnpm_seminar",
            title = "Hệ thống quản lý minh chứng hoạt động sinh viên",
            deadlineEpochMs = null
        )
    )

    fun seedFiles(): Map<String, DocumentRef> = mapOf(
        "doc_cv_dat" to DocumentRef(
            documentId = "doc_cv_dat",
            storagePath = "users/$DEV_USER_UID/documents/doc_cv_dat/CV_TranTienDat.pdf",
            scope = FileScope.PRIVATE
        ),
        "doc_transcript" to DocumentRef(
            documentId = "doc_transcript",
            storagePath = "users/$DEV_USER_UID/documents/doc_transcript/BangDiemTamThoi.pdf",
            scope = FileScope.PRIVATE
        )
    )
}
