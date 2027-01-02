package vn.hcmus.uniflow.feature.performance.ui.planner

import vn.hcmus.uniflow.core.designsystem.AppTopBar
import vn.hcmus.uniflow.core.designsystem.AppPageTitle
import vn.hcmus.uniflow.core.designsystem.pageContainerColor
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
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt
import vn.hcmus.uniflow.feature.performance.domain.model.AuditAllocationStatus
import vn.hcmus.uniflow.feature.performance.domain.model.BlockAuditStatus

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GraduationProgressScreen(
    viewModel: ProgressViewModel = remember { ProgressViewModel() }
) {
    DisposableEffect(viewModel) {
        onDispose { viewModel.dispose() }
    }

    val state by viewModel.uiState.collectAsState()

    Scaffold(
        containerColor = pageContainerColor,
        topBar = {
            AppTopBar(
                title = {
                    AppPageTitle("Tiến độ & Degree Audit")
                }
            )
        }
    ) { innerPadding ->
        when (val currentState = state) {
            is ProgressUiState.Loading -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator()
                }
            }
            is ProgressUiState.Empty -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = currentState.message,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            is ProgressUiState.Error -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .padding(24.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = currentState.message,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.error
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Button(onClick = { viewModel.retry() }) {
                        Text("Thử lại")
                    }
                }
            }
            is ProgressUiState.Success -> {
                val summary = currentState.summary
                val audit = currentState.degreeAudit
                val overallPct = (summary.overallPercent * 100).roundToInt()

                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    currentState.feedbackMessage?.let { msg ->
                        item {
                            AssistChip(
                                onClick = { viewModel.clearFeedback() },
                                label = { Text("$msg (Chạm để ẩn)") }
                            )
                        }
                    }

                    item {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Text(
                                    text = "Tín chỉ tích lũy: ${summary.earnedCredits}/${summary.totalRequiredCredits} TC ($overallPct%)",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                LinearProgressIndicator(
                                    progress = { summary.overallPercent },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(8.dp)
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = if (currentState.gradingPolicy.verifiedWithUniversity) {
                                        "GPA thật: ${summary.cumulativeGpa}/4.00 · Còn ${summary.remainingRequiredCourses.size} môn bắt buộc"
                                    } else {
                                        "GPA ước tính (dự thảo): ${summary.cumulativeGpa}/4.00 · Còn ${summary.remainingRequiredCourses.size} môn bắt buộc"
                                    },
                                    style = MaterialTheme.typography.bodySmall
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = "Thang điểm: ${currentState.gradingPolicy.presetDisplayLabel()}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                                )
                                if (audit != null) {
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "Kiểm toán MRV: ${audit.allocationStatus.name}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        OutlinedButton(onClick = { viewModel.saveAuditSnapshot() }) {
                                            Text("Lưu snapshot")
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (audit != null && audit.allocationStatus == AuditAllocationStatus.HEURISTIC_FALLBACK_BOUNDED) {
                        item {
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer)
                            ) {
                                Text(
                                    text = "Chạm giới hạn tìm kiếm (${audit.maxExpandedStates} trạng thái): đang hiển thị phân bổ tốt nhất và cho phép đối chiếu tay.",
                                    style = MaterialTheme.typography.bodySmall,
                                    modifier = Modifier.padding(12.dp)
                                )
                            }
                        }
                    }

                    item {
                        Text(
                            text = "Đối chiếu theo khối kiến thức (Degree Audit)",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    if (audit != null) {
                        items(audit.blockSummaries, key = { it.blockId }) { block ->
                            val statusColor = when (block.status) {
                                BlockAuditStatus.PASSED -> MaterialTheme.colorScheme.primary
                                BlockAuditStatus.NOT_MET -> MaterialTheme.colorScheme.error
                                BlockAuditStatus.UNKNOWN_RULE -> MaterialTheme.colorScheme.tertiary
                            }
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
                            ) {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = block.blockName,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Text(
                                            text = "${block.status.label} · ${block.earnedCredits}/${block.requiredCredits} TC",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = statusColor,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    LinearProgressIndicator(
                                        progress = { block.progressPercent },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(6.dp)
                                    )
                                    Text(
                                        text = block.explanation,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }

                        val unmatched = audit.allocationResult.filterValues { it == "UNMATCHED" }.keys.toList()
                        if (unmatched.isNotEmpty()) {
                            item {
                                Text(
                                    text = "Môn dư / chưa khớp khối (${unmatched.size}): ${unmatched.joinToString(", ")}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.tertiary
                                )
                            }
                        }

                        if (audit.allocationResult.isNotEmpty() && audit.blockSummaries.isNotEmpty()) {
                            item {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Chỉnh tay phân bổ khối kiến thức",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    if (currentState.manualOverrides.isNotEmpty()) {
                                        OutlinedButton(onClick = { viewModel.clearManualOverrides() }) {
                                            Text("Đặt lại mặc định")
                                        }
                                    }
                                }
                            }
                            items(audit.allocationResult.entries.toList(), key = { "ovr_${it.key}" }) { (courseCode, assignedBlockId) ->
                                Card(
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
                                ) {
                                    Column(
                                        modifier = Modifier.padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        val isOverridden = courseCode in currentState.manualOverrides
                                        Text(
                                            text = if (isOverridden) "$courseCode (Đã chỉnh tay)" else courseCode,
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Row(
                                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            audit.blockSummaries.forEach { block ->
                                                FilterChip(
                                                    selected = assignedBlockId == block.blockId,
                                                    onClick = {
                                                        val nextId = if (assignedBlockId == block.blockId && isOverridden) null else block.blockId
                                                        viewModel.setManualBlockOverride(courseCode, nextId)
                                                    },
                                                    label = { Text(block.blockName) }
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        if (audit.unknownRules.isNotEmpty()) {
                            item {
                                Text(
                                    text = "Điều kiện cần đối chiếu thêm",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            items(audit.unknownRules, key = { it.ruleId }) { rule ->
                                Card(
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
                                ) {
                                    Column(modifier = Modifier.padding(12.dp)) {
                                        Text(
                                            text = "${rule.title} (Chưa rõ quy chế)",
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.tertiary
                                        )
                                        Text(
                                            text = rule.reason,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }

                    item {
                        Text(
                            text = "Các môn bắt buộc còn nợ (${summary.remainingRequiredCourses.size})",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    if (summary.remainingRequiredCourses.isEmpty()) {
                        item {
                            Text(
                                text = "Bạn đã hoàn thành toàn bộ môn bắt buộc trong khung.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    } else {
                        items(summary.remainingRequiredCourses, key = { it.id }) { course ->
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "${course.code} · ${course.name}",
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Text(
                                            text = "Kỳ ${course.semesterNumber} · ${course.knowledgeBlock.displayName}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        val missingPrereqs = course.prereqCodes.filterNot { it in currentState.passedCourseCodes }
                                        Text(
                                            text = if (missingPrereqs.isEmpty()) {
                                                "Sẵn sàng đăng ký"
                                            } else {
                                                "Cần học trước: ${missingPrereqs.joinToString(", ")}"
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (missingPrereqs.isEmpty()) {
                                                MaterialTheme.colorScheme.primary
                                            } else {
                                                MaterialTheme.colorScheme.error
                                            }
                                        )
                                    }
                                    Text(
                                        text = "${course.credits} TC",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
