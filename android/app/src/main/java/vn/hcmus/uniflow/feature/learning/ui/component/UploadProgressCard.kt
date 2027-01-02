package vn.hcmus.uniflow.feature.learning.ui.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import vn.hcmus.uniflow.feature.learning.domain.storage.UploadState
import vn.hcmus.uniflow.feature.learning.domain.usecase.formatFileSize
import vn.hcmus.uniflow.feature.learning.ui.state.UploadItemUiState

@Composable
fun UploadProgressCard(
    item: UploadItemUiState,
    onCancel: () -> Unit,
    onRetry: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    ElevatedCard(
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.fileName,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = formatFileSize(item.sizeBytes),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                when (item.state) {
                    UploadState.Idle,
                    UploadState.Validating,
                    is UploadState.Progress -> {
                        TextButton(onClick = onCancel) {
                            Text(text = "Hủy")
                        }
                    }

                    is UploadState.Failed -> {
                        Row {
                            TextButton(onClick = onRetry) {
                                Text(text = "Thử lại")
                            }
                            TextButton(onClick = onDismiss) {
                                Text(text = "Đóng")
                            }
                        }
                    }

                    UploadState.Cancelled,
                    is UploadState.Success -> Unit
                }
            }

            when (val state = item.state) {
                UploadState.Idle,
                UploadState.Validating -> {
                    Text(
                        text = "Đang kiểm tra tệp...",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                }

                is UploadState.Progress -> {
                    Text(
                        text = "Đang tải lên ${state.percent}%",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    LinearProgressIndicator(
                        progress = { (state.percent / 100f).coerceIn(0f, 1f) },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                is UploadState.Failed -> {
                    Text(
                        text = state.message,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }

                UploadState.Cancelled,
                is UploadState.Success -> Unit
            }
        }
    }
}
