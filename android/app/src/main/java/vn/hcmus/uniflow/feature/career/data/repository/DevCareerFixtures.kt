package vn.hcmus.uniflow.feature.career.data.repository

import vn.hcmus.uniflow.core.model.AcademicSummary
import vn.hcmus.uniflow.core.model.DocumentRef
import vn.hcmus.uniflow.core.model.FileScope
import vn.hcmus.uniflow.core.model.ProjectSummary
import vn.hcmus.uniflow.feature.career.data.dto.CareerPositionDto
import vn.hcmus.uniflow.feature.career.data.dto.OpportunityDto
import vn.hcmus.uniflow.feature.career.domain.model.AcademicStage
import vn.hcmus.uniflow.feature.career.domain.model.OpportunityCategory
import vn.hcmus.uniflow.feature.career.domain.model.OpportunityStatus
import vn.hcmus.uniflow.feature.career.domain.model.OpportunityVisibility
import vn.hcmus.uniflow.feature.career.domain.model.RoadmapItem
import vn.hcmus.uniflow.feature.career.domain.model.RoadmapTemplate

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
            summary = "Dữ liệu mẫu phát triển P0/P1 kèm điều kiện minh họa GPA >= 3.60 và ĐRL >= 80.",
            deadlineDate = null,
            status = OpportunityStatus.APPROVED.name,
            visibility = OpportunityVisibility.PUBLIC.name,
            ownerUid = null,
            createdAtEpochMs = 1_700_000_000_000L,
            isSampleFixture = true,
            minGpa = 3.60,
            gpaScale = 4.0,
            minConductScore = 80.0,
            eligibleMajors = listOf("CNTT", "Kỹ thuật phần mềm", "Khoa học máy tính"),
            eligibleYearLevels = listOf(2, 3, 4)
        ),
        OpportunityDto(
            id = "opp_sample_fit_contest",
            title = "[Mẫu] Cuộc thi học thuật & Seminar chuyên đề CNTT (Tham khảo FIT)",
            category = OpportunityCategory.COMPETITION.name,
            organizer = "Khoa CNTT HCMUS (Mẫu thử)",
            sourceId = "dev_fixture",
            externalId = "sample_2",
            sourceUrl = "https://www.fit.hcmus.edu.vn/",
            summary = "Dữ liệu mẫu phát triển để kiểm thử tìm kiếm, lọc ngành/năm và chuẩn bị checklist hồ sơ.",
            deadlineDate = null,
            status = OpportunityStatus.APPROVED.name,
            visibility = OpportunityVisibility.PUBLIC.name,
            ownerUid = null,
            createdAtEpochMs = 1_700_000_100_000L,
            isSampleFixture = true,
            eligibleMajors = listOf("CNTT", "Hệ thống thông tin"),
            eligibleYearLevels = listOf(1, 2, 3, 4),
            requiredSkills = listOf("Git")
        ),
        OpportunityDto(
            id = "opp_sample_internship",
            title = "[Mẫu] Chương trình thực tập sinh Android Kotlin (Mẫu thử)",
            category = OpportunityCategory.INTERNSHIP.name,
            organizer = "Đối tác doanh nghiệp (Mẫu thử)",
            sourceId = "dev_fixture",
            externalId = "sample_3",
            sourceUrl = "https://www.fit.hcmus.edu.vn/",
            summary = "Dữ liệu mẫu kiểm thử Eligibility (yêu cầu >= 80 tín chỉ, Kotlin, Jetpack Compose) và Application Tracking.",
            deadlineDate = null,
            status = OpportunityStatus.APPROVED.name,
            visibility = OpportunityVisibility.PUBLIC.name,
            ownerUid = null,
            createdAtEpochMs = 1_700_000_200_000L,
            isSampleFixture = true,
            minEarnedCredits = 80,
            eligibleMajors = listOf("CNTT", "Kỹ thuật phần mềm"),
            eligibleYearLevels = listOf(3, 4),
            requiredSkills = listOf("Kotlin", "Jetpack Compose")
        )
    )

    fun seedRoadmapTemplates(): List<RoadmapTemplate> = listOf(
        RoadmapTemplate(
            id = "tpl_android",
            title = "Lộ trình Android / Software Engineer",
            targetRoleTitle = "Software Engineer (Android)",
            items = listOf(
                RoadmapItem(
                    id = "tpl_and_1",
                    title = "Nắm vững OOP, CTDL & Kotlin cơ bản",
                    stage = AcademicStage.YEAR_1_2,
                    orderIndex = 0
                ),
                RoadmapItem(
                    id = "tpl_and_2",
                    title = "Thành thạo Jetpack Compose, MVVM & StateFlow",
                    stage = AcademicStage.YEAR_3,
                    orderIndex = 1,
                    prerequisiteItemId = "tpl_and_1"
                ),
                RoadmapItem(
                    id = "tpl_and_3",
                    title = "Hoàn thiện đồ án nhóm + Firebase & Unit Test",
                    stage = AcademicStage.YEAR_3,
                    orderIndex = 2,
                    prerequisiteItemId = "tpl_and_2"
                ),
                RoadmapItem(
                    id = "tpl_and_4",
                    title = "Hoàn thiện Portfolio & ứng tuyển thực tập",
                    stage = AcademicStage.YEAR_4,
                    orderIndex = 3,
                    prerequisiteItemId = "tpl_and_3"
                )
            )
        ),
        RoadmapTemplate(
            id = "tpl_ai_data",
            title = "Lộ trình AI / Data Engineer",
            targetRoleTitle = "AI Engineer",
            items = listOf(
                RoadmapItem(
                    id = "tpl_ai_1",
                    title = "Toán rời rạc, Xác suất thống kê & Python",
                    stage = AcademicStage.YEAR_1_2,
                    orderIndex = 0
                ),
                RoadmapItem(
                    id = "tpl_ai_2",
                    title = "Machine Learning cơ bản & xử lý dữ liệu",
                    stage = AcademicStage.YEAR_3,
                    orderIndex = 1,
                    prerequisiteItemId = "tpl_ai_1"
                ),
                RoadmapItem(
                    id = "tpl_ai_3",
                    title = "Tham gia nghiên cứu khoa học / đồ án AI",
                    stage = AcademicStage.YEAR_4,
                    orderIndex = 2,
                    prerequisiteItemId = "tpl_ai_2"
                )
            )
        ),
        RoadmapTemplate(
            id = "tpl_cloud",
            title = "Lộ trình Cloud / Backend Engineer",
            targetRoleTitle = "Cloud Engineer",
            items = listOf(
                RoadmapItem(
                    id = "tpl_cld_1",
                    title = "Linux, Mạng máy tính & SQL căn bản",
                    stage = AcademicStage.YEAR_1_2,
                    orderIndex = 0
                ),
                RoadmapItem(
                    id = "tpl_cld_2",
                    title = "Docker, REST API & CI/CD GitHub Actions",
                    stage = AcademicStage.YEAR_3,
                    orderIndex = 1,
                    prerequisiteItemId = "tpl_cld_1"
                ),
                RoadmapItem(
                    id = "tpl_cld_3",
                    title = "Triển khai hệ thống Cloud & chứng chỉ nền tảng",
                    stage = AcademicStage.YEAR_4,
                    orderIndex = 2,
                    prerequisiteItemId = "tpl_cld_2"
                )
            )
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

    fun seedAcademicSummary(): AcademicSummary = AcademicSummary(
        gpa = 3.65,
        gpaScale = 4.0,
        earnedCredits = 92,
        gpaCredits = 88,
        conductScore = 85.0,
        complete = true
    )
}
