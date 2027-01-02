package vn.hcmus.uniflow.feature.performance.ui.conduct

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import vn.hcmus.uniflow.core.designsystem.AppCard
import vn.hcmus.uniflow.core.designsystem.AppPageTitle
import vn.hcmus.uniflow.core.designsystem.AppTopBar
import vn.hcmus.uniflow.core.designsystem.frostedOutlinedFieldColors
import vn.hcmus.uniflow.core.designsystem.pageContainerColor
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
fun ConductScoreScreen(
    viewModel: ConductViewModel = remember { ConductViewModel() }
) {
    DisposableEffect(viewModel) {
        onDispose { viewModel.dispose() }
    }

    val state by viewModel.uiState.collectAsState()
    val context = LocalContext.current

    var selectedCriterionId by remember { mutableStateOf("c4_2") }
    var entryTitleInput by remember { mutableStateOf("") }
    var activityRefInput by remember { mutableStateOf("") }
    var pointsInput by remember { mutableStateOf("5") }
    var isOfficialInput by remember { mutableStateOf(false) }
    var stampTimestamp by remember { mutableStateOf(true) }

    val imagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.attachEvidenceFromUri(context, uri, stampTimestamp)
        }
    }

    val cameraPreviewLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicturePreview()
    ) { bitmap ->
        if (bitmap != null) {
            viewModel.attachEvidenceFromBitmap(context, bitmap, stampTimestamp)
        }
    }

    Scaffold(
        containerColor = pageContainerColor,
        topBar = {
            AppTopBar(
                title = {
                    AppPageTitle("Điểm rèn luyện (Rubric V2)")
                }
            )
        }
    ) { innerPadding ->
        when (val currentState = state) {
            is ConductUiState.Loading -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator()
                }
            }
            is ConductUiState.Empty -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(currentState.message)
                }
            }
            is ConductUiState.Error -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .padding(24.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(currentState.message, color = MaterialTheme.colorScheme.error)
                    Spacer(Modifier.height(12.dp))
                    PerformancePrimaryButton(text = "Thử lại", onClick = { viewModel.retry() })
                }
            }
            is ConductUiState.Success -> {
                val data = currentState.data
                val computation = data.computation
                val allCriteria = data.rubric.sections.flatMap { it.criteria }
                val fieldColors = frostedOutlinedFieldColors()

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
                    computation?.let { comp ->
                        item {
                            PerformanceKpiStrip(
                                items = listOf(
                                    KpiMetric(
                                        value = "${comp.selfAssessedScore}",
                                        label = "Tự đánh giá",
                                        accent = true
                                    ),
                                    KpiMetric(
                                        value = comp.classification.label,
                                        label = "Xếp loại"
                                    ),
                                    KpiMetric(
                                        value = comp.officialScore?.toString() ?: "--",
                                        label = "Chính thức"
                                    )
                                )
                            )
                        }
                    }

                    // Direction 3: Unified Term + Rubric + Sections Deck
                    item {
                        PerformanceControlDeck {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = "Học kỳ",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold
                                )
                                Row(
                                    modifier = Modifier
                                        .weight(1f)
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    data.availableTerms.forEach { term ->
                                        PerformanceOptionPill(
                                            label = term,
                                            selected = data.selectedTermId == term,
                                            onClick = { viewModel.selectTerm(term) }
                                        )
                                    }
                                }
                            }
                            PerformanceDeckDivider()
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = "Bộ quy chế Rubric",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold
                                )
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    data.availableRubrics.forEach { template ->
                                        PerformanceOptionPill(
                                            label = template.title,
                                            selected = data.rubric.id == template.id,
                                            onClick = { viewModel.selectRubric(template.id) },
                                            tonal = true
                                        )
                                    }
                                }
                            }

                            computation?.let { comp ->
                                PerformanceDeckDivider()
                                Text(
                                    text = "Điểm chính thức: " + (comp.officialScore?.let { "$it/100" } ?: "Chưa có đối soát từ nhà trường"),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                data.rubric.sections.forEach { sec ->
                                    val score = comp.sectionScores[sec.id] ?: 0
                                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(
                                                text = sec.title,
                                                style = MaterialTheme.typography.labelMedium,
                                                modifier = Modifier.weight(1f)
                                            )
                                            Text(
                                                text = "$score/${sec.maxPoints}",
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                        PerformanceProgressBar(
                                            progress = (score.toFloat() / sec.maxPoints.coerceAtLeast(1)).coerceIn(0f, 1f),
                                            heightDp = 7,
                                            useSecondaryAccent = false
                                        )
                                    }
                                }
                            }
                        }
                    }

                    computation?.let { comp ->
                        if (comp.warnings.isNotEmpty()) {
                            item {
                                AppCard(
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = CardDefaults.outlinedCardColors(
                                        containerColor = MaterialTheme.colorScheme.tertiaryContainer
                                    )
                                ) {
                                    Column(
                                        modifier = Modifier.padding(14.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Text(
                                            text = "Cảnh báo chống trùng & chặn trần:",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onTertiaryContainer
                                        )
                                        comp.warnings.forEach { w ->
                                            Text(
                                                text = "• [${w.code.name}] ${w.message}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onTertiaryContainer
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    item {
                        PerformanceControlDeck {
                            Text(
                                text = "Thêm minh chứng & hoạt động rèn luyện",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Chọn tiêu chí Rubric:",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                allCriteria.forEach { crit ->
                                    PerformanceOptionPill(
                                        label = "${crit.title} (${crit.maxPoints}đ)",
                                        selected = selectedCriterionId == crit.id,
                                        onClick = { selectedCriterionId = crit.id },
                                        tonal = true
                                    )
                                }
                            }
                            OutlinedTextField(
                                value = entryTitleInput,
                                onValueChange = {
                                    entryTitleInput = it
                                    viewModel.clearValidationError()
                                },
                                label = { Text("Tên hoạt động / minh chứng") },
                                singleLine = true,
                                colors = fieldColors,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = activityRefInput,
                                    onValueChange = { activityRefInput = it },
                                    label = { Text("Mã hoạt động liên kết (tùy chọn)") },
                                    singleLine = true,
                                    colors = fieldColors,
                                    modifier = Modifier.weight(1.4f)
                                )
                                OutlinedTextField(
                                    value = pointsInput,
                                    onValueChange = {
                                        pointsInput = it
                                        viewModel.clearValidationError()
                                    },
                                    label = { Text("Điểm") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    singleLine = true,
                                    colors = fieldColors,
                                    modifier = Modifier.weight(0.8f)
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Nguồn chính thức (tách biệt với tự đánh giá)",
                                    style = MaterialTheme.typography.bodySmall,
                                    modifier = Modifier.weight(1f)
                                )
                                Switch(checked = isOfficialInput, onCheckedChange = { isOfficialInput = it })
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Đóng dấu ngày ghi nhớ trên ảnh", style = MaterialTheme.typography.bodySmall)
                                    Text(
                                        "Timestamp chỉ phục vụ ghi nhớ, không thay thế xác thực chính thức.",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Switch(checked = stampTimestamp, onCheckedChange = { stampTimestamp = it })
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                PerformanceSecondaryButton(
                                    text = "Chọn ảnh (WebP)",
                                    onClick = { imagePickerLauncher.launch(arrayOf("image/*")) },
                                    modifier = Modifier.weight(1f)
                                )
                                PerformanceSecondaryButton(
                                    text = "Chụp nhanh",
                                    onClick = { runCatching { cameraPreviewLauncher.launch(null) } },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            data.pendingEvidence?.let { ev ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        "Đã đính kèm: ${ev.fileName} (${(ev.compressedBytes / 1024).coerceAtLeast(1)} KB)",
                                        style = MaterialTheme.typography.bodySmall,
                                        modifier = Modifier.weight(1f)
                                    )
                                    TextButton(onClick = viewModel::clearPendingEvidence) { Text("Bỏ ảnh") }
                                }
                            }
                            data.validationError?.let { err ->
                                Text(err, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                            }
                            PerformancePrimaryButton(
                                text = "Lưu mục điểm & minh chứng",
                                onClick = {
                                    viewModel.addRubricEntry(
                                        criterionId = selectedCriterionId,
                                        title = entryTitleInput,
                                        activityRefId = activityRefInput,
                                        pointsText = pointsInput,
                                        isOfficial = isOfficialInput
                                    )
                                    if (entryTitleInput.isNotBlank()) entryTitleInput = ""
                                },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }

                    item {
                        PerformanceSectionHeader(
                            title = "Danh sách minh chứng học kỳ ${data.selectedTermId}",
                            trailing = "${data.entries.size} mục"
                        )
                    }

                    items(data.entries, key = { it.id }) { entry ->
                        val criterionLabel = allCriteria.firstOrNull { it.id == entry.criterionId }?.title
                            ?: entry.criterionId
                        AppCard(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(end = 8.dp),
                                    verticalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        PerformanceBadge(
                                            text = if (entry.isOfficial) "Chính thức" else "Tự đánh giá",
                                            tone = if (entry.isOfficial) BadgeTone.PRIMARY else BadgeTone.MUTED
                                        )
                                        PerformanceBadge(text = "+${entry.points}đ", tone = BadgeTone.SECONDARY)
                                    }
                                    Text(
                                        text = entry.title,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        buildString {
                                            append(criterionLabel)
                                            entry.activityRefId?.let { append(" · Liên kết: $it") }
                                            entry.evidence?.let { append(" · WebP ${(it.compressedBytes / 1024).coerceAtLeast(1)}KB") }
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                TextButton(onClick = { viewModel.deleteEntry(entry.id) }) {
                                    Text("Xóa")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
