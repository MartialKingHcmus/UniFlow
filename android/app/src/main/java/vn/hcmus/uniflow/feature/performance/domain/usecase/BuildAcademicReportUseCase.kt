package vn.hcmus.uniflow.feature.performance.domain.usecase

import vn.hcmus.uniflow.feature.performance.domain.model.ConductRecord
import vn.hcmus.uniflow.feature.performance.domain.model.Course
import vn.hcmus.uniflow.feature.performance.domain.model.CourseAttempt
import vn.hcmus.uniflow.feature.performance.domain.model.DegreeAuditReport
import vn.hcmus.uniflow.feature.performance.domain.model.GpaScenario
import vn.hcmus.uniflow.feature.performance.domain.model.GradingPolicy
import vn.hcmus.uniflow.feature.performance.domain.model.ReportChartKind
import vn.hcmus.uniflow.feature.performance.domain.model.ReportMissingItem
import vn.hcmus.uniflow.feature.performance.domain.model.ReportSectionKind
import vn.hcmus.uniflow.feature.performance.domain.model.ReportVersion
import vn.hcmus.uniflow.feature.performance.domain.model.RetakePolicy
import kotlin.math.ceil

data class ReportPageSpec(
    val widthPt: Float = 595f,
    val heightPt: Float = 842f,
    val marginPt: Float = 40f,
    val footerHeightPt: Float = 28f
) {
    val contentWidthPt: Float get() = widthPt - 2f * marginPt
    val usableBottomPt: Float get() = heightPt - marginPt - footerHeightPt
    val fullPageHeightPt: Float get() = usableBottomPt - marginPt
}

sealed interface ReportLayoutBlock {
    val gapAfterPt: Float

    data class HeaderBlock(
        val title: String,
        val subtitle: String,
        val includeSimulationBanner: Boolean,
        override val gapAfterPt: Float = 14f
    ) : ReportLayoutBlock

    data class SummaryCardBlock(
        val lines: List<String>,
        override val gapAfterPt: Float = 12f
    ) : ReportLayoutBlock

    data class ChartBlock(
        val chartKind: ReportChartKind,
        val title: String,
        val bars: List<Pair<String, Float>>,
        override val gapAfterPt: Float = 14f
    ) : ReportLayoutBlock

    data class TableChunkBlock(
        val title: String,
        val headers: List<String>,
        val rows: List<List<String>>,
        val isSimulation: Boolean = false,
        override val gapAfterPt: Float = 14f
    ) : ReportLayoutBlock

    data class TextBlock(
        val heading: String,
        val paragraphs: List<String>,
        val isSimulation: Boolean = false,
        override val gapAfterPt: Float = 12f
    ) : ReportLayoutBlock
}

data class PaginatedReportPage(
    val pageNumber: Int,
    val totalPages: Int,
    val blocks: List<ReportLayoutBlock>,
    val footerText: String
)

data class PaginatedReportDocument(
    val title: String,
    val pages: List<PaginatedReportPage>,
    val missingItems: List<ReportMissingItem>,
    val includeSimulation: Boolean
)

/**
 * 5-Step Academic Report Builder & A4 Pagination Engine (`19`).
 * Keeps simulation data explicitly labeled `[MÔ PHỎNG]` and attaches official disclaimer footer.
 */
class BuildAcademicReportUseCase(
    private val gpaUseCase: CalculateGpaUseCase = CalculateGpaUseCase()
) {

    fun computeCompletenessReview(
        courses: List<Course>,
        attempts: List<CourseAttempt>,
        audit: DegreeAuditReport?,
        policy: GradingPolicy? = null
    ): List<ReportMissingItem> {
        val missing = mutableListOf<ReportMissingItem>()
        val courseMap = courses.associateBy { it.id }

        for (att in attempts) {
            if (att.score10 == null) {
                val code = courseMap[att.courseId]?.code ?: att.courseId
                missing += ReportMissingItem(
                    code = "MISSING_GRADE:$code",
                    label = "Môn $code chưa có điểm tổng kết (không ép về 0)."
                )
            }
        }
        audit?.unknownRules?.forEach { rule ->
            missing += ReportMissingItem(
                code = "UNKNOWN_RULE:${rule.ruleId}",
                label = "${rule.title}: ${rule.reason}"
            )
        }
        if (policy != null && !policy.verifiedWithUniversity) {
            missing += ReportMissingItem(
                code = "UNVERIFIED_GRADING_POLICY",
                label = "Thang điểm (${policy.activePreset().label}) là dự thảo cục bộ, chưa xác nhận chính thức với phòng Đào tạo."
            )
        }
        return missing.distinctBy { it.code }
    }

    fun buildPaginatedReport(
        title: String,
        fromSemester: String,
        toSemester: String,
        includedSections: Set<ReportSectionKind>,
        includeSimulation: Boolean,
        chartSelections: Set<ReportChartKind>,
        commentary: String,
        courses: List<Course>,
        attempts: List<CourseAttempt>,
        audit: DegreeAuditReport?,
        conductRecords: List<ConductRecord>,
        scenarios: List<GpaScenario>,
        pageSpec: ReportPageSpec = ReportPageSpec(),
        retakePolicy: RetakePolicy = RetakePolicy.BEST,
        gradingPolicy: GradingPolicy = GradingPolicy(retakePolicy = retakePolicy),
        rawAttempts: List<CourseAttempt>? = null
    ): PaginatedReportDocument {
        val safeTitle = title.trim().ifEmpty { "Báo cáo học tập & Tiến độ tốt nghiệp" }
        val blocks = mutableListOf<ReportLayoutBlock>()

        blocks += ReportLayoutBlock.HeaderBlock(
            title = safeTitle,
            subtitle = "Phạm vi: $fromSemester → $toSemester",
            includeSimulationBanner = includeSimulation
        )

        val gpa = gpaUseCase.calculateNullableCumulativeGpa(courses, attempts, retakePolicy)
        val earned = gpaUseCase.calculateEarnedCredits(courses, attempts, retakePolicy)

        if (ReportSectionKind.GPA_SUMMARY in includedSections) {
            val summaryLines = mutableListOf<String>()
            if (gradingPolicy.verifiedWithUniversity) {
                summaryLines += "GPA tích lũy thực tế: ${gpa?.toString() ?: "Chưa có điểm"} / 4.00"
                summaryLines += "Tín chỉ tích lũy: $earned / ${audit?.totalRequiredCredits ?: 138} TC"
            } else {
                summaryLines += "GPA ước tính theo thang điểm dự thảo: ${gpa?.toString() ?: "Chưa có điểm"} / 4.00"
                if (rawAttempts != null) {
                    val rawGpa = gpaUseCase.calculateNullableCumulativeGpa(courses, rawAttempts, retakePolicy)
                    val rawEarned = gpaUseCase.calculateEarnedCredits(courses, rawAttempts, retakePolicy)
                    if (rawGpa != null && (rawGpa != gpa || rawEarned != earned)) {
                        summaryLines += "Số gốc đã lưu: GPA $rawGpa / 4.00 · $rawEarned TC"
                    }
                }
                summaryLines += "Tín chỉ tích lũy ước tính: $earned / ${audit?.totalRequiredCredits ?: 138} TC"
            }
            summaryLines += "Quy chế tính điểm: ${retakePolicy.label}"
            summaryLines += "Thang điểm: ${gradingPolicy.presetDisplayLabel()}"
            summaryLines += "Số môn đã ghi nhận: ${courses.size} môn"
            blocks += ReportLayoutBlock.SummaryCardBlock(lines = summaryLines)
        }

        if (ReportChartKind.SEMESTER_GPA_TREND in chartSelections) {
            val sems = courses.map { it.semester }.distinct()
            val bars = sems.mapNotNull { sem ->
                val hasScore = attempts.any { a ->
                    a.countsTowardGpa && a.score4 != null && courses.any { it.id == a.courseId && it.semester == sem }
                }
                if (!hasScore) null else sem to (gpaUseCase.calculateSemesterGpa(courses, attempts, sem, retakePolicy).toFloat() / 4.0f)
            }
            if (bars.isNotEmpty()) {
                blocks += ReportLayoutBlock.ChartBlock(
                    chartKind = ReportChartKind.SEMESTER_GPA_TREND,
                    title = "Biểu đồ GPA qua các học kỳ",
                    bars = bars
                )
            }
        }

        if (ReportChartKind.BLOCK_PROGRESS in chartSelections && audit != null) {
            blocks += ReportLayoutBlock.ChartBlock(
                chartKind = ReportChartKind.BLOCK_PROGRESS,
                title = "Tiến độ theo khối kiến thức",
                bars = audit.blockSummaries.map { it.blockName to it.progressPercent }
            )
        }

        if (ReportSectionKind.COURSE_GRADES in includedSections) {
            val courseMap = courses.associateBy { it.id }
            val gradeRows = attempts.mapNotNull { att ->
                val c = courseMap[att.courseId] ?: return@mapNotNull null
                listOf(
                    c.code,
                    c.name,
                    c.credits.toString(),
                    att.score10?.toString() ?: "Chưa có",
                    att.letterGrade ?: "--"
                )
            }
            if (gradeRows.isNotEmpty()) {
                blocks += ReportLayoutBlock.TableChunkBlock(
                    title = "Bảng điểm chi tiết theo môn",
                    headers = listOf("Mã môn", "Tên môn", "TC", "Hệ 10", "Chữ"),
                    rows = gradeRows,
                    isSimulation = false
                )
            }
        }

        if (ReportSectionKind.DEGREE_AUDIT in includedSections && audit != null) {
            val auditRows = audit.blockSummaries.map { b ->
                listOf(b.blockName, "${b.earnedCredits}/${b.requiredCredits}", b.status.label)
            }
            blocks += ReportLayoutBlock.TableChunkBlock(
                title = "Đối chiếu Degree Audit (${audit.algorithmVersion})",
                headers = listOf("Khối kiến thức", "Tín chỉ", "Trạng thái"),
                rows = auditRows,
                isSimulation = false
            )
        }

        if (ReportSectionKind.CONDUCT_SCORE in includedSections && conductRecords.isNotEmpty()) {
            blocks += ReportLayoutBlock.TableChunkBlock(
                title = "Tổng hợp điểm rèn luyện",
                headers = listOf("Học kỳ", "Điểm", "Xếp loại"),
                rows = conductRecords.map { r ->
                    listOf(r.semesterCode, r.totalScore.toString(), r.classification.label)
                },
                isSimulation = false
            )
        }

        if (includeSimulation && scenarios.isNotEmpty()) {
            blocks += ReportLayoutBlock.TableChunkBlock(
                title = "[MÔ PHỎNG] Kịch bản GPA giả định (không phải điểm thật)",
                headers = listOf("Kịch bản", "GPA dự kiến"),
                rows = scenarios.map { s ->
                    val simGpa = gpaUseCase.simulateScenarioGpa(courses, attempts, s.courseScoreOverrides4, retakePolicy)
                        ?: s.simulatedGpa
                    listOf("[MÔ PHỎNG] ${s.name}", simGpa?.toString() ?: "--")
                },
                isSimulation = true
            )
        }

        if (ReportSectionKind.COMMENTARY in includedSections && commentary.isNotBlank()) {
            val paragraphs = commentary.trim().split(Regex("\n+")).filter { it.isNotBlank() }
            blocks += ReportLayoutBlock.TextBlock(
                heading = "Nhận xét & mục tiêu cá nhân",
                paragraphs = paragraphs,
                isSimulation = includeSimulation
            )
        }

        val missing = computeCompletenessReview(courses, attempts, audit)
        val pages = paginateA4Report(blocks, pageSpec)
        return PaginatedReportDocument(
            title = safeTitle,
            pages = pages,
            missingItems = missing,
            includeSimulation = includeSimulation
        )
    }

    fun paginateA4Report(
        blocks: List<ReportLayoutBlock>,
        page: ReportPageSpec = ReportPageSpec()
    ): List<PaginatedReportPage> {
        val rawPages = mutableListOf<List<ReportLayoutBlock>>()
        var curPage = mutableListOf<ReportLayoutBlock>()
        var cursorY = page.marginPt
        val usableBottom = page.usableBottomPt
        val fullPageH = page.fullPageHeightPt

        for (block in blocks) {
            val h = measureBlockHeight(block, page.contentWidthPt)
            if (block is ReportLayoutBlock.TableChunkBlock && cursorY + h > usableBottom) {
                val chunks = splitTableWithRepeatedHeader(
                    table = block,
                    availableFirstPage = usableBottom - cursorY,
                    fullPageH = fullPageH
                )
                for (ch in chunks) {
                    val chH = measureBlockHeight(ch, page.contentWidthPt)
                    if (cursorY + chH > usableBottom && curPage.isNotEmpty()) {
                        rawPages += curPage.toList()
                        curPage = mutableListOf()
                        cursorY = page.marginPt
                    }
                    curPage += ch
                    cursorY += chH + block.gapAfterPt
                }
            } else if (h > fullPageH) {
                val subChunks = splitOversizedBlockOrScale(block, fullPageH)
                for (ch in subChunks) {
                    if (curPage.isNotEmpty()) {
                        rawPages += curPage.toList()
                        curPage = mutableListOf()
                        cursorY = page.marginPt
                    }
                    rawPages += listOf(ch)
                }
            } else {
                if (cursorY + h > usableBottom && curPage.isNotEmpty()) {
                    rawPages += curPage.toList()
                    curPage = mutableListOf()
                    cursorY = page.marginPt
                }
                curPage += block
                cursorY += h + block.gapAfterPt
            }
        }
        if (curPage.isNotEmpty() || rawPages.isEmpty()) {
            rawPages += curPage.toList()
        }

        val total = rawPages.size
        return rawPages.mapIndexed { idx, pageBlocks ->
            PaginatedReportPage(
                pageNumber = idx + 1,
                totalPages = total,
                blocks = pageBlocks,
                footerText = "Trang ${idx + 1}/$total · $OFFICIAL_DISCLAIMER"
            )
        }
    }

    fun measureBlockHeight(block: ReportLayoutBlock, contentWidthPt: Float): Float = when (block) {
        is ReportLayoutBlock.HeaderBlock -> if (block.includeSimulationBanner) 78f else 56f
        is ReportLayoutBlock.SummaryCardBlock -> 24f + block.lines.size * 18f
        is ReportLayoutBlock.ChartBlock -> 34f + block.bars.size * 22f
        is ReportLayoutBlock.TableChunkBlock -> TABLE_HEADER_HEIGHT_PT + block.rows.size * TABLE_ROW_HEIGHT_PT
        is ReportLayoutBlock.TextBlock -> 28f + block.paragraphs.sumOf { p ->
            val charsPerLine = (contentWidthPt / 6.2f).toInt().coerceAtLeast(30)
            val lines = ceil(p.length.toDouble() / charsPerLine).toInt().coerceAtLeast(1)
            lines * 16 + 6
        }.toFloat()
    }

    private fun splitTableWithRepeatedHeader(
        table: ReportLayoutBlock.TableChunkBlock,
        availableFirstPage: Float,
        fullPageH: Float
    ): List<ReportLayoutBlock.TableChunkBlock> {
        if (table.rows.isEmpty()) return listOf(table)
        val chunks = mutableListOf<ReportLayoutBlock.TableChunkBlock>()
        var rowIndex = 0
        var firstBudget = availableFirstPage
        while (rowIndex < table.rows.size) {
            val budget = if (chunks.isEmpty() && firstBudget >= TABLE_HEADER_HEIGHT_PT + TABLE_ROW_HEIGHT_PT) {
                firstBudget
            } else {
                fullPageH
            }
            val maxRows = ((budget - TABLE_HEADER_HEIGHT_PT) / TABLE_ROW_HEIGHT_PT).toInt().coerceAtLeast(1)
            val end = (rowIndex + maxRows).coerceAtMost(table.rows.size)
            val suffixTitle = if (chunks.isEmpty()) table.title else "${table.title} (tiếp)"
            chunks += table.copy(title = suffixTitle, rows = table.rows.subList(rowIndex, end))
            rowIndex = end
            firstBudget = fullPageH
        }
        return chunks
    }

    private fun splitOversizedBlockOrScale(
        block: ReportLayoutBlock,
        fullPageH: Float
    ): List<ReportLayoutBlock> {
        if (block !is ReportLayoutBlock.TextBlock) {
            return listOf(block)
        }
        val chunks = mutableListOf<ReportLayoutBlock.TextBlock>()
        var currentParas = mutableListOf<String>()
        var runningHeight = 28f
        for (para in block.paragraphs) {
            val paraLines = ceil(para.length.toDouble() / 75.0).toInt().coerceAtLeast(1)
            val paraH = paraLines * 16f + 6f
            if (paraH > fullPageH - 36f) {
                if (currentParas.isNotEmpty()) {
                    chunks += block.copy(paragraphs = currentParas.toList())
                    currentParas = mutableListOf()
                    runningHeight = 28f
                }
                val chunkChars = ((fullPageH - 48f) / 16f).toInt().coerceAtLeast(1) * 70
                var start = 0
                while (start < para.length) {
                    val end = (start + chunkChars).coerceAtMost(para.length)
                    chunks += block.copy(
                        heading = if (chunks.isEmpty()) block.heading else "${block.heading} (tiếp)",
                        paragraphs = listOf(para.substring(start, end))
                    )
                    start = end
                }
            } else if (runningHeight + paraH > fullPageH && currentParas.isNotEmpty()) {
                chunks += block.copy(
                    heading = if (chunks.isEmpty()) block.heading else "${block.heading} (tiếp)",
                    paragraphs = currentParas.toList()
                )
                currentParas = mutableListOf(para)
                runningHeight = 28f + paraH
            } else {
                currentParas += para
                runningHeight += paraH
            }
        }
        if (currentParas.isNotEmpty()) {
            chunks += block.copy(
                heading = if (chunks.isEmpty()) block.heading else "${block.heading} (tiếp)",
                paragraphs = currentParas.toList()
            )
        }
        return chunks.ifEmpty { listOf(block) }
    }

    fun buildVersionSnapshot(
        title: String,
        fromSemester: String,
        toSemester: String,
        includedSections: List<ReportSectionKind>,
        includeSimulation: Boolean,
        chartSelections: List<ReportChartKind>,
        commentary: String,
        doc: PaginatedReportDocument,
        versionNumber: Int,
        nowEpochMs: Long = System.currentTimeMillis()
    ): ReportVersion = ReportVersion(
        id = "rep_v${versionNumber}_$nowEpochMs",
        title = doc.title,
        fromSemester = fromSemester,
        toSemester = toSemester,
        includedSections = includedSections,
        includeSimulation = includeSimulation,
        chartSelections = chartSelections,
        commentary = commentary.trim(),
        missingDataSnapshot = doc.missingItems,
        pageCount = doc.pages.size,
        versionNumber = versionNumber,
        createdAtEpochMs = nowEpochMs
    )

    companion object {
        const val OFFICIAL_DISCLAIMER =
            "Tài liệu tự tổng hợp từ UniFlow — không có giá trị thay thế bảng điểm chính thức do nhà trường cấp."
        private const val TABLE_HEADER_HEIGHT_PT = 44f
        private const val TABLE_ROW_HEIGHT_PT = 22f
    }
}
