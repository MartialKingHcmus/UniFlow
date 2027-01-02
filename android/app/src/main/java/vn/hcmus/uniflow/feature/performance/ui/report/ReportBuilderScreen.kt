package vn.hcmus.uniflow.feature.performance.ui.report

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import vn.hcmus.uniflow.core.designsystem.pageContainerColor
import vn.hcmus.uniflow.feature.performance.domain.model.ReportChartKind
import vn.hcmus.uniflow.feature.performance.domain.model.ReportSectionKind
import vn.hcmus.uniflow.feature.performance.domain.usecase.ReportLayoutBlock

@Composable
fun ReportBuilderScreen(
    viewModel: ReportViewModel
) {
    DisposableEffect(viewModel) {
        onDispose { viewModel.dispose() }
    }

    val state by viewModel.uiState.collectAsState()
    val context = LocalContext.current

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
                Button(onClick = viewModel::retry) {
                    Text("Thử lại")
                }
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
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(
                text = "Trình tạo Báo cáo học tập (5 bước)",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(6.dp))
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
                    FilterChip(
                        selected = state.currentStep == step,
                        onClick = { viewModel.setStep(step) },
                        label = { Text(label) }
                    )
                }
            }
            if (!state.activeGradingPolicy.verifiedWithUniversity) {
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Thang điểm: ${state.activeGradingPolicy.presetDisplayLabel()}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        state.statusMessage?.let { msg ->
            item {
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(msg, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodySmall)
                        TextButton(onClick = viewModel::clearStatus) { Text("Đóng") }
                    }
                }
            }
        }

        when (state.currentStep) {
            1 -> {
                item {
                    Card {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("Bước 1: Chọn kỳ & Thành phần báo cáo", fontWeight = FontWeight.SemiBold)
                            OutlinedTextField(
                                value = state.title,
                                onValueChange = viewModel::updateTitle,
                                label = { Text("Tiêu đề báo cáo") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            if (state.availableSemesters.isNotEmpty()) {
                                Text("Từ học kỳ:", style = MaterialTheme.typography.labelMedium)
                                Row(
                                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    state.availableSemesters.forEach { sem ->
                                        FilterChip(
                                            selected = state.fromSemester == sem,
                                            onClick = { viewModel.selectFromSemester(sem) },
                                            label = { Text(sem) }
                                        )
                                    }
                                }
                                Text("Đến học kỳ:", style = MaterialTheme.typography.labelMedium)
                                Row(
                                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    state.availableSemesters.forEach { sem ->
                                        FilterChip(
                                            selected = state.toSemester == sem,
                                            onClick = { viewModel.selectToSemester(sem) },
                                            label = { Text(sem) }
                                        )
                                    }
                                }
                            }
                            ReportSectionKind.entries.forEach { section ->
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Checkbox(
                                        checked = section in state.includedSections,
                                        onCheckedChange = { viewModel.toggleSection(section) }
                                    )
                                    Text(section.label)
                                }
                            }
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
            }

            2 -> {
                item {
                    Card {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Bước 2: Data Completeness Review", fontWeight = FontWeight.SemiBold)
                            if (state.missingItems.isEmpty()) {
                                Text(
                                    "Dữ liệu đầy đủ: tất cả môn đang xét đều đã có điểm và khớp quy tắc khối kiến thức.",
                                    color = MaterialTheme.colorScheme.primary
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
            }

            3 -> {
                item {
                    Card {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("Bước 3: Biểu đồ & Nhận xét cá nhân", fontWeight = FontWeight.SemiBold)
                            ReportChartKind.entries.forEach { chart ->
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Checkbox(
                                        checked = chart in state.chartSelections,
                                        onCheckedChange = { viewModel.toggleChart(chart) }
                                    )
                                    Text(chart.label)
                                }
                            }
                            OutlinedTextField(
                                value = state.commentary,
                                onValueChange = viewModel::updateCommentary,
                                label = { Text("Nhận xét / Kế hoạch học tập cá nhân") },
                                minLines = 3,
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedButton(onClick = viewModel::applyDefaultCommentaryTemplate) {
                                Text("Chèn nhận xét mẫu")
                            }
                        }
                    }
                }
            }

            4 -> {
                val doc = state.document
                val pages = doc?.pages.orEmpty()
                val currentPage = pages.getOrNull(state.previewPageIndex)
                item {
                    Card(
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    "Preview A4 (${pages.size} trang)",
                                    fontWeight = FontWeight.Bold
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    OutlinedButton(
                                        onClick = { viewModel.setPreviewPage(state.previewPageIndex - 1) },
                                        enabled = state.previewPageIndex > 0
                                    ) { Text("Trước") }
                                    OutlinedButton(
                                        onClick = { viewModel.setPreviewPage(state.previewPageIndex + 1) },
                                        enabled = state.previewPageIndex < pages.lastIndex
                                    ) { Text("Sau") }
                                }
                            }
                            if (currentPage == null) {
                                Text("Chưa có dữ liệu trang.")
                            } else {
                                currentPage.blocks.forEach { block ->
                                    when (block) {
                                        is ReportLayoutBlock.HeaderBlock -> {
                                            Text(block.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                            Text(block.subtitle, style = MaterialTheme.typography.bodySmall)
                                            if (block.includeSimulationBanner) {
                                                Box(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .background(MaterialTheme.colorScheme.tertiaryContainer)
                                                        .padding(6.dp)
                                                ) {
                                                    Text("[MÔ PHỎNG] Báo cáo kèm dữ liệu giả định", style = MaterialTheme.typography.labelMedium)
                                                }
                                            }
                                        }
                                        is ReportLayoutBlock.SummaryCardBlock -> {
                                            block.lines.forEach { l -> Text("• $l", style = MaterialTheme.typography.bodySmall) }
                                        }
                                        is ReportLayoutBlock.ChartBlock -> {
                                            Text(block.title, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodyMedium)
                                            block.bars.forEach { (label, ratio) ->
                                                Text("$label: ${(ratio.coerceIn(0f, 1f) * 100).toInt()}%", style = MaterialTheme.typography.labelSmall)
                                                LinearProgressIndicator(
                                                    progress = { ratio.coerceIn(0f, 1f) },
                                                    modifier = Modifier.fillMaxWidth()
                                                )
                                            }
                                        }
                                        is ReportLayoutBlock.TableChunkBlock -> {
                                            val tag = if (block.isSimulation) "[MÔ PHỎNG] " else ""
                                            Text("$tag${block.title}", fontWeight = FontWeight.SemiBold)
                                            Text(
                                                block.headers.joinToString(" | "),
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold
                                            )
                                            block.rows.forEach { r ->
                                                Text(r.joinToString(" | "), style = MaterialTheme.typography.bodySmall)
                                            }
                                        }
                                        is ReportLayoutBlock.TextBlock -> {
                                            val tag = if (block.isSimulation) "[MÔ PHỎNG] " else ""
                                            Text("$tag${block.heading}", fontWeight = FontWeight.SemiBold)
                                            block.paragraphs.forEach { p -> Text(p, style = MaterialTheme.typography.bodySmall) }
                                        }
                                    }
                                }
                                Text(
                                    currentPage.footerText,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            5 -> {
                item {
                    Card {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("Bước 5: Lưu Snapshot & Xuất PDF", fontWeight = FontWeight.SemiBold)
                            Button(
                                onClick = viewModel::saveReportVersion,
                                enabled = !state.isBusy,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Lưu ReportVersion lên tài khoản")
                            }
                            Button(
                                onClick = {
                                    val fileName = "UniFlow_Report_v${state.savedVersions.size + 1}.pdf"
                                    exportPdfLauncher.launch(fileName)
                                },
                                enabled = !state.isBusy,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Xuất & Tải PDF A4 (Chọn thư mục)")
                            }
                            OutlinedButton(
                                onClick = { viewModel.exportLocalAppPdf(context) },
                                enabled = !state.isBusy,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Lưu bản PDF nội bộ (filesDir/reports)")
                            }
                            OutlinedButton(
                                onClick = { viewModel.printReport(context) },
                                enabled = !state.isBusy,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("In / Lưu PDF qua Android PrintManager")
                            }
                        }
                    }
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                OutlinedButton(onClick = viewModel::prevStep, enabled = state.currentStep > 1) {
                    Text("Quay lại")
                }
                Button(onClick = viewModel::nextStep, enabled = state.currentStep < 5) {
                    Text("Bước tiếp theo")
                }
            }
        }

        state.savedAuditSnapshot?.let { snap ->
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            "Snapshot Degree Audit lịch sử (bất biến): ${snap.id}",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            "Đã lưu: ${snap.totalEarnedCredits}/${snap.totalRequiredCredits} TC (${snap.algorithmVersion}). " +
                                "Bản xem trước báo cáo phía trên luôn tính lại theo dữ liệu và quy chế hiện hành (${state.activeRetakePolicy.label}).",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        if (state.savedVersions.isNotEmpty()) {
            item {
                Text("Lịch sử phiên bản báo cáo đã lưu", style = MaterialTheme.typography.titleMedium)
            }
            items(state.savedVersions, key = { it.id }) { ver ->
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text("v${ver.versionNumber}: ${ver.title}", fontWeight = FontWeight.SemiBold)
                        Text(
                            "${ver.fromSemester} → ${ver.toSemester} · ${ver.pageCount} trang · " +
                                if (ver.includeSimulation) "Có [MÔ PHỎNG]" else "Chỉ dữ liệu thực",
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
