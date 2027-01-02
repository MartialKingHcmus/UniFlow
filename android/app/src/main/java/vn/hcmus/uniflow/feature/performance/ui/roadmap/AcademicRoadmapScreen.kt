package vn.hcmus.uniflow.feature.performance.ui.roadmap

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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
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
import vn.hcmus.uniflow.feature.performance.domain.model.CourseStatus
import vn.hcmus.uniflow.feature.performance.domain.model.CurriculumDraftItem
import vn.hcmus.uniflow.feature.performance.domain.model.KnowledgeBlock
import vn.hcmus.uniflow.feature.performance.ui.components.BadgeTone
import vn.hcmus.uniflow.feature.performance.ui.components.KpiMetric
import vn.hcmus.uniflow.feature.performance.ui.components.PerformanceBadge
import vn.hcmus.uniflow.feature.performance.ui.components.PerformanceControlDeck
import vn.hcmus.uniflow.feature.performance.ui.components.PerformanceDeckDivider
import vn.hcmus.uniflow.feature.performance.ui.components.PerformanceFeedbackBanner
import vn.hcmus.uniflow.feature.performance.ui.components.PerformanceKpiStrip
import vn.hcmus.uniflow.feature.performance.ui.components.PerformanceOptionPill
import vn.hcmus.uniflow.feature.performance.ui.components.PerformancePrimaryButton
import vn.hcmus.uniflow.feature.performance.ui.components.PerformanceSecondaryButton
import vn.hcmus.uniflow.feature.performance.ui.components.PerformanceSectionHeader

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
                            PerformancePrimaryButton(
                                text = "Nạp từ CSV mẫu HCMUS",
                                onClick = { viewModel.loadSampleCsvDraft() },
                                modifier = Modifier.fillMaxWidth()
                            )
                            PerformanceSecondaryButton(
                                text = "Chọn tệp CSV / PDF từ máy",
                                onClick = {
                                    safLauncher.launch(
                                        arrayOf(
                                            "text/csv",
                                            "text/comma-separated-values",
                                            "application/pdf",
                                            "image/*"
                                        )
                                    )
                                },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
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
                    PerformancePrimaryButton(text = "Thử lại", onClick = { viewModel.retry() })
                }
            }
            is RoadmapUiState.Success -> {
                val data = currentState.data
                val totalCourses = data.groupedBySemester.values.sumOf { it.size }
                val fieldColors = frostedOutlinedFieldColors()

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
                                KpiMetric(value = "$totalCourses", label = "Học phần"),
                                KpiMetric(
                                    value = "${data.passedCredits}/${data.totalCredits}",
                                    label = "TC đạt",
                                    accent = true
                                ),
                                KpiMetric(
                                    value = "${data.groupedBySemester.size}",
                                    label = "Học kỳ"
                                )
                            )
                        )
                    }

                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                PerformanceSecondaryButton(
                                    text = if (showImportPanel) "Đóng nhập" else "Nhập CTĐT",
                                    onClick = { showImportPanel = !showImportPanel },
                                    modifier = Modifier.weight(1f)
                                )
                                PerformancePrimaryButton(
                                    text = if (showAddForm) "Đóng" else "+ Môn",
                                    onClick = { showAddForm = !showAddForm },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            if (data.curriculumVersions.isNotEmpty()) {
                                val latest = data.curriculumVersions.first()
                                Text(
                                    text = "Phiên bản hiện hành: ${latest.major} ${latest.cohort} · v${latest.versionNumber} (${latest.sourceType.name})",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                            }
                        }
                    }

                    data.feedbackMessage?.let { msg ->
                        item {
                            PerformanceFeedbackBanner(
                                message = msg,
                                onDismiss = { viewModel.clearFeedback() }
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
                                    safLauncher.launch(
                                        arrayOf(
                                            "text/csv",
                                            "text/comma-separated-values",
                                            "text/plain",
                                            "application/pdf",
                                            "image/*"
                                        )
                                    )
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
                            PerformanceControlDeck {
                                Text(
                                    text = "Thêm môn học vào CTĐT",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                OutlinedTextField(
                                    value = codeInput,
                                    onValueChange = {
                                        codeInput = it
                                        viewModel.clearValidationError()
                                    },
                                    label = { Text("Mã môn (VD: CSC14005)") },
                                    singleLine = true,
                                    colors = fieldColors,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                OutlinedTextField(
                                    value = nameInput,
                                    onValueChange = {
                                        nameInput = it
                                        viewModel.clearValidationError()
                                    },
                                    label = { Text("Tên môn học") },
                                    singleLine = true,
                                    colors = fieldColors,
                                    modifier = Modifier.fillMaxWidth()
                                )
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
                                        colors = fieldColors,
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
                                        colors = fieldColors,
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
                                        PerformanceOptionPill(
                                            label = block.displayName,
                                            selected = blockInput == block,
                                            onClick = { blockInput = block },
                                            tonal = true
                                        )
                                    }
                                }
                                PerformancePrimaryButton(
                                    text = "Lưu môn học",
                                    onClick = {
                                        viewModel.addCourse(
                                            codeText = codeInput,
                                            nameText = nameInput,
                                            creditsText = creditsInput,
                                            semesterNumberText = semesterInput,
                                            isRequired = isRequiredInput,
                                            knowledgeBlock = blockInput
                                        )
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }

                    // Unified compact filter deck (replaces two floating rows of faded FilterChips)
                    item {
                        PerformanceControlDeck(contentPadding = PaddingValues(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Loại",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold
                                )
                                Row(
                                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    RequiredFilter.entries.forEach { filter ->
                                        PerformanceOptionPill(
                                            label = filter.label,
                                            selected = data.requiredFilter == filter,
                                            onClick = { viewModel.selectRequiredFilter(filter) }
                                        )
                                    }
                                }
                            }
                            PerformanceDeckDivider()
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = "Khối",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold
                                )
                                Row(
                                    modifier = Modifier
                                        .weight(1f)
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    PerformanceOptionPill(
                                        label = "Mọi khối",
                                        selected = data.selectedBlock == null,
                                        onClick = { viewModel.selectBlock(null) },
                                        tonal = true
                                    )
                                    KnowledgeBlock.entries.forEach { block ->
                                        PerformanceOptionPill(
                                            label = block.displayName,
                                            selected = data.selectedBlock == block,
                                            onClick = { viewModel.selectBlock(block) },
                                            tonal = true
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (data.groupedBySemester.isEmpty()) {
                        item {
                            AppCard(modifier = Modifier.fillMaxWidth()) {
                                Text(
                                    text = "Không có môn học khớp bộ lọc hiện tại.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(16.dp)
                                )
                            }
                        }
                    } else {
                        data.groupedBySemester.forEach { (semester, courses) ->
                            val semCredits = courses.sumOf { it.course.credits }
                            item(key = "sem_group_$semester") {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    PerformanceSectionHeader(
                                        title = "Học kỳ $semester",
                                        trailing = "$semCredits TC"
                                    )
                                    PerformanceControlDeck(contentPadding = PaddingValues(14.dp)) {
                                        courses.forEachIndexed { idx, item ->
                                            if (idx > 0) PerformanceDeckDivider()
                                            RoadmapCourseRow(item = item)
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

@Composable
private fun CurriculumImportCard(
    draft: CurriculumImportDraftState?,
    majorInput: String,
    onMajorChange: (String) -> Unit,
    cohortInput: String,
    onCohortChange: (String) -> Unit,
    onPickFile: () -> Unit,
    onLoadSampleCsv: () -> Unit,
    onUpdateRow: (Int, CurriculumDraftItem) -> Unit,
    onRemoveRow: (Int) -> Unit,
    onCommit: () -> Unit,
    onDismiss: () -> Unit
) {
    val fieldColors = frostedOutlinedFieldColors()
    PerformanceControlDeck {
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
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            PerformancePrimaryButton(
                text = "Chọn tệp SAF",
                onClick = onPickFile,
                modifier = Modifier.weight(1f)
            )
            PerformanceSecondaryButton(
                text = "CSV mẫu",
                onClick = onLoadSampleCsv,
                modifier = Modifier.weight(1f)
            )
        }

        if (draft != null) {
            PerformanceDeckDivider()
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = majorInput,
                    onValueChange = onMajorChange,
                    label = { Text("Ngành học") },
                    singleLine = true,
                    colors = fieldColors,
                    modifier = Modifier.weight(1.4f)
                )
                OutlinedTextField(
                    value = cohortInput,
                    onValueChange = onCohortChange,
                    label = { Text("Khóa") },
                    singleLine = true,
                    colors = fieldColors,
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
                if (idx > 0) PerformanceDeckDivider()
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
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
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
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

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                PerformanceSecondaryButton(
                    text = "Hủy",
                    onClick = onDismiss,
                    modifier = Modifier.weight(0.7f)
                )
                PerformancePrimaryButton(
                    text = "Xác nhận lưu CTĐT",
                    enabled = draft.validation.canCommit,
                    onClick = onCommit,
                    modifier = Modifier.weight(1.3f)
                )
            }
        }
    }
}

@Composable
private fun RoadmapCourseRow(item: RoadmapCourseItem) {
    val badgeTone = when (item.status) {
        CourseStatus.PASSED -> BadgeTone.PRIMARY
        CourseStatus.STUDYING -> BadgeTone.TERTIARY
        CourseStatus.FAILED -> BadgeTone.ERROR
        CourseStatus.PLANNED -> BadgeTone.MUTED
    }
    val isExempt = !item.course.countsInGpa && !item.course.countsTowardEarnedCredits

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
                    text = item.course.code,
                    tone = if (isExempt) BadgeTone.MUTED else BadgeTone.PRIMARY
                )
                if (isExempt) {
                    PerformanceBadge(text = "Miễn GPA", tone = BadgeTone.MUTED)
                }
            }
            Text(
                text = item.course.name,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "${item.course.credits} TC · ${if (item.course.isRequired) "Bắt buộc" else "Tự chọn"} · ${item.course.knowledgeBlock.displayName}" +
                    if (item.course.prereqCodes.isNotEmpty()) " · Tiên quyết: ${item.course.prereqCodes.joinToString(", ")}" else "",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        PerformanceBadge(
            text = item.status.displayName,
            tone = badgeTone
        )
    }
}
