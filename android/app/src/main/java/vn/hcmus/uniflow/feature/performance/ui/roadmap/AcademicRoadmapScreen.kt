package vn.hcmus.uniflow.feature.performance.ui.roadmap

import vn.hcmus.uniflow.core.designsystem.AppTopBar
import vn.hcmus.uniflow.core.designsystem.AppPageTitle
import vn.hcmus.uniflow.core.designsystem.pageContainerColor
import android.net.Uri
import android.provider.OpenableColumns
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
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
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
import vn.hcmus.uniflow.feature.performance.domain.model.CourseStatus
import vn.hcmus.uniflow.feature.performance.domain.model.KnowledgeBlock

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AcademicRoadmapScreen(
    viewModel: RoadmapViewModel = remember { RoadmapViewModel() }
) {
    DisposableEffect(viewModel) {
        onDispose { viewModel.dispose() }
    }

    val context = LocalContext.current
    val state by viewModel.uiState.collectAsState()
    var showAddForm by remember { mutableStateOf(false) }
    var showImportPanel by remember { mutableStateOf(false) }
    var codeInput by remember { mutableStateOf("") }
    var nameInput by remember { mutableStateOf("") }
    var creditsInput by remember { mutableStateOf("4") }
    var semesterInput by remember { mutableStateOf("6") }
    var isRequiredInput by remember { mutableStateOf(true) }
    var blockInput by remember { mutableStateOf(KnowledgeBlock.SPECIALIZED) }
    var majorInput by remember { mutableStateOf("Công nghệ thông tin") }
    var cohortInput by remember { mutableStateOf("K24") }

    val safLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        val resolver = context.contentResolver
        val mime = resolver.getType(uri).orEmpty()
        val displayName = resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
            ?.use { cursor ->
                if (cursor.moveToFirst()) cursor.getString(0) else null
            } ?: "curriculum_file"
        val bytes = resolver.openInputStream(uri)?.use { it.readBytes() } ?: return@rememberLauncherForActivityResult
        if (displayName.endsWith(".csv", ignoreCase = true) || mime.contains("csv") || mime.contains("text")) {
            viewModel.importCsvContent(bytes.toString(Charsets.UTF_8), displayName)
        } else {
            viewModel.importBinaryDocumentViaAi(displayName, mime.ifEmpty { "application/pdf" }, bytes)
        }
    }

    Scaffold(
        containerColor = pageContainerColor,
        topBar = {
            AppTopBar(
                title = {
                    AppPageTitle("Khung CTĐT & Lộ trình 8 kỳ")
                }
            )
        }
    ) { innerPadding ->
        when (val currentState = state) {
            is RoadmapUiState.Loading -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator()
                }
            }
            is RoadmapUiState.Empty -> {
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
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Button(onClick = { viewModel.loadSampleCsvDraft() }) {
                        Text("Nạp từ CSV mẫu HCMUS")
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedButton(onClick = { safLauncher.launch(arrayOf("text/csv", "text/comma-separated-values", "application/pdf", "image/*")) }) {
                        Text("Chọn tệp CSV / PDF từ máy")
                    }
                }
            }
            is RoadmapUiState.Error -> {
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
            is RoadmapUiState.Success -> {
                val data = currentState.data
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Đã qua ${data.passedCredits}/${data.totalCredits} TC trong khung",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.weight(1f)
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    OutlinedButton(onClick = { showImportPanel = !showImportPanel }) {
                                        Text(if (showImportPanel) "Đóng nhập" else "Nhập CTĐT")
                                    }
                                    OutlinedButton(onClick = { showAddForm = !showAddForm }) {
                                        Text(if (showAddForm) "Đóng" else "+ Môn")
                                    }
                                }
                            }
                            if (data.curriculumVersions.isNotEmpty()) {
                                val latest = data.curriculumVersions.first()
                                Text(
                                    text = "Phiên bản hiện hành: ${latest.major} ${latest.cohort} · v${latest.versionNumber} (${latest.sourceType.name})",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }

                    data.feedbackMessage?.let { msg ->
                        item {
                            AssistChip(
                                onClick = { viewModel.clearFeedback() },
                                label = { Text("$msg (Chạm để ẩn)") }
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

                    if (showImportPanel || data.importDraft != null) {
                        item {
                            CurriculumImportCard(
                                draft = data.importDraft,
                                majorInput = majorInput,
                                onMajorChange = { majorInput = it },
                                cohortInput = cohortInput,
                                onCohortChange = { cohortInput = it },
                                onPickFile = {
                                    safLauncher.launch(arrayOf("text/csv", "text/comma-separated-values", "text/plain", "application/pdf", "image/*"))
                                },
                                onLoadSampleCsv = { viewModel.loadSampleCsvDraft() },
                                onUpdateRow = { idx, item -> viewModel.updateDraftRow(idx, item) },
                                onRemoveRow = { idx -> viewModel.removeDraftRow(idx) },
                                onCommit = {
                                    viewModel.commitImportDraft(majorInput, cohortInput)
                                    showImportPanel = false
                                },
                                onDismiss = {
                                    viewModel.dismissImportDraft()
                                    showImportPanel = false
                                }
                            )
                        }
                    }

                    if (showAddForm) {
                        item {
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
                            ) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Text(
                                        text = "Thêm môn học vào CTĐT",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Spacer(modifier = Modifier.height(8.dp))
                                    OutlinedTextField(
                                        value = codeInput,
                                        onValueChange = {
                                            codeInput = it
                                            viewModel.clearValidationError()
                                        },
                                        label = { Text("Mã môn (VD: CSC14005)") },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    OutlinedTextField(
                                        value = nameInput,
                                        onValueChange = {
                                            nameInput = it
                                            viewModel.clearValidationError()
                                        },
                                        label = { Text("Tên môn học") },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        OutlinedTextField(
                                            value = creditsInput,
                                            onValueChange = {
                                                creditsInput = it
                                                viewModel.clearValidationError()
                                            },
                                            label = { Text("Tín chỉ") },
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                            singleLine = true,
                                            modifier = Modifier.weight(1f)
                                        )
                                        OutlinedTextField(
                                            value = semesterInput,
                                            onValueChange = {
                                                semesterInput = it
                                                viewModel.clearValidationError()
                                            },
                                            label = { Text("Kỳ (1-12)") },
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                            singleLine = true,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Checkbox(
                                            checked = isRequiredInput,
                                            onCheckedChange = { isRequiredInput = it }
                                        )
                                        Text("Môn bắt buộc", style = MaterialTheme.typography.bodySmall)
                                    }
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        KnowledgeBlock.entries.forEach { block ->
                                            FilterChip(
                                                selected = blockInput == block,
                                                onClick = { blockInput = block },
                                                label = { Text(block.displayName) }
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Button(
                                        onClick = {
                                            viewModel.addCourse(
                                                codeText = codeInput,
                                                nameText = nameInput,
                                                creditsText = creditsInput,
                                                semesterNumberText = semesterInput,
                                                isRequired = isRequiredInput,
                                                knowledgeBlock = blockInput
                                            )
                                        }
                                    ) {
                                        Text("Lưu môn học")
                                    }
                                }
                            }
                        }
                    }

                    item {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            RequiredFilter.entries.forEach { filter ->
                                FilterChip(
                                    selected = data.requiredFilter == filter,
                                    onClick = { viewModel.selectRequiredFilter(filter) },
                                    label = { Text(filter.label) }
                                )
                            }
                        }
                    }

                    item {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FilterChip(
                                selected = data.selectedBlock == null,
                                onClick = { viewModel.selectBlock(null) },
                                label = { Text("Mọi khối") }
                            )
                            KnowledgeBlock.entries.forEach { block ->
                                FilterChip(
                                    selected = data.selectedBlock == block,
                                    onClick = { viewModel.selectBlock(block) },
                                    label = { Text(block.displayName) }
                                )
                            }
                        }
                    }

                    if (data.groupedBySemester.isEmpty()) {
                        item {
                            Text(
                                text = "Không có môn học khớp bộ lọc hiện tại.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    } else {
                        data.groupedBySemester.forEach { (semester, courses) ->
                            item(key = "header_$semester") {
                                Text(
                                    text = "Học kỳ $semester",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            items(courses, key = { it.course.id }) { item ->
                                RoadmapCourseCard(item = item)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CurriculumImportCard(
    draft: CurriculumImportDraftState?,
    majorInput: String,
    onMajorChange: (String) -> Unit,
    cohortInput: String,
    onCohortChange: (String) -> Unit,
    onPickFile: () -> Unit,
    onLoadSampleCsv: () -> Unit,
    onUpdateRow: (Int, vn.hcmus.uniflow.feature.performance.domain.model.CurriculumDraftItem) -> Unit,
    onRemoveRow: (Int) -> Unit,
    onCommit: () -> Unit,
    onDismiss: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = "Nhập & chuẩn hóa CTĐT từ tài liệu",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Hỗ trợ chọn file CSV offline theo schema chuẩn hoặc PDF/Ảnh qua Edge AI.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = onPickFile) {
                    Text("Chọn tệp SAF")
                }
                OutlinedButton(onClick = onLoadSampleCsv) {
                    Text("CSV mẫu")
                }
            }

            if (draft != null) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = majorInput,
                        onValueChange = onMajorChange,
                        label = { Text("Ngành học") },
                        singleLine = true,
                        modifier = Modifier.weight(1.4f)
                    )
                    OutlinedTextField(
                        value = cohortInput,
                        onValueChange = onCohortChange,
                        label = { Text("Khóa") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                Text(
                    text = "Bản nháp từ ${draft.sourceLabel} (${draft.items.size} dòng)",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold
                )

                draft.validation.errors.forEach { err ->
                    Text(
                        text = "Lỗi: ${err.message}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
                draft.validation.warnings.forEach { warn ->
                    Text(
                        text = "Cảnh báo: ${warn.message}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.tertiary
                    )
                }

                draft.items.take(8).forEachIndexed { idx, row ->
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${row.courseCode} · ${row.courseName}",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.weight(1f)
                                )
                                TextButton(onClick = { onRemoveRow(idx) }) {
                                    Text("Xóa")
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = "${row.credits} TC · Kỳ ${row.recommendedTerm}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (row.credits !in 1..20) {
                                    TextButton(onClick = { onUpdateRow(idx, row.copy(credits = 4)) }) {
                                        Text("Sửa thành 4 TC")
                                    }
                                }
                            }
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        enabled = draft.validation.canCommit,
                        onClick = onCommit
                    ) {
                        Text("Xác nhận lưu CTĐT")
                    }
                    TextButton(onClick = onDismiss) {
                        Text("Hủy")
                    }
                }
            }
        }
    }
}

@Composable
private fun RoadmapCourseCard(item: RoadmapCourseItem) {
    val statusColor = when (item.status) {
        CourseStatus.PASSED -> MaterialTheme.colorScheme.primary
        CourseStatus.STUDYING -> MaterialTheme.colorScheme.tertiary
        CourseStatus.FAILED -> MaterialTheme.colorScheme.error
        CourseStatus.PLANNED -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${item.course.code} · ${item.course.name}",
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = item.status.displayName,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = statusColor
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "${item.course.credits} TC · ${if (item.course.isRequired) "Bắt buộc" else "Tự chọn"} · ${item.course.knowledgeBlock.displayName}" +
                    if (item.course.prereqCodes.isNotEmpty()) " · Tiên quyết: ${item.course.prereqCodes.joinToString(", ")}" else "",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
