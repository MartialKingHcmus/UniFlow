package vn.hcmus.uniflow.feature.performance.ui.report

import vn.hcmus.uniflow.feature.performance.domain.model.DegreeAuditReport
import vn.hcmus.uniflow.feature.performance.domain.model.GradingPolicy
import vn.hcmus.uniflow.feature.performance.domain.model.ReportChartKind
import vn.hcmus.uniflow.feature.performance.domain.model.ReportMissingItem
import vn.hcmus.uniflow.feature.performance.domain.model.ReportSectionKind
import vn.hcmus.uniflow.feature.performance.domain.model.ReportVersion
import vn.hcmus.uniflow.feature.performance.domain.model.RetakePolicy
import vn.hcmus.uniflow.feature.performance.domain.usecase.PaginatedReportDocument

data class ReportUiState(
    val currentStep: Int = 1,
    val title: String = "Báo cáo kết quả học tập & Tiến độ UniFlow",
    val fromSemester: String = "HK1_2026_2027",
    val toSemester: String = "HK2_2029_2030",
    val availableSemesters: List<String> = emptyList(),
    val includedSections: Set<ReportSectionKind> = setOf(
        ReportSectionKind.GPA_SUMMARY,
        ReportSectionKind.COURSE_GRADES,
        ReportSectionKind.DEGREE_AUDIT,
        ReportSectionKind.CONDUCT_SCORE
    ),
    val includeSimulation: Boolean = false,
    val chartSelections: Set<ReportChartKind> = setOf(
        ReportChartKind.SEMESTER_GPA_TREND,
        ReportChartKind.BLOCK_PROGRESS
    ),
    val commentary: String = "",
    val missingItems: List<ReportMissingItem> = emptyList(),
    val document: PaginatedReportDocument? = null,
    val previewPageIndex: Int = 0,
    val savedVersions: List<ReportVersion> = emptyList(),
    val savedAuditSnapshot: DegreeAuditReport? = null,
    val activeRetakePolicy: RetakePolicy = RetakePolicy.BEST,
    val activeGradingPolicy: GradingPolicy = GradingPolicy(),
    val isBusy: Boolean = false,
    val statusMessage: String? = null,
    val errorMessage: String? = null
)
