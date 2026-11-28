package vn.hcmus.uniflow.feature.learning.ui.component

import androidx.compose.foundation.layout.fillMaxWidth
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
import vn.hcmus.uniflow.feature.learning.domain.model.DocumentItem
import vn.hcmus.uniflow.feature.learning.domain.usecase.validateFileName

@Composable
fun RenameDialog(
    document: DocumentItem,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var nameInput by remember(document.documentId) { mutableStateOf(document.fileName) }
    val validation = validateFileName(nameInput)
    val errorMessage = validation.exceptionOrNull()?.message

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Đổi tên tài liệu",
                style = MaterialTheme.typography.titleLarge,
            )
        },
        text = {
            OutlinedTextField(
                value = nameInput,
                onValueChange = { nameInput = it },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                isError = errorMessage != null,
                label = { Text("Tên tệp") },
                supportingText = if (errorMessage != null) {
                    {
                        Text(
                            text = errorMessage,
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                } else {
                    null
                },
            )
        },
        confirmButton = {
            Button(
                onClick = {
                    validation.getOrNull()?.let(onConfirm)
                },
                enabled = validation.isSuccess,
            ) {
                Text("Lưu")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Hủy")
            }
        },
    )
}
