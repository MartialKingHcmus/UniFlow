package vn.hcmus.uniflow.feature.learning.ui.screen

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
fun LearningPlaceholderScreen(
    courseId: String? = null,
    documentId: String? = null,
    onNavigateBack: (() -> Unit)? = null,
) {
    val heading = if (!documentId.isNullOrBlank()) {
        "Document Viewer (Screen 2.2 / F2.05) – sắp ra mắt"
    } else {
        "Document Library (Screen 2.2) – sắp ra mắt"
    }

    Scaffold { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = heading,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            if (!courseId.isNullOrBlank()) {
                Text(
                    text = "courseId: $courseId",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
            if (!documentId.isNullOrBlank()) {
                Text(
                    text = "documentId: $documentId",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
            if (onNavigateBack != null) {
                Button(onClick = onNavigateBack) {
                    Text(text = "Quay lại")
                }
            }
        }
    }
}
