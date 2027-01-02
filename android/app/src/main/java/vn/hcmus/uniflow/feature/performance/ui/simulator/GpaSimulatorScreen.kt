package vn.hcmus.uniflow.feature.performance.ui.simulator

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
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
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
import vn.hcmus.uniflow.feature.performance.domain.model.GradingScalePreset
import vn.hcmus.uniflow.feature.performance.domain.model.GraduationClassification
import vn.hcmus.uniflow.feature.performance.domain.model.RetakePolicy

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
                    Button(onClick = { viewModel.retry() }) {
                        Text("Thử lại")
                    }
                }
            }
            is SimulatorUiState.Success -> {
                val data = currentState.data
                val sim = data.simulation

                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    data.feedbackMessage?.let { msg ->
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
                                    text = "THỰC TẾ",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = sim.nullableCurrentGpa?.let {
                                        val prefix = if (data.gradingPolicy.verifiedWithUniversity) {
                                            "GPA tích lũy thực tế"
                                        } else {
                                            "GPA ước tính (thang điểm dự thảo)"
                                        }
                                        "$prefix: $it / 4.00 (${sim.gpaCredits} TC tính GPA)"
                                    } ?: "GPA tích lũy hiện tại: Chưa có điểm (0 TC tính GPA)",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "Đã tích lũy: ${sim.earnedCredits}/${data.goal.totalRequiredCredits} TC · Còn lại: ${sim.remainingCredits} TC" +
                                        (sim.maxPossibleGpa?.let { " · Trần tối đa: $it" } ?: ""),
                                    style = MaterialTheme.typography.bodySmall
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = "Thang quy đổi: ${data.gradingPolicy.presetDisplayLabel()}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                                )
                            }
                        }
                    }

                    item {
                        Text(
                            text = "Quy chế học lại / cải thiện",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            RetakePolicy.entries.forEach { pol ->
                                FilterChip(
                                    selected = data.gradingPolicy.retakePolicy == pol,
                                    onClick = { viewModel.selectRetakePolicy(pol) },
                                    label = { Text(pol.label) }
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "Thang quy đổi điểm 10 → 4",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            GradingScalePreset.entries.forEach { preset ->
                                FilterChip(
                                    selected = data.gradingPolicy.activePreset() == preset,
                                    onClick = { viewModel.selectScalePreset(preset) },
                                    label = { Text(preset.label) }
                                )
                            }
                        }
                        if (!data.gradingPolicy.verifiedWithUniversity) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Cả 2 thang điểm đều là dự thảo cục bộ (chưa xác nhận chính thức với trường). Đổi thang điểm chỉ tính lại preview hiện hành và áp dụng cho lần lưu điểm mới, không ghi đè điểm hay snapshot đã lưu.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    item {
                        Text(
                            text = "Chọn mục tiêu xếp loại tốt nghiệp",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(
                                GraduationClassification.EXCELLENT,
                                GraduationClassification.GOOD,
                                GraduationClassification.FAIR
                            ).forEach { cls ->
                                FilterChip(
                                    selected = data.goal.classification == cls,
                                    onClick = { viewModel.selectClassification(cls) },
                                    label = { Text("${cls.label} (${cls.minGpa})") }
                                )
                            }
                        }
                    }

                    item {
                        Text(
                            text = "Tổng tín chỉ chương trình đào tạo",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(130, 138, 140).forEach { credits ->
                                FilterChip(
                                    selected = data.goal.totalRequiredCredits == credits,
                                    onClick = { viewModel.updateTotalRequiredCredits(credits) },
                                    label = { Text("$credits TC") }
                                )
                            }
                        }
                    }

                    item {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(
                                containerColor = if (sim.isFeasible) {
                                    MaterialTheme.colorScheme.surfaceContainerLow
                                } else {
                                    MaterialTheme.colorScheme.errorContainer
                                }
                            )
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Text(
                                    text = "Kết quả mô phỏng mục tiêu (${data.goal.classification.label})",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = when {
                                        sim.alreadyAchieved -> "Đã đạt vượt mục tiêu (GPA cần đạt cho phần còn lại: 0.0)."
                                        else -> "GPA trung bình cần đạt cho ${sim.remainingCredits} TC còn lại: ${sim.requiredAverage}"
                                    },
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (sim.isFeasible) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.error
                                    }
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = when {
                                        sim.alreadyAchieved -> "Mục tiêu đã bảo đảm ngay cả với điểm tối thiểu."
                                        sim.isFeasible -> "Mục tiêu khả thi trong số tín chỉ còn lại."
                                        else -> "Mục tiêu không khả thi (vượt quá 4.00; tối đa có thể đạt ${sim.maxPossibleGpa ?: "--"})."
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (sim.isFeasible) {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    } else {
                                        MaterialTheme.colorScheme.error
                                    }
                                )
                            }
                        }
                    }

                    item {
                        Text(
                            text = "Kịch bản mô phỏng (tách biệt dữ liệu thật)",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        val targetCourse = data.courses.firstOrNull { it.id == selectedCourseId }
                            ?: data.courses.firstOrNull()
                        if (targetCourse != null) {
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = "Chọn môn giả định:",
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                    Row(
                                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        data.courses.forEach { course ->
                                            FilterChip(
                                                selected = targetCourse.id == course.id,
                                                onClick = { selectedCourseId = course.id },
                                                label = { Text(course.code) }
                                            )
                                        }
                                    }
                                    OutlinedTextField(
                                        value = scenarioNameInput,
                                        onValueChange = { scenarioNameInput = it },
                                        label = { Text("Tên kịch bản (VD: Học lại ${targetCourse.code})") },
                                        singleLine = true,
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
                                            FilterChip(
                                                selected = selectedOverrideGrade == g,
                                                onClick = { selectedOverrideGrade = g },
                                                label = { Text("Điểm $g") }
                                            )
                                        }
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            viewModel.createScenario(
                                                name = scenarioNameInput,
                                                courseId = targetCourse.id,
                                                predictedScore4 = selectedOverrideGrade
                                            )
                                            scenarioNameInput = ""
                                        }
                                    ) {
                                        Text("Thêm kịch bản mô phỏng")
                                    }
                                }
                            }
                        }
                    }

                    if (data.scenarios.isNotEmpty()) {
                        item {
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = "Bảng so sánh Thực tế vs [MÔ PHỎNG]",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text("Mức GPA thực tế", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                                        Text("${sim.currentGpa} / 4.00", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                                    }
                                    data.scenarios.forEach { sc ->
                                        val scGpa = sc.simulatedGpa
                                        val deltaText = if (scGpa != null) {
                                            val delta = ((scGpa - sim.currentGpa) * 100.0).roundToInt() / 100.0
                                            if (delta >= 0) "+$delta" else "$delta"
                                        } else {
                                            "--"
                                        }
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(
                                                text = "[MÔ PHỎNG] ${sc.name}",
                                                style = MaterialTheme.typography.bodySmall,
                                                modifier = Modifier.weight(1f)
                                            )
                                            Text(
                                                text = "${scGpa ?: "--"} ($deltaText)",
                                                style = MaterialTheme.typography.bodySmall,
                                                fontWeight = FontWeight.SemiBold,
                                                color = if (scGpa != null && scGpa >= sim.currentGpa) {
                                                    MaterialTheme.colorScheme.primary
                                                } else {
                                                    MaterialTheme.colorScheme.error
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    items(data.scenarios, key = { it.id }) { sc ->
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)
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
                                        text = "MÔ PHỎNG · ${sc.name}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = "GPA dự kiến: ${sc.simulatedGpa ?: "--"} / 4.00",
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                }
                                TextButton(onClick = { viewModel.deleteScenario(sc.id) }) {
                                    Text("Xóa")
                                }
                            }
                        }
                    }

                    item {
                        Text(
                            text = "Biến thiên GPA qua các học kỳ",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    items(data.semesterHistory) { point ->
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(point.semester, style = MaterialTheme.typography.bodySmall)
                                Text(
                                    text = "${point.gpa}",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            LinearProgressIndicator(
                                progress = { (point.gpa / 4.0).toFloat().coerceIn(0f, 1f) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
