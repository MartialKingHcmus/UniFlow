package vn.hcmus.uniflow.feature.learning.ui.screen

import vn.hcmus.uniflow.core.designsystem.AppTopBar
import vn.hcmus.uniflow.core.designsystem.AppPageTitle
import vn.hcmus.uniflow.core.designsystem.pageContainerColor
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.ui.res.stringResource
import vn.hcmus.uniflow.R
import vn.hcmus.uniflow.core.designsystem.UniFlowIcons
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
    val message = if (!documentId.isNullOrBlank()) {
        stringResource(R.string.learning_document_viewer_pending)
    } else {
        stringResource(R.string.learning_documents_pending)
    }

    Scaffold(containerColor = pageContainerColor, topBar = {
        AppTopBar(title = { AppPageTitle(stringResource(R.string.nav_learning)) }, navigationIcon = {
            if (onNavigateBack != null) IconButton(onClick = onNavigateBack) {
                Icon(UniFlowIcons.Back, stringResource(R.string.settings_back))
            }
        })
    }) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = message,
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
