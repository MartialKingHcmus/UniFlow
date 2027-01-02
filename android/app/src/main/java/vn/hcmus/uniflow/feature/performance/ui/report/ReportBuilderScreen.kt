package vn.hcmus.uniflow.feature.performance.ui.report

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import vn.hcmus.uniflow.core.designsystem.AppCard
import vn.hcmus.uniflow.core.designsystem.frostedOutlinedFieldColors
import vn.hcmus.uniflow.core.designsystem.pageContainerColor
import vn.hcmus.uniflow.feature.performance.domain.model.ReportChartKind
import vn.hcmus.uniflow.feature.performance.domain.model.ReportSectionKind
import vn.hcmus.uniflow.feature.performance.domain.usecase.ReportLayoutBlock
import vn.hcmus.uniflow.feature.performance.ui.components.BadgeTone
import vn.hcmus.uniflow.feature.performance.ui.components.PerformanceBadge
import vn.hcmus.uniflow.feature.performance.ui.components.PerformanceControlDeck
import vn.hcmus.uniflow.feature.performance.ui.components.PerformanceDeckDivider
import vn.hcmus.uniflow.feature.performance.ui.components.PerformanceFeedbackBanner
import vn.hcmus.uniflow.feature.performance.ui.components.PerformanceOptionPill
import vn.hcmus.uniflow.feature.performance.ui.components.PerformancePrimaryButton
import vn.hcmus.uniflow.feature.performance.ui.components.PerformanceProgressBar
import vn.hcmus.uniflow.feature.performance.ui.components.PerformanceSecondaryButton
import vn.hcmus.uniflow.feature.performance.ui.components.PerformanceSectionHeader

@Composable
fun ReportBuilderScreen(
    viewModel: ReportViewModel
) {
    DisposableEffect(viewModel) {
        onDispose { viewModel.dispose() }
    }

    val state by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    val fieldColors = frostedOutlinedFieldColors()

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = pageContainerColor
    ) {
        if (state.errorMessage != null) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = state.errorMessage.orEmpty(),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.error
                )
                Spacer(modifier = Modifier.height(12.dp))
                PerformancePrimaryButton(text = "Thử lại", onClick = viewModel::retry)
            }
            return@Surface
        }

        val exportPdfLauncher = rememberLauncherForActivityResult(
            contract = ActivityResultContracts.CreateDocument("application/pdf")
        ) { uri ->
            if (uri != null) {
                viewModel.exportPdfToUri(context, uri)
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Direction 3: Compact Stepper Deck
            item {
                PerformanceControlDeck {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Trình tạo Báo cáo học tập (5 bước)",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(1f)
                        )
                        if (!state.activeGradingPolicy.verifiedWithUniversity) {
                            PerformanceBadge(text = "DỰ THẢO", tone = BadgeTone.PRIMARY)
                        }
                    }
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(
                            1 to "B1: Phạm vi",
                            2 to "B2: Rà soát",
                            3 to "B3: Biểu đồ",
                            4 to "B4: Xem A4",
                            5 to "B5: Xuất PDF"
                        ).forEach { (step, label) ->
                            PerformanceOptionPill(
                                label = label,
                                selected = state.currentStep == step,
                                onClick = { viewModel.setStep(step) }
                            )
                        }
                    }
                    if (!state.activeGradingPolicy.verifiedWithUniversity) {
                        Text(
                            text = "Thang điểm: ${state.activeGradingPolicy.presetDisplayLabel()}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            state.statusMessage?.let { msg ->
                item {
                    PerformanceFeedbackBanner(
                        message = msg,
                        onDismiss = viewModel::clearStatus
                    )
                }
            }

            when (state.currentStep) {
                1 -> {
                    item {
                        PerformanceControlDeck {
                            Text(
                                text = "Bước 1: Chọn kỳ & Thành phần báo cáo",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            OutlinedTextField(
                                value = state.title,
                                onValueChange = viewModel::updateTitle,
                                label = { Text("Tiêu đề báo cáo") },
                                singleLine = true,
                                colors = fieldColors,
                                modifier = Modifier.fillMaxWidth()
                            )
                            if (state.availableSemesters.isNotEmpty()) {
                                Text("Từ học kỳ:", style = MaterialTheme.typography.labelMedium)
                                Row(
                                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    state.availableSemesters.forEach { sem ->
                                        PerformanceOptionPill(
                                            label = sem,
                                            selected = state.fromSemester == sem,
                                            onClick = { viewModel.selectFromSemester(sem) },
                                            tonal = true
                                        )
                                    }
                                }
                                Text("Đến học kỳ:", style = MaterialTheme.typography.labelMedium)
                                Row(
                                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    state.availableSemesters.forEach { sem ->
                                        PerformanceOptionPill(
                                            label = sem,
                                            selected = state.toSemester == sem,
                                            onClick = { viewModel.selectToSemester(sem) },
                                            tonal = true
                                        )
                                    }
                                }
                            }
                            PerformanceDeckDivider()
                            ReportSectionKind.entries.forEach { section ->
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Checkbox(
                                        checked = section in state.includedSections,
                                        onCheckedChange = { viewModel.toggleSection(section) }
                                    )
                                    Text(section.label, style = MaterialTheme.typography.bodyMedium)
                                }
                            }
                            PerformanceDeckDivider()
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Kèm kịch bản mô phỏng [MÔ PHỎNG]", fontWeight = FontWeight.Medium)
                                    Text(
                                        "Hiển thị tách biệt, không trộn vào bảng điểm thực tế",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Switch(
                                    checked = state.includeSimulation,
                                    onCheckedChange = viewModel::setIncludeSimulation
                                )
                            }
                        }
                    }
                }

                2 -> {
                    item {
                        PerformanceControlDeck {
                            Text(
                                text = "Bước 2: Data Completeness Review",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            if (state.missingItems.isEmpty()) {
                                Text(
                                    "Dữ liệu đầy đủ: tất cả môn đang xét đều đã có điểm và khớp quy tắc khối kiến thức.",
                                    color = MaterialTheme.colorScheme.secondary,
                                    fontWeight = FontWeight.Medium
                                )
                            } else {
                                Text(
                                    "Phát hiện ${state.missingItems.size} mục cần lưu ý (hệ thống không ép điểm null về 0):",
                                    style = MaterialTheme.typography.bodySmall
                                )
                                state.missingItems.forEach { item ->
                                    Text("• ${item.label}", style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                    }
                }

                3 -> {
                    item {
                        PerformanceControlDeck {
                            Text(
                                text = "Bước 3: Biểu đồ & Nhận xét cá nhân",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            ReportChartKind.entries.forEach { chart ->
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Checkbox(
                                        checked = chart in state.chartSelections,
                                        onCheckedChange = { viewModel.toggleChart(chart) }
                                    )
                                    Text(chart.label, style = MaterialTheme.typography.bodyMedium)
                                }
                            }
                            OutlinedTextField(
                                value = state.commentary,
                                onValueChange = viewModel::updateCommentary,
                                label = { Text("Nhận xét / Kế hoạch học tập cá nhân") },
                                minLines = 3,
                                colors = fieldColors,
                                modifier = Modifier.fillMaxWidth()
                            )
                            PerformanceSecondaryButton(
                                text = "Chèn nhận xét mẫu",
                                onClick = viewModel::applyDefaultCommentaryTemplate
                            )
                        }
                    }
                }

                4 -> {
                    val doc = state.document
                    val pages = doc?.pages.orEmpty()
                    val currentPage = pages.getOrNull(state.previewPageIndex)
                    item {
                        val paperInk = Color(0xFF192020)
                        val paperMuted = Color(0xFF505D55)
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(18.dp),
                            color = Color.White,
                            contentColor = paperInk,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Preview A4 (${pages.size} trang)",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = paperInk
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        PerformanceSecondaryButton(
                                            text = "Trước",
                                            onClick = { viewModel.setPreviewPage(state.previewPageIndex - 1) },
                                            enabled = state.previewPageIndex > 0
                                        )
                                        PerformanceSecondaryButton(
                                            text = "Sau",
                                            onClick = { viewModel.setPreviewPage(state.previewPageIndex + 1) },
                                            enabled = state.previewPageIndex < pages.lastIndex
                                        )
                                    }
                                }
                                HorizontalDivider(thickness = 1.5.dp, color = paperInk)
                                if (currentPage == null) {
                                    Text("Chưa có dữ liệu trang.", color = paperMuted)
                                } else {
                                    currentPage.blocks.forEach { block ->
                                        when (block) {
                                            is ReportLayoutBlock.HeaderBlock -> {
                                                Text(
                                                    block.title,
                                                    style = MaterialTheme.typography.titleMedium,
                                                    fontWeight = FontWeight.Bold,
                                                    color = paperInk
                                                )
                                                Text(
                                                    block.subtitle,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = paperMuted
                                                )
                                                if (block.includeSimulationBanner) {
                                                    Box(
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .background(
                                                                MaterialTheme.colorScheme.tertiaryContainer,
                                                                RoundedCornerShape(8.dp)
                                                            )
                                                            .padding(8.dp)
                                                    ) {
                                                        Text(
                                                            "[MÔ PHỎNG] Báo cáo kèm dữ liệu giả định",
                                                            style = MaterialTheme.typography.labelMedium,
                                                            color = MaterialTheme.colorScheme.onTertiaryContainer
                                                        )
                                                    }
                                                }
                                            }
                                            is ReportLayoutBlock.SummaryCardBlock -> {
                                                block.lines.forEach { l ->
                                                    Text("• $l", style = MaterialTheme.typography.bodySmall, color = paperInk)
                                                }
                                            }
                                            is ReportLayoutBlock.ChartBlock -> {
                                                Text(
                                                    block.title,
                                                    fontWeight = FontWeight.SemiBold,
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    color = paperInk
                                                )
                                                block.bars.forEach { (label, ratio) ->
                                                    Text(
                                                        "$label: ${(ratio.coerceIn(0f, 1f) * 100).toInt()}%",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = paperMuted
                                                    )
                                                    PerformanceProgressBar(
                                                        progress = ratio.coerceIn(0f, 1f),
                                                        heightDp = 6
                                                    )
                                                }
                                            }
                                            is ReportLayoutBlock.TableChunkBlock -> {
                                                val tag = if (block.isSimulation) "[MÔ PHỎNG] " else ""
                                                Text("$tag${block.title}", fontWeight = FontWeight.SemiBold, color = paperInk)
                                                Text(
                                                    block.headers.joinToString(" | "),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = paperInk
                                                )
                                                block.rows.forEach { r ->
                                                    Text(r.joinToString(" | "), style = MaterialTheme.typography.bodySmall, color = paperInk)
                                                }
                                            }
                                            is ReportLayoutBlock.TextBlock -> {
                                                val tag = if (block.isSimulation) "[MÔ PHỎNG] " else ""
                                                Text("$tag${block.heading}", fontWeight = FontWeight.SemiBold, color = paperInk)
                                                block.paragraphs.forEach { p ->
                                                    Text(p, style = MaterialTheme.typography.bodySmall, color = paperInk)
                                                }
                                            }
                                        }
                                    }
                                    HorizontalDivider(color = paperInk.copy(alpha = 0.15f))
                                    Text(
                                        currentPage.footerText,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = paperMuted
                                    )
                                }
                            }
                        }
                    }
                }

                5 -> {
                    item {
                        PerformanceControlDeck {
                            Text(
                                text = "Bước 5: Lưu Snapshot & Xuất PDF",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            PerformancePrimaryButton(
                                text = "Lưu ReportVersion lên tài khoản",
                                onClick = viewModel::saveReportVersion,
                                enabled = !state.isBusy,
                                modifier = Modifier.fillMaxWidth()
                            )
                            PerformancePrimaryButton(
                                text = "Xuất & Tải PDF A4 (Chọn thư mục)",
                                onClick = {
                                    val fileName = "UniFlow_Report_v${state.savedVersions.size + 1}.pdf"
                                    exportPdfLauncher.launch(fileName)
                                },
                                enabled = !state.isBusy,
                                modifier = Modifier.fillMaxWidth()
                            )
                            PerformanceSecondaryButton(
                                text = "Lưu bản PDF nội bộ (filesDir/reports)",
                                onClick = { viewModel.exportLocalAppPdf(context) },
                                enabled = !state.isBusy,
                                modifier = Modifier.fillMaxWidth()
                            )
                            PerformanceSecondaryButton(
                                text = "In / Lưu PDF qua Android PrintManager",
                                onClick = { viewModel.printReport(context) },
                                enabled = !state.isBusy,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    PerformanceSecondaryButton(
                        text = "Quay lại",
                        onClick = viewModel::prevStep,
                        enabled = state.currentStep > 1,
                        modifier = Modifier.weight(1f)
                    )
                    PerformancePrimaryButton(
                        text = "Bước tiếp theo",
                        onClick = viewModel::nextStep,
                        enabled = state.currentStep < 5,
                        modifier = Modifier.weight(1.2f)
                    )
                }
            }

            state.savedAuditSnapshot?.let { snap ->
                item {
                    PerformanceControlDeck {
                        Text(
                            text = "Snapshot Degree Audit lịch sử (bất biến): ${snap.id}",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "Đã lưu: ${snap.totalEarnedCredits}/${snap.totalRequiredCredits} TC (${snap.algorithmVersion}). " +
                                "Bản xem trước báo cáo phía trên luôn tính lại theo dữ liệu và quy chế hiện hành (${state.activeRetakePolicy.label}).",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            if (state.savedVersions.isNotEmpty()) {
                item {
                    PerformanceSectionHeader(
                        title = "Lịch sử phiên bản báo cáo đã lưu",
                        trailing = "${state.savedVersions.size} bản"
                    )
                }
                items(state.savedVersions, key = { it.id }) { ver ->
                    AppCard(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "v${ver.versionNumber}: ${ver.title}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.weight(1f)
                                )
                                PerformanceBadge(
                                    text = if (ver.includeSimulation) "Có [MÔ PHỎNG]" else "Thực tế",
                                    tone = if (ver.includeSimulation) BadgeTone.TERTIARY else BadgeTone.PRIMARY
                                )
                            }
                            Text(
                                text = "${ver.fromSemester} → ${ver.toSemester} · ${ver.pageCount} trang",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}
