package vn.hcmus.uniflow.feature.performance.ui.planner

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
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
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
import vn.hcmus.uniflow.core.designsystem.AppCard
import vn.hcmus.uniflow.core.designsystem.AppPageTitle
import vn.hcmus.uniflow.core.designsystem.AppTopBar
import vn.hcmus.uniflow.core.designsystem.pageContainerColor
import vn.hcmus.uniflow.feature.performance.domain.model.AuditAllocationStatus
import vn.hcmus.uniflow.feature.performance.domain.model.BlockAuditStatus
import vn.hcmus.uniflow.feature.performance.ui.components.BadgeTone
import vn.hcmus.uniflow.feature.performance.ui.components.KpiMetric
import vn.hcmus.uniflow.feature.performance.ui.components.PerformanceBadge
import vn.hcmus.uniflow.feature.performance.ui.components.PerformanceControlDeck
import vn.hcmus.uniflow.feature.performance.ui.components.PerformanceDeckDivider
import vn.hcmus.uniflow.feature.performance.ui.components.PerformanceFeedbackBanner
import vn.hcmus.uniflow.feature.performance.ui.components.PerformanceKpiStrip
import vn.hcmus.uniflow.feature.performance.ui.components.PerformanceOptionPill
import vn.hcmus.uniflow.feature.performance.ui.components.PerformancePrimaryButton
import vn.hcmus.uniflow.feature.performance.ui.components.PerformanceProgressBar
import vn.hcmus.uniflow.feature.performance.ui.components.PerformanceSecondaryButton
import vn.hcmus.uniflow.feature.performance.ui.components.PerformanceSectionHeader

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
                    PerformancePrimaryButton(text = "Thử lại", onClick = { viewModel.retry() })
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
                            PerformanceFeedbackBanner(
                                message = msg,
                                onDismiss = { viewModel.clearFeedback() }
                            )
                        }
                    }

                    // Direction 3: 3-column Frosted KPI Strip
                    item {
                        PerformanceKpiStrip(
                            items = listOf(
                                KpiMetric(value = "$overallPct%", label = "Hoàn thành", accent = true),
                                KpiMetric(
                                    value = "${summary.earnedCredits}/${summary.totalRequiredCredits}",
                                    label = "Tín chỉ"
                                ),
                                KpiMetric(
                                    value = "${summary.cumulativeGpa}",
                                    label = if (currentState.gradingPolicy.verifiedWithUniversity) {
                                        "GPA thật"
                                    } else {
                                        "GPA dự thảo"
                                    }
                                )
                            )
                        )
                    }

                    // Progress Rail & Audit Snapshot Deck
                    item {
                        PerformanceControlDeck {
                            Text(
                                text = "Tín chỉ tích lũy: ${summary.earnedCredits}/${summary.totalRequiredCredits} TC ($overallPct%)",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            PerformanceProgressBar(
                                progress = summary.overallPercent,
                                heightDp = 9
                            )
                            Text(
                                text = if (currentState.gradingPolicy.verifiedWithUniversity) {
                                    "GPA thật: ${summary.cumulativeGpa}/4.00 · Còn ${summary.remainingRequiredCourses.size} môn bắt buộc"
                                } else {
                                    "GPA ước tính (dự thảo): ${summary.cumulativeGpa}/4.00 · Còn ${summary.remainingRequiredCourses.size} môn bắt buộc"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "Thang điểm: ${currentState.gradingPolicy.presetDisplayLabel()}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (audit != null) {
                                PerformanceDeckDivider()
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    PerformanceBadge(
                                        text = "MRV: ${audit.allocationStatus.name}",
                                        tone = BadgeTone.SECONDARY
                                    )
                                    PerformanceSecondaryButton(
                                        text = "Lưu snapshot",
                                        onClick = { viewModel.saveAuditSnapshot() }
                                    )
                                }
                            }
                        }
                    }

                    if (audit != null && audit.allocationStatus == AuditAllocationStatus.HEURISTIC_FALLBACK_BOUNDED) {
                        item {
                            AppCard(
                                modifier = Modifier.fillMaxWidth(),
                                colors = CardDefaults.outlinedCardColors(
                                    containerColor = MaterialTheme.colorScheme.tertiaryContainer
                                )
                            ) {
                                Text(
                                    text = "Chạm giới hạn tìm kiếm (${audit.maxExpandedStates} trạng thái): đang hiển thị phân bổ tốt nhất và cho phép đối chiếu tay.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onTertiaryContainer,
                                    modifier = Modifier.padding(14.dp)
                                )
                            }
                        }
                    }

                    item {
                        PerformanceSectionHeader(title = "Đối chiếu theo khối kiến thức (Degree Audit)")
                    }

                    if (audit != null) {
                        item {
                            PerformanceControlDeck {
                                audit.blockSummaries.forEachIndexed { idx, block ->
                                    if (idx > 0) PerformanceDeckDivider()
                                    val tone = when (block.status) {
                                        BlockAuditStatus.PASSED -> BadgeTone.PRIMARY
                                        BlockAuditStatus.NOT_MET -> BadgeTone.ERROR
                                        BlockAuditStatus.UNKNOWN_RULE -> BadgeTone.TERTIARY
                                    }
                                    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = block.blockName,
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = FontWeight.SemiBold,
                                                modifier = Modifier.weight(1f)
                                            )
                                            PerformanceBadge(
                                                text = "${block.status.label} · ${block.earnedCredits}/${block.requiredCredits} TC",
                                                tone = tone
                                            )
                                        }
                                        PerformanceProgressBar(
                                            progress = block.progressPercent,
                                            heightDp = 7,
                                            useSecondaryAccent = false
                                        )
                                        Text(
                                            text = block.explanation,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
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
                                PerformanceSectionHeader(
                                    title = "Chỉnh tay phân bổ khối kiến thức",
                                    trailingAction = if (currentState.manualOverrides.isNotEmpty()) {
                                        {
                                            PerformanceSecondaryButton(
                                                text = "Đặt lại mặc định",
                                                onClick = { viewModel.clearManualOverrides() }
                                            )
                                        }
                                    } else {
                                        null
                                    }
                                )
                            }
                            items(audit.allocationResult.entries.toList(), key = { "ovr_${it.key}" }) { (courseCode, assignedBlockId) ->
                                AppCard(modifier = Modifier.fillMaxWidth()) {
                                    Column(
                                        modifier = Modifier.padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        val isOverridden = courseCode in currentState.manualOverrides
                                        Text(
                                            text = if (isOverridden) "$courseCode (Đã chỉnh tay)" else courseCode,
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Row(
                                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            audit.blockSummaries.forEach { block ->
                                                PerformanceOptionPill(
                                                    label = block.blockName,
                                                    selected = assignedBlockId == block.blockId,
                                                    onClick = {
                                                        val nextId = if (assignedBlockId == block.blockId && isOverridden) null else block.blockId
                                                        viewModel.setManualBlockOverride(courseCode, nextId)
                                                    },
                                                    tonal = true
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        if (audit.unknownRules.isNotEmpty()) {
                            item {
                                PerformanceSectionHeader(title = "Điều kiện cần đối chiếu thêm")
                            }
                            item {
                                PerformanceControlDeck {
                                    audit.unknownRules.forEachIndexed { idx, rule ->
                                        if (idx > 0) PerformanceDeckDivider()
                                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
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
                    }

                    item {
                        PerformanceSectionHeader(
                            title = "Các môn bắt buộc còn nợ",
                            trailing = "${summary.remainingRequiredCourses.size} môn"
                        )
                    }

                    if (summary.remainingRequiredCourses.isEmpty()) {
                        item {
                            AppCard(modifier = Modifier.fillMaxWidth()) {
                                Text(
                                    text = "Bạn đã hoàn thành toàn bộ môn bắt buộc trong khung.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.secondary,
                                    fontWeight = FontWeight.Medium,
                                    modifier = Modifier.padding(14.dp)
                                )
                            }
                        }
                    } else {
                        items(summary.remainingRequiredCourses, key = { it.id }) { course ->
                            val missingPrereqs = course.prereqCodes.filterNot { it in currentState.passedCourseCodes }
                            AppCard(modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .weight(1f)
                                            .padding(end = 10.dp),
                                        verticalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            PerformanceBadge(text = course.code, tone = BadgeTone.PRIMARY)
                                            PerformanceBadge(text = "${course.credits} TC", tone = BadgeTone.MUTED)
                                        }
                                        Text(
                                            text = course.name,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Text(
                                            text = "Kỳ ${course.semesterNumber} · ${course.knowledgeBlock.displayName}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        PerformanceBadge(
                                            text = if (missingPrereqs.isEmpty()) {
                                                "Sẵn sàng đăng ký"
                                            } else {
                                                "Cần học trước: ${missingPrereqs.joinToString(", ")}"
                                            },
                                            tone = if (missingPrereqs.isEmpty()) BadgeTone.PRIMARY else BadgeTone.ERROR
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
}
