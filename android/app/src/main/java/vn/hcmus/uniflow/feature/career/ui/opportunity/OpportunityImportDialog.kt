package vn.hcmus.uniflow.feature.career.ui.opportunity

import vn.hcmus.uniflow.core.designsystem.CompactFilterChip
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import vn.hcmus.uniflow.feature.career.domain.model.OpportunityCategory

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OpportunityImportDialog(
    onDismiss: () -> Unit,
    onSubmit: (
        title: String,
        organizer: String,
        category: OpportunityCategory,
        sourceUrl: String,
        summary: String,
        deadlineDate: String?,
        onResult: (Result<*>) -> Unit
    ) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var organizer by remember { mutableStateOf("") }
    var category by remember { mutableStateOf(OpportunityCategory.SCHOLARSHIP) }
    var sourceUrl by remember { mutableStateOf("") }
    var summary by remember { mutableStateOf("") }
    var deadlineDate by remember { mutableStateOf("") }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Nhập cơ hội thủ công (F5.10)") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                errorMessage?.let { msg ->
                    Text(
                        text = msg,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Tiêu đề *") }
                )
                OutlinedTextField(
                    value = organizer,
                    onValueChange = { organizer = it },
                    label = { Text("Đơn vị / Nguồn *") }
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OpportunityCategory.entries.forEach { cat ->
                        CompactFilterChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            label = { Text(cat.name) }
                        )
                    }
                }
                OutlinedTextField(
                    value = sourceUrl,
                    onValueChange = { sourceUrl = it },
                    label = { Text("URL nguồn gốc * (https://...)") }
                )
                OutlinedTextField(
                    value = deadlineDate,
                    onValueChange = { deadlineDate = it },
                    label = { Text("Hạn nộp (YYYY-MM-DD, để trống nếu chưa rõ)") }
                )
                OutlinedTextField(
                    value = summary,
                    onValueChange = { summary = it },
                    label = { Text("Mô tả ngắn") }
                )
            }
        },
        confirmButton = {
            Button(onClick = {
                onSubmit(title, organizer, category, sourceUrl, summary, deadlineDate) { result ->
                    result.onSuccess {
                        onDismiss()
                    }.onFailure { err ->
                        errorMessage = err.message ?: "Dữ liệu không hợp lệ"
                    }
                }
            }) {
                Text("Lưu cá nhân")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Hủy")
            }
        }
    )
}
