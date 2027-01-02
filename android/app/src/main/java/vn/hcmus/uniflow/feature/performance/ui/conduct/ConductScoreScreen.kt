package vn.hcmus.uniflow.feature.performance.ui.conduct

import vn.hcmus.uniflow.core.designsystem.AppTopBar
import vn.hcmus.uniflow.core.designsystem.AppPageTitle
import vn.hcmus.uniflow.core.designsystem.pageContainerColor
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
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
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
                    Button(onClick = { viewModel.retry() }) { Text("Thử lại") }
                }
            }
            is ConductUiState.Success -> {
                val data = currentState.data
                val computation = data.computation
                val allCriteria = data.rubric.sections.flatMap { it.criteria }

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
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            data.availableTerms.forEach { term ->
                                FilterChip(
                                    selected = data.selectedTermId == term,
                                    onClick = { viewModel.selectTerm(term) },
                                    label = { Text(term) }
                                )
                            }
                        }
                    }

                    item {
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            data.availableRubrics.forEach { template ->
                                FilterChip(
                                    selected = data.rubric.id == template.id,
                                    onClick = { viewModel.selectRubric(template.id) },
                                    label = { Text(template.title) }
                                )
                            }
                        }
                    }

                    computation?.let { comp ->
                        item {
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
                            ) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(
                                        text = "Tự đánh giá (${comp.termId}): ${comp.selfAssessedScore}/100 · ${comp.classification.label}",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "Điểm chính thức: " + (comp.officialScore?.let { "$it/100" } ?: "Chưa có đối soát từ nhà trường"),
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Medium
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    data.rubric.sections.forEach { sec ->
                                        val score = comp.sectionScores[sec.id] ?: 0
                                        Text("${sec.title}: $score / ${sec.maxPoints}", style = MaterialTheme.typography.labelMedium)
                                        LinearProgressIndicator(
                                            progress = { (score.toFloat() / sec.maxPoints.coerceAtLeast(1)).coerceIn(0f, 1f) },
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                    }
                                }
                            }
                        }

                        if (comp.warnings.isNotEmpty()) {
                            item {
                                Card(
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer)
                                ) {
                                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Text("Cảnh báo chống trùng & chặn trần:", fontWeight = FontWeight.Bold)
                                        comp.warnings.forEach { w ->
                                            Text("• [${w.code.name}] ${w.message}", style = MaterialTheme.typography.bodySmall)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    item {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = "Thêm minh chứng & hoạt động rèn luyện",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text("Chọn tiêu chí Rubric:", style = MaterialTheme.typography.labelMedium)
                                Row(
                                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    allCriteria.forEach { crit ->
                                        FilterChip(
                                            selected = selectedCriterionId == crit.id,
                                            onClick = { selectedCriterionId = crit.id },
                                            label = { Text("${crit.title} (${crit.maxPoints}đ)") }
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
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedTextField(
                                        value = activityRefInput,
                                        onValueChange = { activityRefInput = it },
                                        label = { Text("Mã hoạt động liên kết (tùy chọn)") },
                                        singleLine = true,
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
                                        modifier = Modifier.weight(0.8f)
                                    )
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("Nguồn chính thức (tách biệt với tự đánh giá)", style = MaterialTheme.typography.bodySmall)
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
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(onClick = { imagePickerLauncher.launch(arrayOf("image/*")) }) {
                                        Text("Chọn ảnh (WebP)")
                                    }
                                    OutlinedButton(onClick = {
                                        runCatching { cameraPreviewLauncher.launch(null) }
                                    }) {
                                        Text("Chụp nhanh")
                                    }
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
                                Button(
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
                                ) {
                                    Text("Lưu mục điểm & minh chứng")
                                }
                            }
                        }
                    }

                    item {
                        Text(
                            text = "Danh sách minh chứng học kỳ ${data.selectedTermId} (${data.entries.size})",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    items(data.entries, key = { it.id }) { entry ->
                        val criterionLabel = allCriteria.firstOrNull { it.id == entry.criterionId }?.title
                            ?: entry.criterionId
                        Card(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(entry.title, fontWeight = FontWeight.SemiBold)
                                    Text(
                                        buildString {
                                            append("$criterionLabel · ${entry.points}đ · ")
                                            append(if (entry.isOfficial) "Chính thức" else "Tự đánh giá")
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
