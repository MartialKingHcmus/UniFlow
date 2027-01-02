package vn.hcmus.uniflow.feature.performance.ui.simulator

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
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt
import vn.hcmus.uniflow.core.designsystem.AppCard
import vn.hcmus.uniflow.core.designsystem.AppPageTitle
import vn.hcmus.uniflow.core.designsystem.AppTopBar
import vn.hcmus.uniflow.core.designsystem.frostedOutlinedFieldColors
import vn.hcmus.uniflow.core.designsystem.pageContainerColor
import vn.hcmus.uniflow.feature.performance.domain.model.GradingScalePreset
import vn.hcmus.uniflow.feature.performance.domain.model.GraduationClassification
import vn.hcmus.uniflow.feature.performance.domain.model.RetakePolicy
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
import vn.hcmus.uniflow.feature.performance.ui.components.PerformanceSectionHeader

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GpaSimulatorScreen(
    viewModel: SimulatorViewModel = remember { SimulatorViewModel() }
) {
    DisposableEffect(viewModel) {
        onDispose { viewModel.dispose() }
    }

    val state by viewModel.uiState.collectAsState()
    var scenarioNameInput by remember { mutableStateOf("") }
    var selectedOverrideGrade by remember { mutableDoubleStateOf(3.5) }
    var selectedCourseId by remember { mutableStateOf("") }

    Scaffold(
        containerColor = pageContainerColor,
        topBar = {
            AppTopBar(
                title = {
                    AppPageTitle("GPA & Mục tiêu tốt nghiệp")
                }
            )
        }
    ) { innerPadding ->
        when (val currentState = state) {
            is SimulatorUiState.Loading -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator()
                }
            }
            is SimulatorUiState.Empty -> {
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
            is SimulatorUiState.Error -> {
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
            is SimulatorUiState.Success -> {
                val data = currentState.data
                val sim = data.simulation
                val fieldColors = frostedOutlinedFieldColors()
                val earnedFraction = if (data.goal.totalRequiredCredits > 0) {
                    sim.earnedCredits.toFloat() / data.goal.totalRequiredCredits.toFloat()
                } else {
                    0f
                }

                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    data.feedbackMessage?.let { msg ->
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
                                KpiMetric(
                                    value = sim.nullableCurrentGpa?.toString() ?: "--",
                                    label = if (data.gradingPolicy.verifiedWithUniversity) {
                                        "GPA thực tế"
                                    } else {
                                        "GPA dự thảo"
                                    }
                                ),
                                KpiMetric(
                                    value = "${sim.earnedCredits}/${data.goal.totalRequiredCredits}",
                                    label = "Tín chỉ"
                                ),
                                KpiMetric(
                                    value = if (sim.alreadyAchieved) "0.0" else "${sim.requiredAverage}",
                                    label = "Cần đạt",
                                    accent = sim.isFeasible
                                )
                            )
                        )
                    }

                    // Compact Progress Rail + Honest Draft Status Card (retains "THỰC TẾ" label)
                    item {
                        PerformanceControlDeck(contentPadding = PaddingValues(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    PerformanceBadge(text = "THỰC TẾ", tone = BadgeTone.PRIMARY)
                                    Text(
                                        text = "${sim.gpaCredits} TC tính GPA · Còn ${sim.remainingCredits} TC",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text(
                                    text = sim.maxPossibleGpa?.let { "Trần $it" } ?: "--",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            PerformanceProgressBar(
                                progress = earnedFraction,
                                secondaryProgress = (earnedFraction + 0.10f).coerceAtMost(1f),
                                heightDp = 9
                            )
                            Text(
                                text = "Thang quy đổi: ${data.gradingPolicy.presetDisplayLabel()}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (!data.gradingPolicy.verifiedWithUniversity) {
                                Text(
                                    text = "Đổi thang điểm chỉ tính lại preview hiện hành, không ghi đè điểm hay snapshot đã lưu.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    // Direction 3: Unified Control Deck (collapses 4 chip sections into 1 crisp Frosted card)
                    item {
                        PerformanceControlDeck(contentPadding = PaddingValues(14.dp)) {
                            // Row 1: Retake policy
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Quy chế",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold
                                )
                                Row(
                                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    RetakePolicy.entries.forEach { pol ->
                                        val shortLabel = when (pol) {
                                            RetakePolicy.BEST -> "Cao nhất"
                                            RetakePolicy.LATEST -> "Gần nhất"
                                        }
                                        PerformanceOptionPill(
                                            label = shortLabel,
                                            selected = data.gradingPolicy.retakePolicy == pol,
                                            onClick = { viewModel.selectRetakePolicy(pol) }
                                        )
                                    }
                                }
                            }
                            PerformanceDeckDivider()

                            // Row 2: Scale preset (short non-overflowing pills!)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Thang quy đổi",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold
                                )
                                Row(
                                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    GradingScalePreset.entries.forEach { preset ->
                                        val shortLabel = when (preset) {
                                            GradingScalePreset.MOET_TT08_2021 -> "MOET ≥ 4.0"
                                            GradingScalePreset.HCMUS_PASS_5_0 -> "HCMUS ≥ 5.0"
                                        }
                                        PerformanceOptionPill(
                                            label = shortLabel,
                                            selected = data.gradingPolicy.activePreset() == preset,
                                            onClick = { viewModel.selectScalePreset(preset) }
                                        )
                                    }
                                }
                            }
                            PerformanceDeckDivider()

                            // Row 3: Target classification
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Mục tiêu",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold
                                )
                                Row(
                                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    listOf(
                                        GraduationClassification.EXCELLENT to "XS 3.6",
                                        GraduationClassification.GOOD to "Giỏi 3.2",
                                        GraduationClassification.FAIR to "Khá 2.5"
                                    ).forEach { (cls, label) ->
                                        PerformanceOptionPill(
                                            label = label,
                                            selected = data.goal.classification == cls,
                                            onClick = { viewModel.selectClassification(cls) },
                                            tonal = true
                                        )
                                    }
                                }
                            }
                            PerformanceDeckDivider()

                            // Row 4: Total required credits
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Tổng TC",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    listOf(130, 138, 140).forEach { credits ->
                                        PerformanceOptionPill(
                                            label = "$credits",
                                            selected = data.goal.totalRequiredCredits == credits,
                                            onClick = { viewModel.updateTotalRequiredCredits(credits) }
                                        )
                                    }
                                }
                            }
                            PerformanceDeckDivider()

                            // Feasibility result inline at bottom of deck
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                    Text(
                                        text = when {
                                            sim.alreadyAchieved -> "Đã đạt vượt mục tiêu ${data.goal.classification.label}"
                                            else -> "Cần TB ${sim.requiredAverage} / 4.00 cho ${sim.remainingCredits} TC (${data.goal.classification.label})"
                                        },
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (sim.isFeasible) {
                                            MaterialTheme.colorScheme.onSurface
                                        } else {
                                            MaterialTheme.colorScheme.error
                                        }
                                    )
                                    Text(
                                        text = when {
                                            sim.alreadyAchieved -> "Bảo đảm mục tiêu ngay cả với điểm tối thiểu."
                                            sim.isFeasible -> "Khả thi trong số tín chỉ còn lại."
                                            else -> "Vượt 4.00 · tối đa có thể đạt ${sim.maxPossibleGpa ?: "--"}."
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (sim.isFeasible) {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        } else {
                                            MaterialTheme.colorScheme.error
                                        }
                                    )
                                }
                                PerformanceBadge(
                                    text = if (sim.isFeasible) "Khả thi" else "Vượt trần",
                                    tone = if (sim.isFeasible) BadgeTone.PRIMARY else BadgeTone.ERROR
                                )
                            }
                        }
                    }

                    // Scenario Builder Card
                    item {
                        PerformanceSectionHeader(title = "Kịch bản mô phỏng (tách biệt dữ liệu thật)")
                        Spacer(modifier = Modifier.height(6.dp))
                        val targetCourse = data.courses.firstOrNull { it.id == selectedCourseId }
                            ?: data.courses.firstOrNull()
                        if (targetCourse != null) {
                            PerformanceControlDeck {
                                Text(
                                    text = "Chọn môn giả định:",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Row(
                                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    data.courses.forEach { course ->
                                        PerformanceOptionPill(
                                            label = course.code,
                                            selected = targetCourse.id == course.id,
                                            onClick = { selectedCourseId = course.id },
                                            tonal = true
                                        )
                                    }
                                }
                                OutlinedTextField(
                                    value = scenarioNameInput,
                                    onValueChange = { scenarioNameInput = it },
                                    label = { Text("Tên kịch bản (VD: Học lại ${targetCourse.code})") },
                                    singleLine = true,
                                    colors = fieldColors,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Text(
                                    text = "Điểm dự kiến hệ 4: $selectedOverrideGrade",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Slider(
                                    value = selectedOverrideGrade.toFloat(),
                                    onValueChange = { raw ->
                                        selectedOverrideGrade = (raw * 10f).roundToInt() / 10.0
                                    },
                                    valueRange = 0f..4f
                                )
                                Row(
                                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    listOf(2.0, 3.0, 3.5, 4.0).forEach { g ->
                                        PerformanceOptionPill(
                                            label = "Điểm $g",
                                            selected = selectedOverrideGrade == g,
                                            onClick = { selectedOverrideGrade = g },
                                            tonal = true
                                        )
                                    }
                                }
                                PerformancePrimaryButton(
                                    text = "Thêm kịch bản mô phỏng",
                                    onClick = {
                                        viewModel.createScenario(
                                            name = scenarioNameInput,
                                            courseId = targetCourse.id,
                                            predictedScore4 = selectedOverrideGrade
                                        )
                                        scenarioNameInput = ""
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }

                    if (data.scenarios.isNotEmpty()) {
                        item {
                            PerformanceControlDeck {
                                Text(
                                    text = "Bảng so sánh Thực tế vs [MÔ PHỎNG]",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "Mức GPA thực tế",
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "${sim.currentGpa} / 4.00",
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                data.scenarios.forEach { sc ->
                                    PerformanceDeckDivider()
                                    val scGpa = sc.simulatedGpa
                                    val deltaText = if (scGpa != null) {
                                        val delta = ((scGpa - sim.currentGpa) * 100.0).roundToInt() / 100.0
                                        if (delta >= 0) "+$delta" else "$delta"
                                    } else {
                                        "--"
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "[MÔ PHỎNG] ${sc.name}",
                                            style = MaterialTheme.typography.bodySmall,
                                            modifier = Modifier.weight(1f)
                                        )
                                        PerformanceBadge(
                                            text = "${scGpa ?: "--"} ($deltaText)",
                                            tone = if (scGpa != null && scGpa >= sim.currentGpa) {
                                                BadgeTone.PRIMARY
                                            } else {
                                                BadgeTone.ERROR
                                            }
                                        )
                                    }
                                }
                            }
                        }

                        items(data.scenarios, key = { it.id }) { sc ->
                            AppCard(modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "MÔ PHỎNG · ${sc.name}",
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Text(
                                            text = "GPA dự kiến: ${sc.simulatedGpa ?: "--"} / 4.00",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    TextButton(onClick = { viewModel.deleteScenario(sc.id) }) {
                                        Text("Xóa")
                                    }
                                }
                            }
                        }
                    }

                    if (data.semesterHistory.isNotEmpty()) {
                        item {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                PerformanceSectionHeader(title = "Biến thiên GPA qua các học kỳ")
                                PerformanceControlDeck {
                                    data.semesterHistory.forEachIndexed { idx, point ->
                                        if (idx > 0) PerformanceDeckDivider()
                                        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Text(
                                                    text = point.semester,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    fontWeight = FontWeight.Medium
                                                )
                                                Text(
                                                    text = "${point.gpa} / 4.00",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                            PerformanceProgressBar(
                                                progress = (point.gpa / 4.0).toFloat().coerceIn(0f, 1f),
                                                heightDp = 7,
                                                useSecondaryAccent = false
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
}
