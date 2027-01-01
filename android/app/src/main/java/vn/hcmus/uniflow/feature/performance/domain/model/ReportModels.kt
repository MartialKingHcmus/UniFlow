package vn.hcmus.uniflow.feature.performance.domain.model

enum class ReportSectionKind(val label: String) {
    GPA_SUMMARY("Tổng quan GPA & Tín chỉ"),
    COURSE_GRADES("Bảng điểm từng môn"),
    DEGREE_AUDIT("Đối chiếu khối kiến thức"),
    CONDUCT_SCORE("Điểm rèn luyện"),
    COMMENTARY("Nhận xét & Mục tiêu")
}

enum class ReportChartKind(val label: String) {
    SEMESTER_GPA_TREND("Biểu đồ GPA theo học kỳ"),
    BLOCK_PROGRESS("Tiến độ khối kiến thức")
}

data class ReportMissingItem(
    val code: String,
    val label: String
)

data class ReportVersion(
    val id: String,
    val title: String,
    val fromSemester: String,
    val toSemester: String,
    val includedSections: List<ReportSectionKind>,
    val includeSimulation: Boolean = false,
    val chartSelections: List<ReportChartKind> = emptyList(),
    val commentary: String = "",
    val missingDataSnapshot: List<ReportMissingItem> = emptyList(),
    val pageCount: Int = 1,
    val versionNumber: Int = 1,
    val createdAtEpochMs: Long = 0L
)
