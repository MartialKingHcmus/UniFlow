package vn.hcmus.uniflow.feature.performance.ui.assessment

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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CourseResultsScreen(
    viewModel: AssessmentViewModel = remember { AssessmentViewModel(PerformanceContainer.currentRepository()) }
) {
    DisposableEffect(viewModel) {
        onDispose { viewModel.dispose() }
    }

    val state by viewModel.uiState.collectAsState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Điểm môn & Thành phần",
                        style = MaterialTheme.typography.titleLarge
                    )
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
                    Text(
                        text = currentState.message,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    currentState.validationError?.let { err ->
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = err,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                    if (currentState.canInitializeAttempts) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Button(onClick = { viewModel.initializeMissingAttempts() }) {
                            Text("Khởi tạo bảng điểm cho môn đã thêm")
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
                    Button(onClick = { viewModel.retry() }) {
                        Text("Thử lại")
                    }
                }
            }
            is AssessmentUiState.Success -> {
                val data = currentState.data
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
    isExpanded: Boolean,
    onToggleExpand: () -> Unit,
    onInputChanged: () -> Unit,
    onSave: (List<String>, List<String>, List<String>) -> Unit,
    onAddRetake: () -> Unit
) {
    val gradeColor = when (row.attempt.status) {
        CourseStatus.FAILED -> MaterialTheme.colorScheme.error
        CourseStatus.PASSED -> MaterialTheme.colorScheme.primary
        else -> MaterialTheme.colorScheme.tertiary
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        onClick = onToggleExpand,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${row.course.code} · ${row.course.name}",
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "Lần ${row.attempt.attemptNumber} · ${row.course.semester} · ${row.course.credits} TC · ${row.attempt.status.displayName}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = row.attempt.letterGrade ?: "--",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = gradeColor
                    )
                    Text(
                        text = row.attempt.score10?.let { "Hệ 10: $it | Hệ 4: ${row.attempt.score4}" }
                            ?: "Chưa đủ điểm",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (isExpanded) {
                Spacer(modifier = Modifier.height(10.dp))
                val items = row.attempt.assessments.ifEmpty {
                    listOf(
                        vn.hcmus.uniflow.feature.performance.domain.usecase.AssessmentScore("Quá trình", 30.0, null),
                        vn.hcmus.uniflow.feature.performance.domain.usecase.AssessmentScore("Giữa kỳ", 20.0, null),
                        vn.hcmus.uniflow.feature.performance.domain.usecase.AssessmentScore("Cuối kỳ", 50.0, null)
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
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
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
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { onSave(items.map { it.name }, draftWeights, draftScores) }
                    ) {
                        Text("Lưu & Quy đổi")
                    }
                    if (row.attempt.score10 != null) {
                        OutlinedButton(onClick = onAddRetake) {
                            Text(if (row.attempt.isPassed) "Học cải thiện" else "Học lại")
                        }
                    }
                }
            }
        }
    }
}
