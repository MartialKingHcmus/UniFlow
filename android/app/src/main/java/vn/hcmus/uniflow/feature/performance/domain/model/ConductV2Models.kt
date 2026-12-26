package vn.hcmus.uniflow.feature.performance.domain.model

data class ConductCriterion(
    val id: String,
    val sectionId: String,
    val title: String,
    val maxPoints: Int
)

data class ConductSection(
    val id: String,
    val title: String,
    val maxPoints: Int,
    val criteria: List<ConductCriterion>
)

data class ConductRubric(
    val id: String,
    val title: String,
    val maxTotal: Int = 100,
    val sections: List<ConductSection>
)

data class ConductEvidenceRef(
    val localPath: String? = null,
    val fileName: String,
    val compressedBytes: Int = 0,
    val storagePath: String? = null,
    val hasTimestampMemo: Boolean = false,
    val disclaimer: String = "Timestamp chỉ phục vụ ghi nhớ, không thay thế xác thực chính thức."
)

data class ConductEntry(
    val id: String,
    val termId: String,
    val criterionId: String,
    val title: String,
    val activityRefId: String? = null,
    val points: Double,
    val isOfficial: Boolean = false,
    val evidence: ConductEvidenceRef? = null,
    val createdAtEpochMs: Long = 0L
)

enum class ConductAuditWarningCode {
    DUPLICATE_ACTIVITY_IGNORED,
    INVALID_POINTS_IGNORED,
    MISSING_EVIDENCE,
    CRITERION_OVERFLOW_CAPPED,
    SECTION_OVERFLOW_CAPPED,
    TOTAL_OVERFLOW_CAPPED
}

data class ConductAuditWarning(
    val code: ConductAuditWarningCode,
    val targetId: String,
    val message: String
)

data class ConductComputationResult(
    val termId: String,
    val selfAssessedScore: Int,
    val officialScore: Int?,
    val classification: ConductClassification,
    val sectionScores: Map<String, Int>,
    val criterionScores: Map<String, Int>,
    val warnings: List<ConductAuditWarning>,
    val validEntryCount: Int
)

object RubricTemplateFactory {

    /**
     * Default HCMUS 100-point rubric split cleanly into 5 bounded sections.
     */
    fun defaultHcmusRubric(): ConductRubric = ConductRubric(
        id = "rubric_hcmus_v2",
        title = "Khung đánh giá Điểm rèn luyện (Thang 100)",
        maxTotal = 100,
        sections = listOf(
            ConductSection(
                id = "sec_1",
                title = "1. Ý thức tham gia học tập",
                maxPoints = 20,
                criteria = listOf(
                    ConductCriterion("c1_1", "sec_1", "Chuyên cần & thái độ học tập", 10),
                    ConductCriterion("c1_2", "sec_1", "CLB học thuật / NCKH / Olympic", 10)
                )
            ),
            ConductSection(
                id = "sec_2",
                title = "2. Chấp hành nội quy & quy chế",
                maxPoints = 25,
                criteria = listOf(
                    ConductCriterion("c2_1", "sec_2", "Chấp hành quy chế thi, nội quy trường", 15),
                    ConductCriterion("c2_2", "sec_2", "Khai báo / thủ tục sinh viên đúng hạn", 10)
                )
            ),
            ConductSection(
                id = "sec_3",
                title = "3. Hoạt động CT-XH, VH-VN, TDTT",
                maxPoints = 20,
                criteria = listOf(
                    ConductCriterion("c3_1", "sec_3", "Hoạt động Đoàn - Hội & tình nguyện", 10),
                    ConductCriterion("c3_2", "sec_3", "Văn hóa, thể thao, hội thảo kỹ năng", 10)
                )
            ),
            ConductSection(
                id = "sec_4",
                title = "4. Phẩm chất công dân & cộng đồng",
                maxPoints = 25,
                criteria = listOf(
                    ConductCriterion("c4_1", "sec_4", "Chủ trương pháp luật & an ninh mạng", 15),
                    ConductCriterion("c4_2", "sec_4", "Hiến máu / công tác xã hội cộng đồng", 10)
                )
            ),
            ConductSection(
                id = "sec_5",
                title = "5. Phụ trách lớp, đoàn thể & thành tích",
                maxPoints = 10,
                criteria = listOf(
                    ConductCriterion("c5_1", "sec_5", "Ban cán sự lớp / BCH Đoàn-Hội / Khen thưởng", 10)
                )
            )
        )
    )
}
