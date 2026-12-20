package vn.hcmus.uniflow.feature.project.ui

import android.app.Application
import android.text.format.Formatter
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource as s
import androidx.compose.ui.unit.dp
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import vn.hcmus.uniflow.R
import vn.hcmus.uniflow.core.firebase.FirebaseServices
import vn.hcmus.uniflow.core.model.ProjectDocument
import vn.hcmus.uniflow.core.designsystem.UniFlowIcons

@Composable
internal fun projectFilesViewModel(uid: String, projectId: String): ProjectFilesViewModel {
    val application = LocalContext.current.applicationContext as Application
    return viewModel(key = "project-files-$uid-$projectId", factory = viewModelFactory {
        initializer { ProjectFilesViewModel(application, uid, FirebaseServices.projectFiles(projectId, uid)) }
    })
}

@Composable
internal fun ProjectFilesPanel(uid: String, projectId: String, manager: Boolean, query: String = "") {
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
    GlassCard(Modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(s(R.string.p1_project_files), Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
            if (manager) FilledTonalButton(enabled = !state.busy, onClick = { retryId = null; picker.launch(arrayOf("application/pdf", "text/plain", "image/png", "image/jpeg", "image/webp", "application/zip",
                "application/vnd.openxmlformats-officedocument.wordprocessingml.document", "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                "application/vnd.openxmlformats-officedocument.presentationml.presentation")) },
                modifier = Modifier.testTag("project-file-upload"), contentPadding = ProjectButtonPadding) {
                Icon(UniFlowIcons.Plus, null, Modifier.size(18.dp)); Spacer(Modifier.width(6.dp)); Text(s(R.string.p1_file_upload))
            }
        }
        Text(s(R.string.p1_file_policy_short), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        if (state.loading) CircularProgressIndicator(Modifier.size(20.dp))
        if (state.readFailed) Text(s(R.string.p1_file_failed), color = MaterialTheme.colorScheme.error)
        state.error?.let { Text(s(it), color = MaterialTheme.colorScheme.error) }
        state.message?.let { Text(s(it), style = MaterialTheme.typography.bodySmall) }
        if (state.busy) {
            if (state.total > 0 && !state.verifying) LinearProgressIndicator(
                progress = { (state.bytes.toFloat() / state.total).coerceIn(0f, 1f) }, modifier = Modifier.fillMaxWidth())
            else LinearProgressIndicator(Modifier.fillMaxWidth())
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(s(if (state.verifying) R.string.p1_file_verifying else R.string.p1_file_transferring), style = MaterialTheme.typography.bodySmall)
                    if (state.total > 0) Text("${Formatter.formatShortFileSize(LocalContext.current, state.bytes)} / ${Formatter.formatShortFileSize(LocalContext.current, state.total)}", style = MaterialTheme.typography.labelSmall)
                }
                if (!state.verifying) TextButton(onClick = vm::cancel) { Text(s(R.string.common_cancel)) }
            }
        }
        if (manager) {
            if (state.canRetry) OutlinedButton(enabled = !state.busy, onClick = vm::retry) { Text(s(R.string.p1_file_retry)) }
        }
        val keyword = vn.hcmus.uniflow.feature.project.domain.ProjectInput.searchKey(query)
        val documents = state.documents.filter { vn.hcmus.uniflow.feature.project.domain.ProjectInput.searchKey(it.fileName).contains(keyword) }
        if (!state.loading && !state.readFailed && documents.isEmpty()) Text(
            s(if (keyword.isEmpty()) R.string.p1_file_empty_list else R.string.project_assets_no_matches),
            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        documents.forEach { document -> key(document.id) {
            HorizontalDivider()
            ProjectFileRow(document, uid, manager, state.busy,
                download = { saveId = document.id; destination.launch(document.fileName) },
                retry = { retryId = document.id; picker.launch(arrayOf("*/*")) }, delete = { deleting = document })
        } }
    }
    deleting?.let { document -> AlertDialog(onDismissRequest = { deleting = null }, title = { Text(s(R.string.common_delete)) }, text = { Text(document.fileName) },
        confirmButton = { TextButton(onClick = { vm.delete(document); deleting = null }) { Text(s(R.string.common_confirm)) } },
        dismissButton = { TextButton(onClick = { deleting = null }) { Text(s(R.string.common_cancel)) } }) }
}

@Composable
private fun ProjectFileRow(document: ProjectDocument, uid: String, manager: Boolean, busy: Boolean,
    download: () -> Unit, retry: () -> Unit, delete: () -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    val status = s(when (document.status) {
        "READY" -> R.string.p1_file_status_ready; "DELETING" -> R.string.p1_file_status_deleting
        "FAILED" -> R.string.p1_file_status_failed; else -> R.string.p1_file_status_pending
    })
    Row(Modifier.fillMaxWidth().padding(vertical = 2.dp), verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Surface(shape = RoundedCornerShape(10.dp), color = MaterialTheme.colorScheme.secondaryContainer) {
            Icon(UniFlowIcons.File, null, Modifier.padding(8.dp).size(20.dp), tint = MaterialTheme.colorScheme.onSecondaryContainer)
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(document.fileName, style = MaterialTheme.typography.bodyMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text("${Formatter.formatShortFileSize(LocalContext.current, document.sizeBytes)} · $status",
                style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (document.status == "READY") IconButton(onClick = download, enabled = !busy) {
            Icon(UniFlowIcons.Download, s(R.string.p1_file_download_named, document.fileName), Modifier.size(20.dp))
        }
        if (manager) Box {
            IconButton(onClick = { expanded = true }, enabled = !busy) {
                Icon(UniFlowIcons.More, s(R.string.p1_file_actions, document.fileName), Modifier.size(20.dp))
            }
            ProjectMenu(expanded, { expanded = false }) {
                if (document.uploadedByUid == uid && document.status in listOf("PENDING", "FAILED"))
                    ProjectMenuItem(s(R.string.p1_file_retry_select), { expanded = false; retry() }, enabled = !busy)
                ProjectMenuItem(s(R.string.common_delete), { expanded = false; delete() }, enabled = !busy, destructive = true)
            }
        }
    }
}
