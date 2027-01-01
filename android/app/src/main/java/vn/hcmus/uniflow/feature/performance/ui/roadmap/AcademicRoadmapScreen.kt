package vn.hcmus.uniflow.feature.performance.ui.roadmap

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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import vn.hcmus.uniflow.feature.performance.di.PerformanceContainer
import vn.hcmus.uniflow.feature.performance.domain.model.CourseStatus
import vn.hcmus.uniflow.feature.performance.domain.model.KnowledgeBlock

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AcademicRoadmapScreen(
    viewModel: RoadmapViewModel = remember { RoadmapViewModel(PerformanceContainer.currentRepository()) }
) {
    DisposableEffect(viewModel) {
        onDispose { viewModel.dispose() }
    }

    val state by viewModel.uiState.collectAsState()
    var showAddForm by remember { mutableStateOf(false) }
    var codeInput by remember { mutableStateOf("") }
    var nameInput by remember { mutableStateOf("") }
    var creditsInput by remember { mutableStateOf("4") }
    var semesterInput by remember { mutableStateOf("6") }
    var isRequiredInput by remember { mutableStateOf(true) }
    var blockInput by remember { mutableStateOf(KnowledgeBlock.SPECIALIZED) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Khung CTĐT & Lộ trình 8 kỳ",
                        style = MaterialTheme.typography.titleLarge
                    )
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
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        Text(
                            text = currentState.message,
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    item {
                        OutlinedButton(onClick = { showAddForm = !showAddForm }) {
                            Text(if (showAddForm) "Đóng" else "+ Thêm môn")
                        }
                    }
                    currentState.feedbackMessage?.let { msg ->
                        item {
                            AssistChip(
                                onClick = { viewModel.clearFeedback() },
                                label = { Text("$msg (Chạm để ẩn)") }
                            )
                        }
                    }
                    if (!showAddForm && currentState.validationError != null) {
                        item {
                            Text(
                                text = currentState.validationError,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                    if (showAddForm) {
                        item {
                            AddCourseFormCard(
                                codeInput = codeInput,
                                onCodeChange = {
                                    codeInput = it
                                    viewModel.clearValidationError()
                                },
                                nameInput = nameInput,
                                onNameChange = {
                                    nameInput = it
                                    viewModel.clearValidationError()
                                },
                                creditsInput = creditsInput,
                                onCreditsChange = {
                                    creditsInput = it
                                    viewModel.clearValidationError()
                                },
                                semesterInput = semesterInput,
                                onSemesterChange = {
                                    semesterInput = it
                                    viewModel.clearValidationError()
                                },
                                isRequiredInput = isRequiredInput,
                                onRequiredChange = { isRequiredInput = it },
                                blockInput = blockInput,
                                onBlockChange = { blockInput = it },
                                validationError = currentState.validationError,
                                onSubmit = {
                                    viewModel.addCourse(
                                        codeText = codeInput,
                                        nameText = nameInput,
                                        creditsText = creditsInput,
                                        semesterNumberText = semesterInput,
                                        isRequired = isRequiredInput,
                                        knowledgeBlock = blockInput
                                    )
                                }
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
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Đã qua ${data.passedCredits}/${data.totalCredits} TC trong khung",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            OutlinedButton(onClick = { showAddForm = !showAddForm }) {
                                Text(if (showAddForm) "Đóng" else "+ Thêm môn")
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

                    if (showAddForm) {
                        item {
                            AddCourseFormCard(
                                codeInput = codeInput,
                                onCodeChange = {
                                    codeInput = it
                                    viewModel.clearValidationError()
                                },
                                nameInput = nameInput,
                                onNameChange = {
                                    nameInput = it
                                    viewModel.clearValidationError()
                                },
                                creditsInput = creditsInput,
                                onCreditsChange = {
                                    creditsInput = it
                                    viewModel.clearValidationError()
                                },
                                semesterInput = semesterInput,
                                onSemesterChange = {
                                    semesterInput = it
                                    viewModel.clearValidationError()
                                },
                                isRequiredInput = isRequiredInput,
                                onRequiredChange = { isRequiredInput = it },
                                blockInput = blockInput,
                                onBlockChange = { blockInput = it },
                                validationError = data.validationError,
                                onSubmit = {
                                    viewModel.addCourse(
                                        codeText = codeInput,
                                        nameText = nameInput,
                                        creditsText = creditsInput,
                                        semesterNumberText = semesterInput,
                                        isRequired = isRequiredInput,
                                        knowledgeBlock = blockInput
                                    )
                                }
                            )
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
private fun AddCourseFormCard(
    codeInput: String,
    onCodeChange: (String) -> Unit,
    nameInput: String,
    onNameChange: (String) -> Unit,
    creditsInput: String,
    onCreditsChange: (String) -> Unit,
    semesterInput: String,
    onSemesterChange: (String) -> Unit,
    isRequiredInput: Boolean,
    onRequiredChange: (Boolean) -> Unit,
    blockInput: KnowledgeBlock,
    onBlockChange: (KnowledgeBlock) -> Unit,
    validationError: String?,
    onSubmit: () -> Unit
) {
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
                onValueChange = onCodeChange,
                label = { Text("Mã môn (VD: CSC14005)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(6.dp))
            OutlinedTextField(
                value = nameInput,
                onValueChange = onNameChange,
                label = { Text("Tên môn học") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = creditsInput,
                    onValueChange = onCreditsChange,
                    label = { Text("Tín chỉ") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = semesterInput,
                    onValueChange = onSemesterChange,
                    label = { Text("Kỳ (1-8)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(
                    checked = isRequiredInput,
                    onCheckedChange = onRequiredChange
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
                        onClick = { onBlockChange(block) },
                        label = { Text(block.displayName) }
                    )
                }
            }
            validationError?.let { err ->
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = err,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Button(onClick = onSubmit) {
                Text("Lưu môn học")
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
                text = "${item.course.credits} TC · ${if (item.course.isRequired) "Bắt buộc" else "Tự chọn"} · ${item.course.knowledgeBlock.displayName}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
