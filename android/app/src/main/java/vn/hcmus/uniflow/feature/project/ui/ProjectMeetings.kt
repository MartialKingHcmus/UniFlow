package vn.hcmus.uniflow.feature.project.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.clickable
import androidx.compose.ui.Alignment
import vn.hcmus.uniflow.core.designsystem.UniFlowIcons
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.LocalContext
import vn.hcmus.uniflow.core.settings.LocalUserSettings
import vn.hcmus.uniflow.feature.project.notifications.MeetingReminders
import androidx.compose.ui.res.stringResource as s
import androidx.compose.ui.unit.dp
import vn.hcmus.uniflow.R
import vn.hcmus.uniflow.core.settings.userDateFormatter
import vn.hcmus.uniflow.feature.project.domain.*
import java.io.Serializable

@Composable
internal fun MeetingsPanel(vm: ProjectViewModel, state: ProjectState, w: Workspace, manager: Boolean) {
    val dates = userDateFormatter()
    val enabled = !state.busy && !state.aiBusy
    var from by rememberSaveable(w.project.id) { mutableStateOf("") }
    var to by rememberSaveable(w.project.id) { mutableStateOf("") }
    var duration by rememberSaveable(w.project.id) { mutableStateOf("60") }
    var share by rememberSaveable(w.project.id) { mutableStateOf(false) }
    var free by rememberSaveable(w.project.id) { mutableStateOf(true) }
    var title by rememberSaveable(w.project.id) { mutableStateOf("") }
    var purpose by rememberSaveable(w.project.id) { mutableStateOf("") }
    var options by rememberSaveable(w.project.id) { mutableStateOf(arrayListOf<String>()) }
    var confirmPoll by rememberSaveable { mutableStateOf<String?>(null) }
    var confirmOption by rememberSaveable { mutableIntStateOf(0) }
    var meetUrl by rememberSaveable { mutableStateOf("") }
    val start = parsedDate(from); val end = parsedDate(to)
    val validRange = start != null && end != null && start > System.currentTimeMillis() && end > start && end - start <= 12 * 3600000
    val own = state.p1.availability.firstOrNull { it.id == vm.uid }
    val context = LocalContext.current
    val reminderMinutes = LocalUserSettings.current.meetingReminderMinutes
    LaunchedEffect(state.p1.meetings, reminderMinutes) {
        if (reminderMinutes != null && !state.p1Loading) MeetingReminders.refresh(context)
    }
    ProjectMeetingCalendar(state.p1.meetings)
    state.p1.meetings.sortedBy { it.number("startAt") }.forEach { meeting ->
        key(meeting.id) { MeetingCard(vm, state, w, manager, meeting) }
    }
    MeetingOptions(s(R.string.p1_availability)) {
        Text(s(R.string.p1_availability_hint), style = MaterialTheme.typography.bodySmall)
        Text(s(R.string.p1_start)); DeadlineField(from, { from = it }, enabled)
        Text(s(R.string.p1_end)); DeadlineField(to, { to = it }, enabled)
        if (from.isNotBlank() && to.isNotBlank() && !validRange) Text(s(R.string.p1_interval_invalid), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
        P1Field(s(R.string.p1_duration), duration, { duration = it }, enabled, duration.toIntOrNull() in 15..240, 3)
        MeetingSwitch(s(R.string.p1_free_range), free, enabled) { free = it }
        MeetingSwitch(s(R.string.p1_share_free_busy), share, enabled) { share = it }
        FilledTonalButton(contentPadding = ProjectButtonPadding, enabled = enabled && validRange && share, onClick = {
            vm.submit("saveAvailability", w.project.id, mapOf("version" to (own?.version() ?: 0), "consented" to true,
                "startAt" to start, "endAt" to end, "intervals" to if (free) listOf(mapOf("startAt" to start, "endAt" to end)) else emptyList<Any>()))
        }) { Text(s(R.string.p1_share)) }
        if (own?.flag("consented") == true) TextButton(enabled = enabled, onClick = {
            vm.submit("saveAvailability", w.project.id, mapOf("version" to own.version(), "consented" to false,
                "startAt" to own.number("startAt").toLong(), "endAt" to own.number("endAt").toLong(), "intervals" to emptyList<Any>()))
        }) { Text(s(R.string.p1_revoke)) }
        if (validRange && duration.toIntOrNull() in 15..240) {
            val slots = suggestMeetingSlots(w.members.map { it.uid }, state.p1.availability, start!!, end!!, duration.toInt())
            if (slots.none { it.available == it.total && it.unknown == 0 }) Text(s(R.string.p1_no_common_slot), color = MaterialTheme.colorScheme.onSurfaceVariant)
            slots.forEach { slot ->
                Text("${dates.dateTime(slot.startAt)} – ${dates.dateTime(slot.endAt)}", style = MaterialTheme.typography.bodySmall)
                Text(s(R.string.p1_slot_counts, slot.available, slot.total, slot.unknown), style = MaterialTheme.typography.labelMedium)
                if (manager) TextButton(onClick = { val key = "${slot.startAt}:${slot.endAt}"; if (key !in options) options = ArrayList(options + key) }, enabled = enabled && options.size < 10) { Text(s(R.string.p1_add_option)) }
            }
        }
    }
    if (manager) MeetingOptions(s(R.string.p1_new_poll)) {
        P1Field(s(R.string.p1_poll_title), title, { title = it }, enabled, ProjectInput.titleError(title) == null)
        P1Field(s(R.string.p1_meeting_purpose), purpose, { purpose = it }, enabled, true, 600, true)
        Text(s(R.string.p1_poll_hint), style = MaterialTheme.typography.bodySmall)
        OutlinedButton(enabled = enabled && validRange && options.size < 10 && "$start:$end" !in options, onClick = { options = ArrayList(options + "$start:$end") }) { Text(s(R.string.p1_add_range)) }
        options.forEachIndexed { index, key ->
            val parts = key.split(':')
            Row { Text("${dates.dateTime(parts[0].toLong())} – ${dates.dateTime(parts[1].toLong())}", Modifier.weight(1f), style = MaterialTheme.typography.bodySmall)
                TextButton(enabled = enabled, onClick = { options = ArrayList(options.filterIndexed { i, _ -> i != index }) }) { Text(s(R.string.common_delete)) } }
        }
        val futureOptions = options.all { it.substringBefore(':').toLong() > System.currentTimeMillis() }
        if (!futureOptions) Text(s(R.string.p1_interval_invalid), color = MaterialTheme.colorScheme.error)
        FilledTonalButton(contentPadding = ProjectButtonPadding, enabled = enabled && ProjectInput.titleError(title) == null && options.isNotEmpty() && futureOptions, onClick = {
            vm.submit("savePoll", w.project.id, mapOf("version" to 0, "title" to title, "purpose" to purpose, "options" to options.map { key ->
                val parts = key.split(':'); mapOf("startAt" to parts[0].toLong(), "endAt" to parts[1].toLong())
            })) { options = arrayListOf(); title = ""; purpose = "" }
        }) { Text(s(R.string.p1_create_poll)) }
    }
    state.p1.polls.filter { it.text("status") == "OPEN" }.forEach { poll ->
        P1Section(poll.text("title")) {
            if (poll.text("purpose").isNotBlank()) Text(poll.text("purpose"), style = MaterialTheme.typography.bodySmall)

            val votes = poll.rows("_votes").filter { v -> w.members.any { it.uid == v["uid"] } }
            val mine = (votes.firstOrNull { it["uid"] == vm.uid }?.get("choices") as? List<*>)?.mapNotNull { (it as? Number)?.toInt() }.orEmpty()
            poll.rows("options").forEachIndexed { index, option ->
                val a = (option["startAt"] as? Number)?.toLong() ?: 0; val b = (option["endAt"] as? Number)?.toLong() ?: 0
                val count = votes.count { ((it["choices"] as? List<*>)?.mapNotNull { n -> (n as? Number)?.toInt() }).orEmpty().contains(index) }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(index in mine, { checked -> vm.submit("votePoll", w.project.id, mapOf("pollId" to poll.id, "choices" to if (checked) mine + index else mine - index)) }, enabled = enabled && a > System.currentTimeMillis())
                    Column(Modifier.weight(1f)) { Text("${dates.dateTime(a)} – ${dates.dateTime(b)}", style = MaterialTheme.typography.bodySmall); Text(s(R.string.p1_votes, count), style = MaterialTheme.typography.labelSmall) }
                }
                if (manager) TextButton(enabled = enabled && a > System.currentTimeMillis(), onClick = { confirmPoll = poll.id; confirmOption = index; meetUrl = "" }) { Text(s(R.string.p1_confirm_meeting)) }
            }
        }
    }
    if (confirmPoll != null) AlertDialog(onDismissRequest = { if (!state.busy) confirmPoll = null }, title = { Text(s(R.string.p1_confirm_meeting)) }, text = {
        Column { Text(s(R.string.p1_confirm_meeting_hint)); P1Field(s(R.string.p1_meet_link), meetUrl, { meetUrl = it }, enabled, meetUrl.isBlank() || validUrl(meetUrl, true), 2048) }
    }, confirmButton = { TextButton(enabled = enabled && (meetUrl.isBlank() || validUrl(meetUrl, true)), onClick = {
        val poll = state.p1.polls.firstOrNull { it.id == confirmPoll } ?: return@TextButton
        vm.submit("confirmMeeting", w.project.id, mapOf("pollId" to poll.id, "version" to poll.version(), "optionIndex" to confirmOption, "meetUrl" to meetUrl)) { confirmPoll = null }
    }) { Text(s(R.string.common_confirm)) } }, dismissButton = { TextButton(enabled = enabled, onClick = { confirmPoll = null }) { Text(s(R.string.common_cancel)) } })
}

private data class MinuteAction(val title: String = "", val assigneeUid: String? = null, val due: String = "") : Serializable
private data class MinutesDraft(val topics: String = "", val issues: String = "", val decisions: String = "", val actions: List<MinuteAction> = emptyList()) : Serializable

@Composable
private fun MeetingCard(vm: ProjectViewModel, state: ProjectState, w: Workspace, manager: Boolean, meeting: P1Record) {
    val dates = userDateFormatter(); val uri = LocalUriHandler.current
    val enabled = !state.busy && !state.aiBusy
    val published = state.p1.minutes.firstOrNull { it.id == meeting.id }
    var edit by rememberSaveable(meeting.id) { mutableStateOf(false) }
    var link by rememberSaveable(meeting.id) { mutableStateOf(meeting.text("meetUrl")) }
    var purpose by rememberSaveable(meeting.id) { mutableStateOf(meeting.text("purpose")) }
    var source by rememberSaveable(meeting.id) { mutableStateOf("") }
    var consent by rememberSaveable(meeting.id) { mutableStateOf(false) }
    var confirm by rememberSaveable(meeting.id) { mutableStateOf(false) }
    var draft by rememberSaveable(meeting.id) { mutableStateOf(MinutesDraft()) }
    var editVersion by rememberSaveable(meeting.id) { mutableIntStateOf(0) }
    var linkVersion by rememberSaveable(meeting.id) { mutableIntStateOf(meeting.version()) }
    var openFailed by remember { mutableStateOf(false) }
    P1Section(meeting.text("title")) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(UniFlowIcons.Clock, null, Modifier.size(17.dp))
            Text("${dates.dateTime(meeting.number("startAt").toLong())} – ${dates.dateTime(meeting.number("endAt").toLong())}",
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (meeting.text("purpose").isNotBlank()) {
            Text(s(R.string.p1_meeting_purpose), style = MaterialTheme.typography.labelLarge)
            Text(meeting.text("purpose"), style = MaterialTheme.typography.bodyMedium)
        }
        if (validUrl(meeting.text("meetUrl"), true)) OutlinedButton(onClick = { openFailed = runCatching { uri.openUri(meeting.text("meetUrl")) }.isFailure }) { Text(s(R.string.p1_open_meet)) }
        if (openFailed) Text(s(R.string.p1_open_failed), color = MaterialTheme.colorScheme.error)
        published?.let { minutes ->
            Text(s(R.string.p1_published_minutes), style = MaterialTheme.typography.titleSmall)
            listOf("topics" to R.string.p1_topics, "openIssues" to R.string.p1_open_issues, "decisions" to R.string.p1_decisions).forEach { (key, label) ->
                Text(s(label), style = MaterialTheme.typography.labelLarge)
                Text(minutes.strings(key).joinToString("\n") { "• $it" }.ifEmpty { s(R.string.p1_not_specified) }, style = MaterialTheme.typography.bodySmall)
            }
            minutes.rows("actionItems").forEach { action ->
                val name = w.members.firstOrNull { it.uid == action["assigneeUid"] }?.email ?: s(R.string.p1_not_specified)
                Text("• ${action["title"]} · $name · ${dates.dateTime((action["dueAt"] as? Number)?.toLong()).ifBlank { s(R.string.p1_not_specified) }}", style = MaterialTheme.typography.bodySmall)
            }
        }
        if (manager) {
            TextButton(enabled = enabled, onClick = {
                edit = !edit
                if (edit) {
                    link = meeting.text("meetUrl"); purpose = meeting.text("purpose"); linkVersion = meeting.version(); editVersion = published?.version() ?: 0
                    draft = MinutesDraft(published?.strings("topics").orEmpty().joinToString("\n"), published?.strings("openIssues").orEmpty().joinToString("\n"),
                        published?.strings("decisions").orEmpty().joinToString("\n"), published?.rows("actionItems").orEmpty().map { MinuteAction(it["title"] as? String ?: "", it["assigneeUid"] as? String, ProjectInput.deadlineText((it["dueAt"] as? Number)?.toLong())) })
                }
            }) { Text(s(if (edit) R.string.common_close else R.string.p1_edit_minutes)) }
            if (edit) {
                P1Field(s(R.string.p1_meeting_purpose), purpose, { purpose = it }, enabled, true, 600, true)
                P1Field(s(R.string.p1_meet_link), link, { link = it }, enabled, link.isBlank() || validUrl(link, true), 2048)
                OutlinedButton(enabled = enabled && linkVersion == meeting.version() && (link.isBlank() || validUrl(link, true)), onClick = {
                    vm.submit("updateMeetLink", w.project.id, mapOf("meetingId" to meeting.id, "version" to linkVersion, "meetUrl" to link, "purpose" to purpose)) { linkVersion += 1 }
                }) { Text(s(R.string.p1_save_meeting_details)) }
                if (linkVersion != meeting.version() || editVersion != (published?.version() ?: 0)) Text(s(R.string.message_write_stale), color = MaterialTheme.colorScheme.error)
                P1Field(s(R.string.p1_transcript), source, { source = it }, enabled, hasContent(source), 30000, true)
                P1Consent(consent, enabled) { consent = it }
                OutlinedButton(onClick = { vm.generateDraft("minutes", source, consent, meeting.id) }, enabled = enabled && consent && hasContent(source)) { Text(s(R.string.p1_generate)) }
                AiFeedback(state, "minutes", meeting.id) { ai ->
                    draft = MinutesDraft(ai.fields["topics"].orEmpty().joinToString("\n") { it.first }, ai.fields["openIssues"].orEmpty().joinToString("\n") { it.first },
                        ai.fields["decisions"].orEmpty().joinToString("\n") { it.first }, ai.fields["actionItems"].orEmpty().map { MinuteAction(it.first) }); vm.clearDraft()
                }
                P1Field(s(R.string.p1_topics), draft.topics, { draft = draft.copy(topics = it) }, enabled, validLines(draft.topics), 6000, true)
                P1Field(s(R.string.p1_open_issues), draft.issues, { draft = draft.copy(issues = it) }, enabled, validLines(draft.issues), 6000, true)
                P1Field(s(R.string.p1_decisions), draft.decisions, { draft = draft.copy(decisions = it) }, enabled, validLines(draft.decisions), 6000, true)
                draft.actions.forEachIndexed { index, action ->
                    fun change(a: MinuteAction) { draft = draft.copy(actions = draft.actions.mapIndexed { i, old -> if (i == index) a else old }) }
                    P1Field(s(R.string.p1_action_item), action.title, { change(action.copy(title = it)) }, enabled, ProjectInput.titleError(action.title) == null)
                    P1Choice(s(R.string.editor_assign), action.assigneeUid, listOf(null to s(R.string.p1_not_specified)) + w.members.map { it.uid to it.email.ifBlank { it.uid } }, enabled) { change(action.copy(assigneeUid = it)) }
                    DeadlineField(action.due, { change(action.copy(due = it)) }, enabled)
                    TextButton(enabled = enabled, onClick = { draft = draft.copy(actions = draft.actions.filterIndexed { i, _ -> i != index }) }) { Text(s(R.string.common_delete)) }
                }
                TextButton(enabled = enabled && draft.actions.size < 30, onClick = { draft = draft.copy(actions = draft.actions + MinuteAction()) }) { Text(s(R.string.p1_add_action)) }
                Text(s(R.string.p1_publish_hint), style = MaterialTheme.typography.bodySmall)
                val valid = validLines(draft.topics) && validLines(draft.issues) && validLines(draft.decisions) &&
                    (draft.topics.isNotBlank() || draft.issues.isNotBlank() || draft.decisions.isNotBlank() || draft.actions.isNotEmpty()) && draft.actions.all {
                        ProjectInput.titleError(it.title) == null && ProjectInput.deadlineError(it.due) == null && (it.assigneeUid == null || w.members.any { m -> m.uid == it.assigneeUid })
                    } && editVersion == (published?.version() ?: 0)
                Button(enabled = enabled && valid, onClick = { confirm = true }) { Text(s(R.string.p1_publish)) }
            }
        }
    }
    if (confirm) AlertDialog(onDismissRequest = { if (!state.busy) confirm = false }, title = { Text(s(R.string.p1_publish)) }, text = { Text(s(R.string.p1_publish_hint)) },
        confirmButton = { TextButton(enabled = enabled, onClick = { vm.submit("publishMinutes", w.project.id, mapOf("meetingId" to meeting.id, "version" to editVersion, "confirmed" to true,
            "minutes" to mapOf("topics" to inputLines(draft.topics), "openIssues" to inputLines(draft.issues), "decisions" to inputLines(draft.decisions),
                "actionItems" to draft.actions.map { mapOf("title" to it.title, "assigneeUid" to it.assigneeUid, "dueAt" to parsedDate(it.due)) }))) { edit = false; confirm = false; source = "" } }) { Text(s(R.string.common_confirm)) } },
        dismissButton = { TextButton(enabled = enabled, onClick = { confirm = false }) { Text(s(R.string.common_cancel)) } })
}


@Composable
private fun MeetingOptions(title: String, content: @Composable ColumnScope.() -> Unit) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    GlassCard(Modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth().heightIn(min = 40.dp).clickable { expanded = !expanded },
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            Icon(UniFlowIcons.Calendar, null, Modifier.size(18.dp))
            Text(title, Modifier.weight(1f), style = MaterialTheme.typography.titleSmall)
            Icon(if (expanded) UniFlowIcons.Close else UniFlowIcons.ChevronDown, null, Modifier.size(17.dp))
        }
        if (expanded) content()
    }
}

@Composable
private fun MeetingSwitch(label: String, checked: Boolean, enabled: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label, Modifier.weight(1f), style = MaterialTheme.typography.bodySmall)
        Switch(checked, onChange, enabled = enabled)
    }
}
