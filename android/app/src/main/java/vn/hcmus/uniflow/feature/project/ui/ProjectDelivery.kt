package vn.hcmus.uniflow.feature.project.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource as s
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.flow.catch
import vn.hcmus.uniflow.R
import vn.hcmus.uniflow.core.settings.userDateFormatter
import vn.hcmus.uniflow.feature.project.domain.*

@Composable
internal fun TaskSubmissions(vm: ProjectViewModel, state: ProjectState, w: Workspace, task: ProjectTask, manager: Boolean) {
    val dates = userDateFormatter()
    val uri = LocalUriHandler.current
    var link by rememberSaveable(task.id) { mutableStateOf("") }
    var note by rememberSaveable(task.id) { mutableStateOf("") }
    var review by rememberSaveable(task.id) { mutableStateOf("") }
    var openFailed by remember(task.id) { mutableStateOf(false) }
    val enabled = !state.busy
    val submissions = state.p1.submissions.filter { it.text("taskId") == task.id }.sortedByDescending { it.number("createdAt") }
    if (task.assigneeUid == vm.uid && task.status !in listOf(TaskStatus.REVIEW, TaskStatus.DONE)) {
        Text(s(R.string.p1_submission_hint), style = MaterialTheme.typography.bodySmall)
        P1Field(s(R.string.p1_resource_url), link, { link = it }, enabled, validUrl(link), 2048)
        P1Field(s(R.string.p1_note), note, { note = it }, enabled, ProjectInput.descriptionError(note) == null, 2000, true)
        FilledTonalButton(enabled = enabled && validUrl(link) && ProjectInput.descriptionError(note) == null,
            contentPadding = ProjectButtonPadding, onClick = {
                vm.submit("submitTask", w.project.id, mapOf("taskId" to task.id, "version" to task.version, "url" to link, "note" to note)) { link = ""; note = "" }
            }) { Text(s(R.string.p1_submit_review)) }
    }
    if (submissions.isEmpty()) Text(s(R.string.project_task_no_submissions), style = MaterialTheme.typography.bodySmall)
    submissions.forEach { submission ->
        key(submission.id) {
            val status = submission.text("status")
            val label = when (status) {
                "APPROVED" -> R.string.p1_approved
                "CHANGES_REQUESTED" -> R.string.p1_changes_requested
                else -> R.string.p1_pending
            }
            GlassCard(Modifier.fillMaxWidth()) {
                Text(s(label), style = MaterialTheme.typography.titleSmall)
                Text(dates.dateTime(submission.number("createdAt").toLong()), style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                submission.text("note").takeIf { it.isNotBlank() }?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
                submission.text("fileName").takeIf { it.isNotBlank() }?.let { Text(it, style = MaterialTheme.typography.labelMedium) }
                if (validUrl(submission.text("url"))) TextButton(contentPadding = ProjectButtonPadding,
                    onClick = { openFailed = runCatching { uri.openUri(submission.text("url")) }.isFailure }) {
                    Text(s(R.string.p1_open_resource))
                }
                submission.text("comment").takeIf { it.isNotBlank() }?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
                if (manager && submission.text("authorUid") != vm.uid && status == "PENDING" && task.status == TaskStatus.REVIEW) {
                    P1Field(s(R.string.p1_review_comment), review, { review = it }, enabled, ProjectInput.descriptionError(review) == null, 2000, true)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        TextButton(enabled = enabled && ProjectInput.descriptionError(review) == null, contentPadding = ProjectButtonPadding, onClick = {
                            vm.submit("reviewSubmission", w.project.id, mapOf("submissionId" to submission.id, "version" to submission.version(),
                                "approve" to true, "comment" to review)) { review = "" }
                        }) { Text(s(R.string.project_approve)) }
                        TextButton(enabled = enabled && hasContent(review) && ProjectInput.descriptionError(review) == null,
                            contentPadding = ProjectButtonPadding, onClick = {
                                vm.submit("reviewSubmission", w.project.id, mapOf("submissionId" to submission.id, "version" to submission.version(),
                                    "approve" to false, "comment" to review)) { review = "" }
                            }) { Text(s(R.string.p1_request_changes)) }
                    }
                }
            }
        }
    }
    if (openFailed) Text(s(R.string.p1_open_failed), color = MaterialTheme.colorScheme.error)
}

@Composable
internal fun TaskComments(vm: ProjectViewModel, state: ProjectState, w: Workspace, task: ProjectTask) {
    val dates = userDateFormatter()
    var comment by rememberSaveable(task.id) { mutableStateOf("") }
    var commentsFailed by remember(task.id) { mutableStateOf(false) }
    val comments by remember(w.project.id, task.id) { vm.comments(task.id).catch { commentsFailed = true } }.collectAsState(initial = emptyList())
    val enabled = !state.busy
    if (commentsFailed) Text(s(R.string.message_read_failed), color = MaterialTheme.colorScheme.error)
    else if (comments.isEmpty()) Text(s(R.string.project_task_no_comments), style = MaterialTheme.typography.bodySmall)
    comments.asReversed().forEach { record ->
        Column(Modifier.fillMaxWidth().padding(vertical = 3.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            val name = w.members.firstOrNull { it.uid == record.text("authorUid") }?.email?.takeIf { it.isNotBlank() }
                ?: s(R.string.project_former_member)
            Text("$name · ${dates.dateTime(record.number("createdAt").toLong())}", style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(record.text("body"), style = MaterialTheme.typography.bodyMedium)
        }
        HorizontalDivider()
    }
    P1Field(s(R.string.p1_comment), comment, { comment = it }, enabled, hasContent(comment) && ProjectInput.descriptionError(comment) == null, 2000, true)
    FilledTonalButton(enabled = enabled && hasContent(comment) && ProjectInput.descriptionError(comment) == null,
        contentPadding = ProjectButtonPadding, onClick = {
            vm.submit("addComment", w.project.id, mapOf("taskId" to task.id, "body" to comment)) { comment = "" }
        }) { Text(s(R.string.p1_send)) }
}

@Composable
internal fun DeliveryPanel(vm: ProjectViewModel, state: ProjectState, w: Workspace, manager: Boolean) {
    var section by rememberSaveable(w.project.id) { mutableStateOf("files") }
    val sections = rememberSaveableStateHolder()
    var query by rememberSaveable { mutableStateOf("") }
    var searching by rememberSaveable { mutableStateOf(false) }
    var searchRequest by remember { mutableIntStateOf(0) }
    Row(Modifier.fillMaxWidth(), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
        Row(Modifier.weight(1f).horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        listOf("files" to R.string.project_files_tab, "links" to R.string.project_links_tab,
            "checklist" to R.string.project_checklist_tab).forEach { (key, label) ->
            ProjectFilter(s(label), section == key, { section = key })
        }
        }
        IconButton(onClick = { searching = true; searchRequest++ }, modifier = Modifier.size(40.dp)) {
            Icon(vn.hcmus.uniflow.core.designsystem.UniFlowIcons.Search, s(R.string.project_assets_search), Modifier.size(19.dp))
        }
    }
    if (searching) ProjectSearchField(query, { query = it }, R.string.project_assets_search, searchRequest,
        close = { searching = false; query = ""; searchRequest = 0 }, modifier = Modifier.fillMaxWidth())
    sections.SaveableStateProvider(section) {
        if (section == "files") ProjectFilesPanel(vm.uid, w.project.id, manager, query)
        else if (state.p1Loading) LinearProgressIndicator(Modifier.fillMaxWidth())
        else if (state.p1Error != null) {
            state.p1Error?.let { Text(s(it), color = MaterialTheme.colorScheme.error) }
            TextButton(onClick = vm::retryReads, enabled = !state.busy) { Text(s(R.string.project_reload)) }
        } else if (section == "links") ResourcesPanel(vm, state, w, manager, query)
        else FinalChecklist(vm, state, w, manager, query)
    }
}

@Composable
private fun ResourcesPanel(vm: ProjectViewModel, state: ProjectState, w: Workspace, manager: Boolean, query: String) {
    val enabled = !state.busy
    val uri = LocalUriHandler.current
    var title by rememberSaveable(w.project.id) { mutableStateOf("") }
    var link by rememberSaveable(w.project.id) { mutableStateOf("") }
    var taskId by rememberSaveable(w.project.id) { mutableStateOf<String?>(null) }
    var editing by rememberSaveable(w.project.id) { mutableStateOf<String?>(null) }
    var version by rememberSaveable(w.project.id) { mutableIntStateOf(0) }
    var openFailed by remember { mutableStateOf(false) }
    var deleteResource by remember { mutableStateOf<P1Record?>(null) }
    var form by rememberSaveable(w.project.id) { mutableStateOf(false) }
    P1Section(s(R.string.p1_resources)) {
        val resources = state.p1.resources.filter { it.matchesAsset(query, "title", "url", "fileName") }
        if (resources.isEmpty()) Text(s(if (query.isBlank()) R.string.project_links_empty else R.string.project_assets_no_matches), style = MaterialTheme.typography.bodySmall)
        resources.forEach { resource ->
            Row {
                Column(Modifier.weight(1f)) {
                    Text(resource.text("title"), style = MaterialTheme.typography.titleSmall)
                    Text(resource.text("url"), style = MaterialTheme.typography.bodySmall, maxLines = 2)
                    if (resource.text("taskId").isNotBlank()) Text(w.tasks.firstOrNull { it.id == resource.text("taskId") }?.title ?: s(R.string.p1_linked_task_missing), style = MaterialTheme.typography.labelSmall)
                }
                TextButton(onClick = { if (validUrl(resource.text("url"))) openFailed = runCatching { uri.openUri(resource.text("url")) }.isFailure }) { Text(s(R.string.p1_open_resource)) }
            }
            if (manager) Row {
                TextButton(enabled = enabled, onClick = { form = true; editing = resource.id; version = resource.version(); title = resource.text("title"); link = resource.text("url"); taskId = resource.text("taskId").ifBlank { null } }) { Text(s(R.string.project_update_task)) }
                TextButton(enabled = enabled, onClick = { deleteResource = resource }) { Text(s(R.string.common_delete)) }
            }
        }
        if (manager && !form) FilledTonalButton(onClick = { form = true }, enabled = enabled, contentPadding = ProjectButtonPadding) {
            Icon(vn.hcmus.uniflow.core.designsystem.UniFlowIcons.Plus, null, Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text(s(R.string.project_add_link))
        }
        if (manager && form) {
            HorizontalDivider()
            P1Field(s(R.string.p1_resource_title), title, { title = it }, enabled, ProjectInput.titleError(title) == null)
            P1Field(s(R.string.p1_resource_url), link, { link = it }, enabled, validUrl(link), 2048)
            P1Choice(s(R.string.p1_link_task), taskId, listOf(null to s(R.string.p1_no_link)) + w.tasks.map { it.id to it.title }, enabled) { taskId = it }
            Button(enabled = enabled && ProjectInput.titleError(title) == null && validUrl(link) && (taskId == null || w.tasks.any { it.id == taskId }), onClick = {
                vm.submit("saveResource", w.project.id, mapOf("id" to editing, "version" to version, "title" to title, "url" to link, "taskId" to taskId)) { title = ""; link = ""; taskId = null; editing = null; version = 0; form = false }
            }) { Text(s(R.string.editor_save)) }
            TextButton(enabled = enabled, onClick = { title = ""; link = ""; taskId = null; editing = null; version = 0; form = false }) { Text(s(R.string.common_cancel)) }
        }
    }
    if (openFailed) Text(s(R.string.p1_open_failed), color = MaterialTheme.colorScheme.error)
    deleteResource?.let { resource -> AlertDialog(onDismissRequest = { if (enabled) deleteResource = null }, title = { Text(s(R.string.common_delete)) }, text = { Text(resource.text("title")) },
        confirmButton = { TextButton(enabled = enabled, onClick = { vm.submit("deleteResource", w.project.id, mapOf("id" to resource.id, "version" to resource.version())) { deleteResource = null } }) { Text(s(R.string.common_confirm)) } },
        dismissButton = { TextButton(enabled = enabled, onClick = { deleteResource = null }) { Text(s(R.string.common_cancel)) } }) }
}

@Composable
private fun FinalChecklist(vm: ProjectViewModel, state: ProjectState, w: Workspace, manager: Boolean, query: String) {
    var title by rememberSaveable(w.project.id) { mutableStateOf("") }
    var expected by rememberSaveable(w.project.id) { mutableStateOf("") }
    var actual by rememberSaveable(w.project.id) { mutableStateOf("") }
    var taskId by rememberSaveable(w.project.id) { mutableStateOf<String?>(null) }
    var resourceId by rememberSaveable(w.project.id) { mutableStateOf<String?>(null) }
    var checked by rememberSaveable(w.project.id) { mutableStateOf(false) }
    var submitted by rememberSaveable(w.project.id) { mutableStateOf(false) }
    var editing by rememberSaveable(w.project.id) { mutableStateOf<String?>(null) }
    var version by rememberSaveable(w.project.id) { mutableIntStateOf(0) }
    var deleting by remember { mutableStateOf<P1Record?>(null) }
    var form by rememberSaveable(w.project.id) { mutableStateOf(false) }
    val enabled = !state.busy
    fun reset() { title = ""; expected = ""; actual = ""; taskId = null; resourceId = null; checked = false; submitted = false; editing = null; version = 0; form = false }
    P1Section(s(R.string.p1_final_checklist)) {
        Text(s(R.string.p1_external_submission), style = MaterialTheme.typography.bodySmall)
        val items = state.p1.deliverables.filter { it.matchesAsset(query, "title", "expectedFileName", "actualFileName") }
        if (items.isEmpty()) Text(s(if (query.isBlank()) R.string.p1_empty_requirements else R.string.project_assets_no_matches))
        items.forEach { item ->
            Text("${if (item.flag("checked")) "✓" else "○"} ${item.text("title")}", style = MaterialTheme.typography.titleSmall)
            Text(s(if (item.flag("externallySubmitted")) R.string.p1_external_confirmed else R.string.p1_external_pending), style = MaterialTheme.typography.bodySmall)
            if (item.text("expectedFileName").isNotBlank()) Text("${item.text("expectedFileName")} / ${item.text("actualFileName")}", style = MaterialTheme.typography.bodySmall)
            if (manager) Row {
                TextButton(enabled = enabled, onClick = { form = true; editing = item.id; version = item.version(); title = item.text("title"); expected = item.text("expectedFileName"); actual = item.text("actualFileName");
                    taskId = item.text("taskId").ifBlank { null }; resourceId = item.text("resourceId").ifBlank { null }; checked = item.flag("checked"); submitted = item.flag("externallySubmitted") }) { Text(s(R.string.project_update_task)) }
                TextButton(enabled = enabled, onClick = { deleting = item }) { Text(s(R.string.common_delete)) }
            }
        }
        if (manager && !form) FilledTonalButton(onClick = { form = true }, enabled = enabled, contentPadding = ProjectButtonPadding) {
            Icon(vn.hcmus.uniflow.core.designsystem.UniFlowIcons.Plus, null, Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text(s(R.string.project_add_deliverable))
        }
        if (manager && form) {
            HorizontalDivider()
            P1Field(s(R.string.p1_requirement), title, { title = it }, enabled, ProjectInput.titleError(title) == null)
            P1Choice(s(R.string.p1_link_task), taskId, listOf(null to s(R.string.p1_no_link)) + w.tasks.map { it.id to it.title }, enabled) { taskId = it }
            P1Choice(s(R.string.p1_resources), resourceId, listOf(null to s(R.string.p1_no_link)) + state.p1.resources.map { it.id to it.text("title") }, enabled) { resourceId = it }
            P1Field(s(R.string.p1_expected_filename), expected, { expected = it }, enabled, expected.isEmpty() || ProjectInput.titleError(expected) == null)
            P1Field(s(R.string.p1_actual_filename), actual, { actual = it }, enabled, (!checked || expected.isEmpty() || actual == expected) && (actual.isEmpty() || ProjectInput.titleError(actual) == null))
            Row { Checkbox(checked, { checked = it }, enabled = enabled); Text(s(R.string.p1_requirement_checked), Modifier.weight(1f).padding(top = 12.dp)) }
            Row { Checkbox(submitted, { submitted = it }, enabled = enabled); Text(s(R.string.p1_submitted_external), Modifier.weight(1f).padding(top = 12.dp)) }
            val valid = ProjectInput.titleError(title) == null && (expected.isEmpty() || ProjectInput.titleError(expected) == null) && (actual.isEmpty() || ProjectInput.titleError(actual) == null) &&
                (!checked || expected.isEmpty() || actual == expected) && (taskId == null || w.tasks.any { it.id == taskId }) && (resourceId == null || state.p1.resources.any { it.id == resourceId })
            Button(enabled = enabled && valid, onClick = { vm.submit("saveDeliverable", w.project.id, mapOf("id" to editing, "version" to version, "title" to title, "taskId" to taskId, "resourceId" to resourceId,
                "expectedFileName" to expected, "actualFileName" to actual, "checked" to checked, "externallySubmitted" to submitted)) { reset() } }) { Text(s(R.string.editor_save)) }
            TextButton(enabled = enabled, onClick = { reset() }) { Text(s(R.string.common_cancel)) }
        }
    }
    deleting?.let { item -> AlertDialog(onDismissRequest = { if (enabled) deleting = null }, title = { Text(s(R.string.common_delete)) }, text = { Text(item.text("title")) },
        confirmButton = { TextButton(enabled = enabled, onClick = { vm.submit("deleteDeliverable", w.project.id, mapOf("id" to item.id, "version" to item.version())) { deleting = null; if (editing == item.id) reset() } }) { Text(s(R.string.common_confirm)) } },
        dismissButton = { TextButton(enabled = enabled, onClick = { deleting = null }) { Text(s(R.string.common_cancel)) } }) }
}

private fun P1Record.matchesAsset(query: String, vararg fields: String) =
    ProjectInput.searchKey(query).let { key -> key.isEmpty() || fields.any { ProjectInput.searchKey(text(it)).contains(key) } }
