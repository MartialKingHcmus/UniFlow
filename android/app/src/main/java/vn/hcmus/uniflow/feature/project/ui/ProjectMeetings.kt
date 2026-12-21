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
import vn.hcmus.uniflow.BuildConfig
import vn.hcmus.uniflow.R
import vn.hcmus.uniflow.core.settings.userDateFormatter
import vn.hcmus.uniflow.feature.project.domain.*
import java.io.Serializable

@Composable
internal fun MeetingsPanel(vm: ProjectViewModel, state: ProjectState, w: Workspace, manager: Boolean) {
    val dates = userDateFormatter()
    val enabled = !state.busy && !state.aiBusy && !state.p1Loading && state.p1Error == null
    var showAvailability by rememberSaveable(w.project.id) { mutableStateOf(false) }
    var showCreate by rememberSaveable(w.project.id) { mutableStateOf(false) }
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var confirmPoll by rememberSaveable(w.project.id) { mutableStateOf<String?>(null) }
    var confirmOption by rememberSaveable { mutableIntStateOf(0) }
    var meetUrl by rememberSaveable { mutableStateOf("") }
    val timeZone = java.util.TimeZone.getDefault().id
    val context = LocalContext.current
    val reminderMinutes = LocalUserSettings.current.meetingReminderMinutes
    LaunchedEffect(state.p1.meetings, reminderMinutes) {
        now = System.currentTimeMillis()
        if (reminderMinutes != null && !state.p1Loading) MeetingReminders.refresh(context)
    }
    LaunchedEffect(Unit) {
        while (true) {
            kotlinx.coroutines.delay(60_000)
            now = System.currentTimeMillis()
        }
    }

    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        if (manager) FilledTonalButton(onClick = { showCreate = !showCreate; showAvailability = false },
            modifier = Modifier.weight(1f), enabled = enabled, contentPadding = ProjectButtonPadding) {
            Icon(UniFlowIcons.Plus, null, Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text(s(R.string.project_meeting_create))
        }
        OutlinedButton(onClick = { showAvailability = !showAvailability; showCreate = false },
            modifier = Modifier.weight(1f), contentPadding = ProjectButtonPadding) {
            Text(s(R.string.p1_availability))
        }
    }
    if (showCreate && manager) CreateMeetingPanel(vm, state, w, enabled, timeZone) { showCreate = false }
    if (showAvailability) MeetingAvailabilityPanel(vm, state, w, enabled, now, timeZone)
    MeetingOptions(s(R.string.project_meeting_calendar), initiallyExpanded = true) {
        ProjectMeetingCalendar(state.p1.meetings)
    }
    val sorted = state.p1.meetings.sortedBy { it.number("startAt") }
    val (upcoming, past) = sorted.partition { it.number("endAt") > now }
    MeetingOptions(s(R.string.project_meetings_upcoming, upcoming.size), initiallyExpanded = true) {
        if (upcoming.isEmpty()) Text(s(R.string.project_no_next_meeting), style = MaterialTheme.typography.bodySmall)
        upcoming.forEach { meeting -> key(meeting.id) { MeetingCard(vm, state, w, manager, meeting, now, timeZone) } }
    }
    MeetingOptions(s(R.string.project_meetings_saved, past.size)) {
        if (past.isEmpty()) Text(s(R.string.project_meetings_no_past), style = MaterialTheme.typography.bodySmall)
        past.asReversed().forEach { meeting -> key(meeting.id) { MeetingCard(vm, state, w, manager, meeting, now, timeZone) } }
    }
    val polls = state.p1.polls.filter { it.text("status") == "OPEN" }
    if (polls.isNotEmpty()) MeetingOptions(s(R.string.project_meeting_polls, polls.size)) {
        polls.forEach { poll ->
            P1Section(poll.text("title")) {
                if (poll.text("purpose").isNotBlank()) Text(poll.text("purpose"), style = MaterialTheme.typography.bodySmall)
                val votes = poll.rows("_votes").filter { v -> w.members.any { it.uid == v["uid"] } }
                val mine = (votes.firstOrNull { it["uid"] == vm.uid }?.get("choices") as? List<*>)?.mapNotNull { (it as? Number)?.toInt() }.orEmpty()
                poll.rows("options").forEachIndexed { index, option ->
                    val a = (option["startAt"] as? Number)?.toLong() ?: 0
                    val b = (option["endAt"] as? Number)?.toLong() ?: 0
                    val count = votes.count { ((it["choices"] as? List<*>)?.mapNotNull { n -> (n as? Number)?.toInt() }).orEmpty().contains(index) }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(index in mine, { checked -> vm.submit("votePoll", w.project.id, mapOf("pollId" to poll.id,
                            "choices" to if (checked) mine + index else mine - index)) }, enabled = enabled && a > now)
                        Column(Modifier.weight(1f)) {
                            Text("${dates.dateTime(a)} – ${dates.dateTime(b)}", style = MaterialTheme.typography.bodySmall)
                            Text(s(R.string.p1_votes, count), style = MaterialTheme.typography.labelSmall)
                        }
                    }
                    if (a > now) MeetingConflict(w, state.p1, a, b)
                    if (manager) TextButton(enabled = enabled && a > now, onClick = {
                        confirmPoll = poll.id; confirmOption = index; meetUrl = ""
                    }) { Text(s(R.string.p1_confirm_meeting)) }
                }
            }
        }
    }

    val selected = polls.firstOrNull { it.id == confirmPoll }
    if (selected != null) {
        val option = selected.rows("options").getOrNull(confirmOption)
        val a = (option?.get("startAt") as? Number)?.toLong()
        val b = (option?.get("endAt") as? Number)?.toLong()
        val valid = enabled && a != null && b != null && a > now && (meetUrl.isBlank() || validUrl(meetUrl, true))
        fun confirm(auto: Boolean) {
            vm.submit("confirmMeeting", w.project.id, mapOf("pollId" to selected.id, "version" to selected.version(),
                "optionIndex" to confirmOption, "meetUrl" to meetUrl, "autoSchedule" to auto, "timeZone" to timeZone)) { confirmPoll = null }
        }
        AlertDialog(onDismissRequest = { if (!state.busy) confirmPoll = null }, title = { Text(s(R.string.p1_confirm_meeting)) },
            text = {
                Column {
                    Text(s(R.string.p1_confirm_meeting_hint))
                    if (a != null && b != null) MeetingConflict(w, state.p1, a, b)
                    P1Field(s(R.string.p1_meet_link), meetUrl, { meetUrl = it }, enabled, meetUrl.isBlank() || validUrl(meetUrl, true), 2048)
                    TextButton(enabled = valid, onClick = { confirm(true) }) { Text(s(R.string.project_meeting_find_time)) }
                }
            }, confirmButton = { TextButton(enabled = valid, onClick = { confirm(false) }) { Text(s(R.string.common_confirm)) } },
            dismissButton = { TextButton(enabled = enabled, onClick = { confirmPoll = null }) { Text(s(R.string.common_cancel)) } })
    }
}

@Composable
private fun CreateMeetingPanel(vm: ProjectViewModel, state: ProjectState, w: Workspace, enabled: Boolean,
    timeZone: String, close: () -> Unit) {
    val dates = userDateFormatter()
    var title by rememberSaveable(w.project.id) { mutableStateOf("") }
    var purpose by rememberSaveable(w.project.id) { mutableStateOf("") }
    var from by rememberSaveable(w.project.id) { mutableStateOf("") }
    var to by rememberSaveable(w.project.id) { mutableStateOf("") }
    var url by rememberSaveable(w.project.id) { mutableStateOf("") }
    var options by rememberSaveable(w.project.id) { mutableStateOf(arrayListOf<String>()) }
    val start = parsedDate(from)
    val end = parsedDate(to)
    val validRange = start != null && end != null && start > System.currentTimeMillis() && end - start in 1..43_200_000L
    val validTitle = ProjectInput.titleError(title) == null
    val validLink = url.isBlank() || validUrl(url, true)
    fun create(auto: Boolean) {
        vm.submit("createMeeting", w.project.id, mapOf("title" to title, "purpose" to purpose, "startAt" to start, "endAt" to end,
            "meetUrl" to url, "autoSchedule" to auto, "timeZone" to timeZone)) { close() }
    }

    P1Section(s(R.string.project_meeting_create)) {
        P1Field(s(R.string.p1_poll_title), title, { title = it }, enabled, validTitle)
        P1Field(s(R.string.p1_meeting_purpose), purpose, { purpose = it }, enabled, true, 600, true)
        Text(s(R.string.p1_start)); DeadlineField(from, { from = it }, enabled)
        Text(s(R.string.p1_end)); DeadlineField(to, { to = it }, enabled)
        if (from.isNotBlank() && to.isNotBlank() && !validRange) Text(s(R.string.p1_interval_invalid), color = MaterialTheme.colorScheme.error)
        if (validRange) MeetingConflict(w, state.p1, start!!, end!!)
        P1Field(s(R.string.p1_meet_link), url, { url = it }, enabled, validLink, 2048)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            FilledTonalButton(onClick = { create(false) }, enabled = enabled && validRange && validTitle && validLink,
                modifier = Modifier.weight(1f), contentPadding = ProjectButtonPadding) { Text(s(R.string.editor_save)) }
            OutlinedButton(onClick = { create(true) }, enabled = enabled && validRange && validTitle && validLink,
                modifier = Modifier.weight(1f), contentPadding = ProjectButtonPadding) { Text(s(R.string.project_meeting_find_time)) }
        }
        MeetingOptions(s(R.string.p1_new_poll)) {
            Text(s(R.string.p1_poll_hint), style = MaterialTheme.typography.bodySmall)
            TextButton(enabled = enabled && validRange && options.size < 10 && "$start:$end" !in options,
                onClick = { options = ArrayList(options + "$start:$end") }) { Text(s(R.string.p1_add_range)) }
            options.forEach { key ->
                val a = key.substringBefore(':').toLong()
                val b = key.substringAfter(':').toLong()
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("${dates.dateTime(a)} – ${dates.dateTime(b)}", Modifier.weight(1f), style = MaterialTheme.typography.bodySmall)
                    TextButton(enabled = enabled, onClick = { options = ArrayList(options - key) }) { Text(s(R.string.common_delete)) }
                }
            }
            FilledTonalButton(contentPadding = ProjectButtonPadding, enabled = enabled && validTitle && options.isNotEmpty() &&
                options.all { it.substringBefore(':').toLong() > System.currentTimeMillis() }, onClick = {
                vm.submit("savePoll", w.project.id, mapOf("version" to 0, "title" to title, "purpose" to purpose, "options" to options.map { key ->
                    mapOf("startAt" to key.substringBefore(':').toLong(), "endAt" to key.substringAfter(':').toLong())
                })) { close() }
            }) { Text(s(R.string.p1_create_poll)) }
        }
    }
}

@Composable
private fun MeetingConflict(w: Workspace, p1: P1Workspace, from: Long, to: Long, meetingId: String? = null) {
    val (busy, overlap) = remember(w.members, p1, from, to, meetingId) { w.meetingConflicts(p1, from, to, meetingId) }
    if (busy.isNotEmpty()) Text(s(R.string.project_meeting_members_busy, busy.joinToString { it.email.ifBlank { it.uid } }),
        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
    if (overlap) Text(s(R.string.project_meeting_overlap), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
}

private data class MinuteAction(val title: String = "", val assigneeUid: String? = null, val due: String = "") : Serializable
private data class MinutesDraft(val topics: String = "", val issues: String = "", val decisions: String = "", val actions: List<MinuteAction> = emptyList()) : Serializable

@Composable
private fun MeetingCard(vm: ProjectViewModel, state: ProjectState, w: Workspace, manager: Boolean, meeting: P1Record, now: Long, timeZone: String) {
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
    var liveMeeting by remember(w.project.id, meeting.id) { mutableStateOf(false) }
    if (liveMeeting) ProjectLiveMeeting(
        title = meeting.text("title"),
        load = { vm.meetingAccess(w.project.id, meeting.id) },
        close = { liveMeeting = false }
    )
    P1Section(meeting.text("title")) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(UniFlowIcons.Clock, null, Modifier.size(17.dp))
            Text("${dates.dateTime(meeting.number("startAt").toLong())} – ${dates.dateTime(meeting.number("endAt").toLong())}",
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        val start = meeting.number("startAt").toLong()
        val end = meeting.number("endAt").toLong()
        if (start > now) {
            MeetingConflict(w, state.p1, start, end, meeting.id)
            val (busy, overlap) = remember(w.members, state.p1, start, end, meeting.id) {
                w.meetingConflicts(state.p1, start, end, meeting.id)
            }
            if (manager && (busy.isNotEmpty() || overlap)) {
                TextButton(enabled = enabled && !state.p1Loading && state.p1Error == null, onClick = {
                    vm.submit("rescheduleMeeting", w.project.id, mapOf("version" to meeting.version(),
                        "meetingId" to meeting.id, "timeZone" to timeZone))
                }) { Text(s(R.string.project_meeting_reschedule)) }
            }
        }
        if (meeting.text("purpose").isNotBlank()) {
            Text(s(R.string.p1_meeting_purpose), style = MaterialTheme.typography.labelLarge)
            Text(meeting.text("purpose"), style = MaterialTheme.typography.bodyMedium)
        }
        if (BuildConfig.ENABLE_LIVEKIT_MEETINGS && now >= start - 10 * 60_000L && now < end) {
            FilledTonalButton(onClick = { liveMeeting = true }, enabled = enabled) {
                Text(s(R.string.live_meeting_join))
            }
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
internal fun MeetingOptions(title: String, initiallyExpanded: Boolean = false, content: @Composable ColumnScope.() -> Unit) {
    var expanded by rememberSaveable { mutableStateOf(initiallyExpanded) }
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
internal fun MeetingSwitch(label: String, checked: Boolean, enabled: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label, Modifier.weight(1f), style = MaterialTheme.typography.bodySmall)
        Switch(checked, onChange, enabled = enabled)
    }
}
