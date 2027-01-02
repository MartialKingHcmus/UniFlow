package vn.hcmus.uniflow.feature.performance.ui.assessment

import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import kotlin.math.abs
import vn.hcmus.uniflow.core.designsystem.AppCard
import vn.hcmus.uniflow.core.designsystem.AppPageTitle
import vn.hcmus.uniflow.core.designsystem.AppTopBar
import vn.hcmus.uniflow.core.designsystem.frostedOutlinedFieldColors
import vn.hcmus.uniflow.core.designsystem.pageContainerColor
import vn.hcmus.uniflow.feature.performance.domain.model.CourseStatus
import vn.hcmus.uniflow.feature.performance.domain.usecase.AssessmentScore
import vn.hcmus.uniflow.feature.performance.domain.usecase.TargetCourseScoreResult
import vn.hcmus.uniflow.feature.performance.ui.components.BadgeTone
import vn.hcmus.uniflow.feature.performance.ui.components.KpiMetric
import vn.hcmus.uniflow.feature.performance.ui.components.PerformanceBadge
import vn.hcmus.uniflow.feature.performance.ui.components.PerformanceDeckDivider
import vn.hcmus.uniflow.feature.performance.ui.components.PerformanceFeedbackBanner
import vn.hcmus.uniflow.feature.performance.ui.components.PerformanceKpiStrip
import vn.hcmus.uniflow.feature.performance.ui.components.PerformanceOptionPill
import vn.hcmus.uniflow.feature.performance.ui.components.PerformancePrimaryButton
import vn.hcmus.uniflow.feature.performance.ui.components.PerformanceSecondaryButton

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CourseResultsScreen(
    viewModel: AssessmentViewModel = remember { AssessmentViewModel() }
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
                    AppPageTitle("Điểm môn & Thành phần")
                }
            )
        }
    ) { innerPadding ->
        when (val currentState = state) {
            is AssessmentUiState.Loading -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator()
                }
            }
            is AssessmentUiState.Empty -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .padding(24.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    AppCard(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = currentState.message,
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (currentState.availableCourseCount > 0) {
                                PerformancePrimaryButton(
                                    text = "Khởi tạo bảng điểm (${currentState.availableCourseCount} môn)",
                                    onClick = { viewModel.initializeMissingAttempts() },
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }
                }
            }
            is AssessmentUiState.Error -> {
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
            is AssessmentUiState.Success -> {
                val data = currentState.data
                val passedCount = data.rows.count { it.attempt.status == CourseStatus.PASSED }
                val pendingCount = data.rows.count { it.attempt.score10 == null }

                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        PerformanceKpiStrip(
                            items = listOf(
                                KpiMetric(value = "${data.rows.size}", label = "Lượt học"),
                                KpiMetric(value = "$passedCount", label = "Đã đạt", accent = true),
                                KpiMetric(value = "$pendingCount", label = "Chưa có điểm")
                            )
                        )
                    }

                    data.feedbackMessage?.let { msg ->
                        item {
                            PerformanceFeedbackBanner(
                                message = msg,
                                onDismiss = { viewModel.clearFeedback() }
                            )
                        }
                    }

                    if (data.unstartedCourseCount > 0) {
                        item {
                            PerformanceSecondaryButton(
                                text = "+ Khởi tạo ${data.unstartedCourseCount} môn chưa có lượt học",
                                onClick = { viewModel.initializeMissingAttempts() },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }

                    data.validationError?.let { err ->
                        item {
                            Text(
                                text = err,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                    }

                    items(data.rows, key = { it.attempt.id }) { row ->
                        CourseResultCard(
                            row = row,
                            targetScore10 = data.targetScore10,
                            onSelectTargetScore = { viewModel.setTargetScore(it) },
                            isExpanded = row.attempt.id == data.expandedAttemptId,
                            onToggleExpand = { viewModel.toggleExpanded(row.attempt.id) },
                            onInputChanged = { viewModel.clearValidationError() },
                            onSave = { names, weights, scores ->
                                viewModel.saveAssessmentDraft(row.attempt.id, names, weights, scores)
                            },
                            onAddRetake = { viewModel.addRetake(row.course.id) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CourseResultCard(
    row: CourseResultRow,
    targetScore10: Double,
    onSelectTargetScore: (Double) -> Unit,
    isExpanded: Boolean,
    onToggleExpand: () -> Unit,
    onInputChanged: () -> Unit,
    onSave: (List<String>, List<String>, List<String>) -> Unit,
    onAddRetake: () -> Unit
) {
    val gradeTone = when (row.attempt.status) {
        CourseStatus.FAILED -> BadgeTone.ERROR
        CourseStatus.PASSED -> BadgeTone.PRIMARY
        else -> BadgeTone.TERTIARY
    }
    val isExempt = !row.course.countsInGpa && !row.course.countsTowardEarnedCredits
    val fieldColors = frostedOutlinedFieldColors()

    AppCard(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onToggleExpand)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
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
                        PerformanceBadge(
                            text = row.course.code,
                            tone = if (isExempt) BadgeTone.MUTED else BadgeTone.PRIMARY
                        )
                        if (isExempt) {
                            PerformanceBadge(text = "Miễn GPA", tone = BadgeTone.MUTED)
                        }
                    }
                    Text(
                        text = row.course.name,
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "Lần ${row.attempt.attemptNumber} · ${row.course.semester} · ${row.course.credits} TC · ${row.attempt.status.displayName}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Column(
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    PerformanceBadge(
                        text = row.attempt.letterGrade ?: "--",
                        tone = gradeTone
                    )
                    Text(
                        text = row.attempt.score10?.let { "10: $it | 4: ${row.attempt.score4}" }
                            ?: (row.targetResult.currentWeighted?.let { "Tạm: $it" } ?: "Chưa có điểm"),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (isExpanded) {
                PerformanceDeckDivider()
                val items = row.attempt.assessments.ifEmpty {
                    listOf(
                        AssessmentScore("Quá trình", 30.0, null),
                        AssessmentScore("Giữa kỳ", 20.0, null),
                        AssessmentScore("Cuối kỳ", 50.0, null)
                    )
                }
                var draftWeights by remember(row.attempt.id, items) {
                    mutableStateOf(items.map { it.weightPercent.toInt().toString() })
                }
                var draftScores by remember(row.attempt.id, items) {
                    mutableStateOf(items.map { it.score10?.toString() ?: "" })
                }

                items.forEachIndexed { idx, item ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = draftScores.getOrElse(idx) { "" },
                            onValueChange = { value ->
                                onInputChanged()
                                draftScores = draftScores.toMutableList().also { list ->
                                    if (idx < list.size) list[idx] = value
                                }
                            },
                            label = { Text("${item.name} (0-10)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            colors = fieldColors,
                            modifier = Modifier.weight(1.4f)
                        )
                        OutlinedTextField(
                            value = draftWeights.getOrElse(idx) { "" },
                            onValueChange = { value ->
                                onInputChanged()
                                draftWeights = draftWeights.toMutableList().also { list ->
                                    if (idx < list.size) list[idx] = value
                                }
                            },
                            label = { Text("Tỷ trọng %") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            colors = fieldColors,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                TargetScorePreviewBox(
                    targetScore10 = targetScore10,
                    targetResult = row.targetResult,
                    onSelectTarget = onSelectTargetScore
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (row.attempt.score10 != null) {
                        PerformanceSecondaryButton(
                            text = if (row.attempt.isPassed) "Học cải thiện" else "Học lại",
                            onClick = onAddRetake,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    PerformancePrimaryButton(
                        text = "Lưu & Quy đổi",
                        onClick = { onSave(items.map { it.name }, draftWeights, draftScores) },
                        modifier = Modifier.weight(1.2f)
                    )
                }
            }
        }
    }
}

@Composable
private fun TargetScorePreviewBox(
    targetScore10: Double,
    targetResult: TargetCourseScoreResult,
    onSelectTarget: (Double) -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = "Tính điểm cần đạt phần còn lại (mục tiêu $targetScore10)",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold
        )
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            listOf(6.5, 7.0, 8.0, 8.5, 9.0).forEach { preset ->
                PerformanceOptionPill(
                    label = "$preset",
                    selected = abs(targetScore10 - preset) < 0.01,
                    onClick = { onSelectTarget(preset) },
                    tonal = true
                )
            }
        }
        val summaryText = when {
            targetResult.remainingWeightPercent <= 0.0 ->
                "Đã đủ các cột điểm (${targetResult.currentWeighted ?: "Chưa có"})."
            targetResult.alreadyAchieved ->
                "Đã đạt mục tiêu ngay cả khi phần còn lại (${targetResult.remainingWeightPercent.toInt()}%) bằng 0."
            targetResult.isFeasible ->
                "Cần TB ${targetResult.neededAverage} cho ${targetResult.remainingWeightPercent.toInt()}% còn lại (tối đa đạt ${targetResult.maxAchievable})."
            else ->
                "Không khả thi — cao nhất chỉ đạt ${targetResult.maxAchievable} (cần ${targetResult.neededAverage} > 10.0)."
        }
        Text(
            text = summaryText,
            style = MaterialTheme.typography.bodySmall,
            color = if (targetResult.isFeasible || targetResult.alreadyAchieved) {
                MaterialTheme.colorScheme.secondary
            } else {
                MaterialTheme.colorScheme.error
            }
        )
    }
}
