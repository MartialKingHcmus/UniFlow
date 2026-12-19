package vn.hcmus.uniflow.feature.project.ui

import android.app.Application
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource as s
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import vn.hcmus.uniflow.R
import vn.hcmus.uniflow.core.firebase.FirebaseServices
import vn.hcmus.uniflow.core.model.ProjectDocument

@Composable
internal fun projectFilesViewModel(uid: String, projectId: String): ProjectFilesViewModel {
    val application = LocalContext.current.applicationContext as Application
    return viewModel(key = "project-files-$uid-$projectId", factory = viewModelFactory {
        initializer { ProjectFilesViewModel(application, uid, FirebaseServices.projectFiles(projectId, uid)) }
    })
}

@Composable
internal fun ProjectFilesPanel(uid: String, projectId: String, manager: Boolean) {
    val vm = projectFilesViewModel(uid, projectId)
    val state by vm.state.collectAsState()
    var retryId by rememberSaveable { mutableStateOf<String?>(null) }
    var saveId by rememberSaveable { mutableStateOf<String?>(null) }
    var deleting by remember { mutableStateOf<ProjectDocument?>(null) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) { val id = retryId; if (id == null) vm.upload(uri) else vm.upload(uri, id) }
        retryId = null
    }
    val destination = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/octet-stream")) { uri ->
        val documentId = saveId
        if (uri != null && documentId != null) vm.download(documentId, uri)
        saveId = null
    }
    P1Section(s(R.string.p1_project_files)) {
        Text(s(R.string.p1_file_policy), style = MaterialTheme.typography.bodySmall)
        if (state.loading) CircularProgressIndicator(Modifier.size(20.dp))
        state.error?.let { Text(s(it), color = MaterialTheme.colorScheme.error) }
        state.message?.let { Text(s(it), style = MaterialTheme.typography.bodySmall) }
        if (state.busy) {
            if (state.total > 0 && !state.verifying) LinearProgressIndicator(
                progress = { (state.bytes.toFloat() / state.total).coerceIn(0f, 1f) }, modifier = Modifier.fillMaxWidth())
            else LinearProgressIndicator(Modifier.fillMaxWidth())
            Text(s(if (state.verifying) R.string.p1_file_verifying else R.string.p1_file_transferring), style = MaterialTheme.typography.bodySmall)
            if (!state.verifying) TextButton(onClick = vm::cancel) { Text(s(R.string.common_cancel)) }
        }
        if (manager) {
            Button(enabled = !state.busy, onClick = { retryId = null; picker.launch(arrayOf("application/pdf", "text/plain", "image/png", "image/jpeg", "image/webp", "application/zip",
                "application/vnd.openxmlformats-officedocument.wordprocessingml.document", "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                "application/vnd.openxmlformats-officedocument.presentationml.presentation")) },
                modifier = Modifier.testTag("project-file-upload")) { Text(s(R.string.p1_file_upload)) }
            if (state.canRetry) OutlinedButton(enabled = !state.busy, onClick = vm::retry) { Text(s(R.string.p1_file_retry)) }
        }
        state.documents.forEach { document ->
            HorizontalDivider()
            Text(document.fileName, style = MaterialTheme.typography.titleSmall)
            val size = if (document.sizeBytes < 1024) "${document.sizeBytes} B" else "${document.sizeBytes / 1024} KB"
            val status = s(when (document.status) {
                "READY" -> R.string.p1_file_status_ready; "DELETING" -> R.string.p1_file_status_deleting
                "FAILED" -> R.string.p1_file_status_failed; else -> R.string.p1_file_status_pending
            })
            Text("$size · $status", style = MaterialTheme.typography.bodySmall)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (document.status == "READY") TextButton(enabled = !state.busy, onClick = { saveId = document.id; destination.launch(document.fileName) }) { Text(s(R.string.p1_file_download)) }
                if (manager && document.uploadedByUid == uid && document.status in listOf("PENDING", "FAILED")) TextButton(enabled = !state.busy,
                    onClick = { retryId = document.id; picker.launch(arrayOf("*/*")) }) { Text(s(R.string.p1_file_retry_select)) }
                if (manager) TextButton(enabled = !state.busy, onClick = { deleting = document }) { Text(s(R.string.common_delete)) }
            }
        }
    }
    deleting?.let { document -> AlertDialog(onDismissRequest = { deleting = null }, title = { Text(s(R.string.common_delete)) }, text = { Text(document.fileName) },
        confirmButton = { TextButton(onClick = { vm.delete(document); deleting = null }) { Text(s(R.string.common_confirm)) } },
        dismissButton = { TextButton(onClick = { deleting = null }) { Text(s(R.string.common_cancel)) } }) }
}
