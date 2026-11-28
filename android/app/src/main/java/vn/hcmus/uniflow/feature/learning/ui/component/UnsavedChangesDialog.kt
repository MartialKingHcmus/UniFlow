package vn.hcmus.uniflow.feature.learning.ui.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

@Composable
fun UnsavedChangesDialog(
    onSaveAndLeave: () -> Unit,
    onDiscardAndLeave: () -> Unit,
    onStay: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onStay,
        title = {
            Text(
                text = "Lưu thay đổi?",
                style = MaterialTheme.typography.titleLarge,
            )
        },
        text = {
            Text(
                text = "Bạn có thay đổi chưa được lưu. Bạn muốn lưu trước khi rời màn hình không?",
                style = MaterialTheme.typography.bodyMedium,
            )
        },
        confirmButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                TextButton(onClick = onDiscardAndLeave) {
                    Text(
                        text = "Bỏ",
                        color = MaterialTheme.colorScheme.error,
                    )
                }
                Button(onClick = onSaveAndLeave) {
                    Text(text = "Lưu")
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onStay) {
                Text(text = "Ở lại")
            }
        },
    )
}
