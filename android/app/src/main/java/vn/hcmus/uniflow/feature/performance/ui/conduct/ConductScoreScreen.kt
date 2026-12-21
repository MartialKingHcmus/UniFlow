package vn.hcmus.uniflow.feature.performance.ui.conduct

import vn.hcmus.uniflow.core.designsystem.AppRefresh
import vn.hcmus.uniflow.core.designsystem.AppTopBar
import vn.hcmus.uniflow.core.designsystem.AppPageTitle
import vn.hcmus.uniflow.core.designsystem.pageContainerColor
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ConductScoreScreen(
    viewModel: ConductViewModel = remember { ConductViewModel() }
) {
    DisposableEffect(viewModel) {
        onDispose { viewModel.dispose() }
    }

    val state by viewModel.uiState.collectAsState()
    var semesterInput by remember { mutableStateOf("HK1_2027_2028") }
    var studyInput by remember { mutableStateOf("30") }
    var communityInput by remember { mutableStateOf("26") }
    var movementInput by remember { mutableStateOf("28") }

    Scaffold(
        containerColor = pageContainerColor,
        topBar = {
            AppTopBar(
                title = {
                    AppPageTitle("Điểm rèn luyện")
                }
            )
        }
    ) { innerPadding ->
        AppRefresh(state is ConductUiState.Loading, viewModel::retry, Modifier.padding(innerPadding)) {
            when (val currentState = state) {
                is ConductUiState.Loading -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            ,
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator()
                    }
                }
                is ConductUiState.Empty -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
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
                        Button(
                            onClick = {
                                viewModel.saveSelfAssessment("HK1_2027_2028", "30", "26", "28")
                            }
                        ) {
                            Text("Tạo phiếu rèn luyện mẫu")
                        }
                    }
                }
                is ConductUiState.Error -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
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
                is ConductUiState.Success -> {
                    val data = currentState.data
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            ,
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
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
                            ) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Text(
                                        text = "Tự đánh giá điểm rèn luyện",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Spacer(modifier = Modifier.height(8.dp))
                                    OutlinedTextField(
                                        value = semesterInput,
                                        onValueChange = {
                                            semesterInput = it
                                            viewModel.clearValidationError()
                                        },
                                        label = { Text("Học kỳ (VD: HK1_2027_2028)") },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        OutlinedTextField(
                                            value = studyInput,
                                            onValueChange = {
                                                studyInput = it
                                                viewModel.clearValidationError()
                                            },
                                            label = { Text("Học tập (0-35)") },
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                            singleLine = true,
                                            modifier = Modifier.weight(1f)
                                        )
                                        OutlinedTextField(
                                            value = communityInput,
                                            onValueChange = {
                                                communityInput = it
                                                viewModel.clearValidationError()
                                            },
                                            label = { Text("Cộng đồng (0-30)") },
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                            singleLine = true,
                                            modifier = Modifier.weight(1f)
                                        )
                                        OutlinedTextField(
                                            value = movementInput,
                                            onValueChange = {
                                                movementInput = it
                                                viewModel.clearValidationError()
                                            },
                                            label = { Text("Phong trào (0-35)") },
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                            singleLine = true,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                    data.validationError?.let { err ->
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Text(
                                            text = err,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.error
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(10.dp))
                                    Button(
                                        onClick = {
                                            viewModel.saveSelfAssessment(
                                                semesterCode = semesterInput,
                                                studyText = studyInput,
                                                communityText = communityInput,
                                                movementText = movementInput
                                            )
                                        }
                                    ) {
                                        Text("Lưu điểm rèn luyện")
                                    }
                                }
                            }
                        }

                        items(data.records, key = { it.id }) { record ->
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
                                            text = record.semesterCode,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = "${record.totalScore}/100 · ${record.classification.label}",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = MaterialTheme.colorScheme.primary,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = "Học tập: ${record.studyScore} · Cộng đồng: ${record.communityScore} · Phong trào: ${record.movementScore}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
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
