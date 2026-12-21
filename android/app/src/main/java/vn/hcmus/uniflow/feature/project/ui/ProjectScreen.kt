package vn.hcmus.uniflow.feature.project.ui

import android.content.Intent
import android.widget.Toast
import androidx.compose.ui.platform.LocalResources
import vn.hcmus.uniflow.feature.project.widget.WidgetTaskTarget
import androidx.activity.compose.BackHandler
import vn.hcmus.uniflow.core.designsystem.AppRefresh
import androidx.activity.compose.LocalActivity
import kotlinx.coroutines.launch
import vn.hcmus.uniflow.core.firebase.FirebaseServices
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.clickable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.tween
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import kotlinx.coroutines.delay
import vn.hcmus.uniflow.feature.project.domain.*
import vn.hcmus.uniflow.core.designsystem.UniFlowIcons
import vn.hcmus.uniflow.core.designsystem.DialogSystemBars
import java.util.UUID
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import vn.hcmus.uniflow.R
import vn.hcmus.uniflow.core.settings.*
import vn.hcmus.uniflow.core.designsystem.frostedAppearance
import vn.hcmus.uniflow.core.designsystem.AppSpacing
import vn.hcmus.uniflow.core.designsystem.AppPageTitle
import vn.hcmus.uniflow.core.designsystem.motionMillis
import vn.hcmus.uniflow.core.designsystem.UserAvatarButton

private data class Confirmation(val title: String, val action: String, val payload: Map<String, Any?>, val description: String? = null)

internal fun projectCourseLabel(project: Project, state: ProjectState): String? =
    project.courseName.ifBlank { state.courses.firstOrNull { it.courseId == project.courseId }?.name.orEmpty() }
        .ifBlank { project.linkedCourseName }
        .ifBlank { null }

@Composable
fun ProjectScreen(vm: ProjectViewModel, openSettings: () -> Unit = {},
    widgetTask: WidgetTaskTarget? = null, widgetTaskHandled: (WidgetTaskTarget) -> Unit = {},
    projectInvite: String? = null, projectInviteHandled: (String) -> Unit = {}) {
    ProjectContent(vm, openSettings, widgetTask, widgetTaskHandled, projectInvite, projectInviteHandled)
}

@Composable
@OptIn(ExperimentalLayoutApi::class)
private fun ProjectContent(vm: ProjectViewModel, openSettings: () -> Unit,
    widgetTask: WidgetTaskTarget?, widgetTaskHandled: (WidgetTaskTarget) -> Unit,
    projectInvite: String?, projectInviteHandled: (String) -> Unit) {
    val strings = LocalResources.current
    val layout = LocalUserSettings.current
    val dates = userDateFormatter()
    val dateText: (Long?) -> String = dates::dateTime
    val state by vm.state.collectAsState()
    var editor by rememberSaveable { mutableStateOf<String?>(null) }
    var inviteCode by rememberSaveable { mutableStateOf("") }
    LaunchedEffect(projectInvite) {
        if (projectInvite != null) {
            inviteCode = projectInvite
            editor = "join"
            projectInviteHandled(projectInvite)
        }
    }
    var task by rememberSaveable { mutableStateOf<ProjectTask?>(null) }
    var milestone by rememberSaveable { mutableStateOf<Milestone?>(null) }
    var confirmation by remember { mutableStateOf<Confirmation?>(null) }
    var tab by rememberSaveable(state.selected) { mutableStateOf("overview") }
    var projectQuery by rememberSaveable { mutableStateOf("") }
    var searchingProjects by rememberSaveable { mutableStateOf(false) }
    var projectSearchRequest by remember { mutableIntStateOf(0) }
    var taskQuery by rememberSaveable(state.selected) { mutableStateOf("") }
    var taskSearch by rememberSaveable(state.selected) { mutableStateOf(false) }
    var taskSearchRequest by remember(state.selected) { mutableIntStateOf(0) }
    var onlyMine by rememberSaveable(state.selected) { mutableStateOf(false) }
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) { while (true) { delay(30_000); now = System.currentTimeMillis() } }
    BackHandler(state.selected != null && !state.busy) { vm.select(null) }
    LaunchedEffect(editor) { if (editor != null) vm.clearError() }
    LaunchedEffect(state.notice, state.busy) {
        if (state.notice != null && !state.busy) {
            delay(3500); vm.clearNotice()
        }
    }
    val activeTab = if (tab == "planning") "milestones" else tab
    val workspace = state.workspace
    val context = LocalContext.current
    val matchingTask = widgetTask?.takeIf { it.projectId == workspace?.project?.id }?.let { target ->
        workspace?.tasks?.firstOrNull { it.id == target.taskId }
    }
    LaunchedEffect(widgetTask, state.selected, state.loading, state.error, state.busy, matchingTask?.id) {
        val target = widgetTask ?: return@LaunchedEffect
        when {
            target.uid != vm.uid -> widgetTaskHandled(target)
            state.busy -> Unit
            state.selected != target.projectId -> {
                editor = null
                confirmation = null
                vm.select(target.projectId)
            }
            matchingTask != null -> {
                tab = "board"
                task = matchingTask
                confirmation = null
                editor = "detail"
                widgetTaskHandled(target)
            }
            !state.loading -> {
                if (state.error == null) {
                    delay(1500)
                    Toast.makeText(context, R.string.message_item_missing, Toast.LENGTH_SHORT).show()
                }
                widgetTaskHandled(target)
            }
        }
    }
    val role = workspace?.members?.firstOrNull { it.uid == vm.uid }?.role
    val manager = role in listOf("OWNER", "LEADER")
    LaunchedEffect(role, workspace?.requests, workspace?.history?.firstOrNull()?.id, layout.notifyProjectJoinRequests, layout.notifyOwnedTaskChanges) {
        if (role == "OWNER" && (layout.notifyProjectJoinRequests || layout.notifyOwnedTaskChanges)) {
            vn.hcmus.uniflow.feature.project.notifications.OwnerProjectNotifications.refresh(context, vm.uid)
        }
    }
    val pid = state.selected.orEmpty()
    var projectFormRevision by rememberSaveable(pid) { mutableIntStateOf(0) }
    var savedProjectVersion by rememberSaveable(pid) { mutableIntStateOf(0) }
    LaunchedEffect(workspace?.project?.version, savedProjectVersion) {
        if (savedProjectVersion > 0 && (workspace?.project?.version ?: 0) >= savedProjectVersion) {
            projectFormRevision++
            savedProjectVersion = 0
        }
    }
    fun showTask(item: ProjectTask) {
        tab = "board"
        taskQuery = ""
        onlyMine = false
        task = item
        editor = "detail"
    }
    fun showMilestone(item: Milestone) {
        tab = "milestones"
        milestone = item
        editor = "milestoneDetail"
    }
    val sectionState = key(vm.uid, state.selected) { rememberSaveableStateHolder() }

    val dark = MaterialTheme.colorScheme.background.luminance() < 0.3f
    AppRefresh(state.loading, vm::retryReads, enabled = editor == null && confirmation == null && !state.busy && !state.aiBusy) {
    Column(Modifier.fillMaxSize().padding(horizontal = AppSpacing.content), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        if (state.selected == null) {
            Row(
                Modifier.fillMaxWidth().heightIn(min = AppSpacing.tabHeight)
                    .animateContentSize(animationSpec = tween(motionMillis(180))),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (searchingProjects) {
                    ProjectSearchField(
                        projectQuery, { projectQuery = it }, R.string.project_search, projectSearchRequest,
                        close = { projectQuery = ""; searchingProjects = false; projectSearchRequest = 0 },
                        modifier = Modifier.weight(1f).testTag("project-search-field")
                    )
                } else {
                    AppPageTitle(strings.getString(R.string.project_title), Modifier.weight(1f))
                    IconButton(onClick = { searchingProjects = true; projectSearchRequest++ },
                        modifier = Modifier.testTag("project-search-toggle")) {
                        Icon(UniFlowIcons.Search, strings.getString(R.string.project_search), Modifier.size(20.dp))
                    }
                }
                UserAvatarButton(openSettings, modifier = Modifier.size(36.dp))
            }
            if (state.projects.isNotEmpty()) Text(strings.getString(R.string.project_summary, state.projects.size, state.projects.count { it.ownerUid == vm.uid }),
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        } else {
            Column(Modifier.fillMaxWidth()) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { vm.select(null) }, enabled = !state.busy, modifier = Modifier.size(40.dp)) {
                        Icon(UniFlowIcons.Back, strings.getString(R.string.project_all), Modifier.size(20.dp))
                    }
                    workspace?.project?.let { project ->
                        ProjectBadge(project.icon, project.iconColor, Modifier.size(30.dp))
                        Spacer(Modifier.width(6.dp))
                    }
                    Text(workspace?.project?.title ?: strings.getString(R.string.project_title), Modifier.weight(1f),
                        style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    if (frostedAppearance) UserAvatarButton(openSettings, modifier = Modifier.size(36.dp))
                }
                if (workspace != null && !state.loading) {
                    ProjectWorkspaceTabs(activeTab, role != null) { tab = it; taskSearchRequest = 0 }
                }
            }
        }
        if (state.busy) LinearProgressIndicator(Modifier.fillMaxWidth())
        state.notice?.let { message ->
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(horizontal = 12.dp, vertical = 4.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(strings.getString(message), Modifier.weight(1f), style = MaterialTheme.typography.bodySmall)
                        IconButton(onClick = vm::clearNotice) { Icon(UniFlowIcons.Close, strings.getString(R.string.common_close), Modifier.size(18.dp)) }
                    }
                }
            }
        }
        if (editor == null && confirmation == null) state.error?.let { error ->
            Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)) {
                Row(Modifier.padding(start = 12.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(strings.getString(error), Modifier.weight(1f), style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onErrorContainer)
                    if (state.workspace == null) TextButton(onClick = vm::retryReads, enabled = !state.busy) { Text(strings.getString(R.string.project_reload)) }
                    IconButton(onClick = vm::clearError) { Icon(UniFlowIcons.Close, strings.getString(R.string.common_close), Modifier.size(18.dp)) }
                }
            }
        }
        if (state.loading) {
            CircularProgressIndicator()
            Text(strings.getString(R.string.project_loading))
        } else if (state.selected == null) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(shape = RoundedCornerShape(50), onClick = { editor = "newProject" }, enabled = !state.busy, modifier = Modifier.weight(1f), contentPadding = ProjectButtonPadding) {
                    Icon(UniFlowIcons.Plus, null, Modifier.size(18.dp)); Spacer(Modifier.width(6.dp)); Text(strings.getString(R.string.project_create))
                }
                OutlinedButton(shape = RoundedCornerShape(50), onClick = { editor = "join" }, enabled = !state.busy, modifier = Modifier.weight(1f), contentPadding = ProjectButtonPadding) { Text(strings.getString(R.string.project_join)) }
            }
            FilledTonalButton(onClick = { editor = "newProjectAi" }, enabled = !state.busy,
                contentPadding = ProjectButtonPadding, modifier = Modifier.fillMaxWidth()) {
                Icon(UniFlowIcons.Motion, null, Modifier.size(17.dp))
                Spacer(Modifier.width(6.dp))
                Text(strings.getString(R.string.project_create_ai))
            }
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(layout.gap)) {
                if (state.projects.isEmpty()) ProjectEmptyState()
                else ProjectList(state, vm.uid, projectQuery, dateText) { id ->
                    projectSearchRequest = 0
                    vm.select(id)
                }
                Text(strings.getString(R.string.project_member_only), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(AppSpacing.medium))
            }
        } else if (workspace != null) {
            Box(Modifier.weight(1f).fillMaxWidth()) {
                sectionState.SaveableStateProvider(activeTab) {
                    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(if (activeTab == "board") 3.dp else 10.dp)) {
                when (activeTab) {
                    "delivery" -> DeliveryPanel(vm, state, workspace, manager)
                    "meetings", "insights" -> {
                        if (state.p1Loading) CircularProgressIndicator()
                        else if (state.p1Error != null) {
                            Text(strings.getString(state.p1Error!!), color = MaterialTheme.colorScheme.error)
                            TextButton(onClick = vm::retryReads, enabled = !state.busy) { Text(strings.getString(R.string.project_reload)) }
                        } else when (activeTab) {
                            "meetings" -> MeetingsPanel(vm, state, workspace, manager)
                            "insights" -> InsightsPanel(vm, state, workspace, now, ::showTask, ::showMilestone)
                        }
                    }
                    "overview" -> {
                        val summary = progress(workspace.tasks, now)
                        ProjectProgressCard(summary, workspace.tasks, Modifier.clickable { tab = "insights" })
                        val files by projectFilesViewModel(vm.uid, workspace.project.id).state.collectAsState()
                        ProjectOverview(
                            workspace, state, files, now, dateText,
                            openSection = { tab = it },
                            openTask = { task = it; editor = "detail" },
                            commitLoader = if (vn.hcmus.uniflow.BuildConfig.USE_SUPABASE_PROJECT_BACKEND) ({ start, end ->
                                vm.githubCommand("readWeeklyCommits", pid, mapOf("start" to start, "end" to end))
                            }) else null
                        )
                        GlassCard(Modifier.fillMaxWidth().clickable { tab = "members" }) {
                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Text(strings.getString(R.string.project_members), style = MaterialTheme.typography.titleMedium)
                                    Text(strings.getString(R.string.project_member_count, workspace.members.size), style = MaterialTheme.typography.bodySmall)
                                }
                                Icon(UniFlowIcons.Arrow, null, Modifier.size(18.dp))
                            }
                            workspace.members.take(4).forEach { member ->
                                Text(member.email.ifBlank { member.uid }, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                        GlassCard(Modifier.fillMaxWidth()) {
                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                Text(strings.getString(R.string.project_details), Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                                if (manager) TextButton(onClick = { tab = "settings" }, contentPadding = ProjectButtonPadding) {
                                    Text(strings.getString(R.string.common_edit))
                                }
                            }
                            Text(workspace.project.description.ifBlank { strings.getString(R.string.project_description_hint) }, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(strings.getString(R.string.project_deadline_label, dateText(workspace.project.deadlineAt).ifBlank { strings.getString(R.string.project_no_deadline) }), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            projectCourseLabel(workspace.project, state)?.let { Text(strings.getString(R.string.project_course_label, it)) }
                            if (workspace.project.template != ProjectTemplate.STANDARD) ProjectTemplateInfo(workspace.project.template, locked = false)
                        }
                        if (summary.overdue > 0) Text(strings.getString(R.string.project_overdue_warning, summary.overdue), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error)
                        if (manager) {
                            Button(shape = RoundedCornerShape(8.dp), onClick = { task = ProjectTask(id = UUID.randomUUID().toString(), version = 0); editor = "task" }, enabled = !state.busy) { Text(strings.getString(R.string.project_add_assign)) }
                        }
                    }
                    "members" -> {
                        ProjectMemberSlots(workspace, role, state.busy,
                            save = { slot ->
                                vm.submit("saveMemberSlot", pid, mapOf("version" to workspace.project.version,
                                    "slotId" to slot.id.ifBlank { null }, "name" to slot.name, "role" to slot.role))
                            },
                            swap = { first, second ->
                                vm.submit("swapMemberSlots", pid, mapOf("version" to workspace.project.version,
                                    "firstSlotId" to first, "secondSlotId" to second))
                            },
                            claim = { slotId ->
                                vm.submit("claimOwnerSlot", pid, mapOf("version" to workspace.project.version, "slotId" to slotId))
                            }
                        )
                        ProjectOverviewMembers(
                            workspace, role, state.busy,
                            createInvite = {
                                vm.submit("createInvite", pid, mapOf("hours" to 24)) { response ->
                                    val code = response["code"] as? String ?: return@submit
                                    val link = if (vn.hcmus.uniflow.BuildConfig.SUPABASE_URL == "https://qgliufjgjwnldktxftst.supabase.co") {
                                        "https://uniflow-test-c5cb2-invites.web.app/project-invite#$code"
                                    } else "uniflow://project-invite#$code"
                                    val share = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(Intent.EXTRA_TEXT, strings.getString(R.string.project_invite_share, workspace.project.title, link, code))
                                    }
                                    context.startActivity(Intent.createChooser(share, strings.getString(R.string.project_create_invite)))
                                }
                            },
                            changeRole = { member ->
                                confirmation = Confirmation(strings.getString(R.string.project_change_role, member.email), "changeRole",
                                    mapOf("uid" to member.uid, "role" to if (member.role == "LEADER") "MEMBER" else "LEADER"))
                            },
                            removeMember = { member ->
                                confirmation = Confirmation(strings.getString(R.string.project_remove_member_confirm, member.email), "removeMember",
                                    mapOf("uid" to member.uid))
                            },
                            respond = { member, accept -> vm.submit("respondInvite", pid, mapOf("uid" to member.uid, "accept" to accept)) }
                        )
                    }
                    "settings" -> if (role != null) {
                        P1Section(strings.getString(R.string.project_settings)) {
                            if (manager) key(pid, projectFormRevision) {
                                ProjectEditor(state, workspace.project, vm.uid, dismiss = {}, retryCourses = vm::retryCourses,
                                    inline = true, reloadProject = { projectFormRevision++ }) { id, payload ->
                                    vm.submit("updateProject", id, payload) {
                                        savedProjectVersion = workspace.project.version + 1
                                    }
                                }
                            } else {
                                Text(workspace.project.title, style = MaterialTheme.typography.titleMedium)
                                Text(workspace.project.description.ifBlank { strings.getString(R.string.project_description_hint) })
                                Text(strings.getString(R.string.project_deadline_label,
                                    dateText(workspace.project.deadlineAt).ifBlank { strings.getString(R.string.project_no_deadline) }))
                                projectCourseLabel(workspace.project, state)?.let { Text(strings.getString(R.string.project_course_label, it)) }
                                ProjectTemplateInfo(workspace.project.template, locked = true)
                            }
                        }
                        P1Section(strings.getString(R.string.project_github_title)) {
                            ProjectGithubPanel(pid, manager) { action, payload -> vm.githubCommand(action, pid, payload) }
                        }
                        P1Section(strings.getString(R.string.project_discord_title)) {
                            ProjectDiscordPanel(pid, manager) { action, payload -> vm.discordCommand(action, pid, payload) }
                        }
                        if (role == "OWNER") P1Section(strings.getString(R.string.project_danger_zone)) {
                            Text(strings.getString(R.string.project_delete_hint), style = MaterialTheme.typography.bodySmall)
                            OutlinedButton(onClick = { confirmation = Confirmation(strings.getString(R.string.project_delete_confirm),
                                "deleteProject", mapOf("version" to workspace.project.version)) }, enabled = !state.busy) {
                                Text(strings.getString(R.string.project_delete), color = MaterialTheme.colorScheme.error)
                            }
                        }
                        if (role != "OWNER") P1Section(strings.getString(R.string.project_leave)) {
                            Text(strings.getString(R.string.project_leave_hint), style = MaterialTheme.typography.bodySmall)
                            OutlinedButton(enabled = !state.busy, onClick = {
                                confirmation = Confirmation(strings.getString(R.string.project_leave), "leaveProject", mapOf("confirmed" to true))
                            }) { Text(strings.getString(R.string.project_leave), color = MaterialTheme.colorScheme.error) }
                        }
                    }
                    "board" -> {
                        ProjectWorkflowSummary(workspace)
                        FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            ProjectFilter(strings.getString(R.string.project_filter_all), !onlyMine, { onlyMine = false })
                            ProjectFilter(strings.getString(R.string.project_filter_mine), onlyMine, { onlyMine = true })
                            IconButton(onClick = { taskSearch = true; taskSearchRequest++ }, modifier = Modifier.size(36.dp)) {
                                Icon(UniFlowIcons.Search, strings.getString(R.string.project_search_tasks), Modifier.size(20.dp))
                            }
                            if (manager) FilledTonalButton(
                                modifier = Modifier.heightIn(min = 34.dp),
                                onClick = { task = ProjectTask(id = UUID.randomUUID().toString(), version = 0); editor = "task" },
                                enabled = !state.busy, contentPadding = ProjectButtonPadding
                            ) {
                                Icon(UniFlowIcons.Plus, null, Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(strings.getString(R.string.project_add_task))
                            }
                        }
                        if (workspace.tasks.isEmpty()) Text(strings.getString(R.string.project_empty_tasks_hint))
                        if (taskSearch) ProjectSearchField(
                            taskQuery, { taskQuery = it }, R.string.project_search_tasks, taskSearchRequest,
                            close = { taskQuery = ""; taskSearch = false; taskSearchRequest = 0 },
                            modifier = Modifier.fillMaxWidth().testTag("task-search-field")
                        )
                        val query = ProjectInput.searchKey(taskQuery.trim())
                        val filteredTasks = workspace.tasks.filter {
                            (!onlyMine || it.assigneeUid == vm.uid) &&
                                (ProjectInput.searchKey(it.title).contains(query) || ProjectInput.searchKey(it.description).contains(query))
                        }
                        if (filteredTasks.isEmpty() && workspace.tasks.isNotEmpty()) {
                            Text(strings.getString(if (query.isNotEmpty()) R.string.project_search_tasks_empty else R.string.project_empty_mine))
                        }
                        ProjectTaskBoard(filteredTasks, workspace.members, now, dateText, slots = workspace.project.slots, showMatchingStatuses = query.isNotEmpty()) { task = it; editor = "detail" }
                    }
                    "milestones" -> {
                        if (manager) Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            FilledTonalButton(contentPadding = ProjectButtonPadding, modifier = Modifier.weight(1f),
                                onClick = { milestone = Milestone(id = UUID.randomUUID().toString(), version = 0); editor = "milestone" },
                                enabled = !state.busy) { Text(strings.getString(R.string.project_add_milestone)) }
                            OutlinedButton(contentPadding = ProjectButtonPadding, modifier = Modifier.weight(1f),
                                onClick = { vm.clearDraft(); editor = "milestoneAi" }, enabled = !state.busy && !state.aiBusy) {
                                Text(strings.getString(R.string.project_milestone_create_ai))
                            }
                        }
                        if (workspace.milestones.isEmpty()) Text(strings.getString(R.string.project_milestones_empty))
                        workspace.milestones.sortedBy { it.dueAt ?: Long.MAX_VALUE }.forEach { item ->
                            val linked = workspace.tasks.filter { it.milestoneId == item.id }
                            val summary = progress(linked, now)
                            GlassCard(Modifier.fillMaxWidth()) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Icon(UniFlowIcons.Calendar, null, Modifier.size(18.dp))
                                    Column(Modifier.weight(1f).clickable { showMilestone(item) }.heightIn(min = 40.dp)) {
                                        Text(item.title, style = MaterialTheme.typography.titleMedium)
                                        Text(dateText(item.dueAt).ifBlank { strings.getString(R.string.project_no_deadline) },
                                            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    if (manager) {
                                        var expanded by remember(item.id) { mutableStateOf(false) }
                                        Box {
                                            IconButton(onClick = { expanded = true }, enabled = !state.busy, modifier = Modifier.size(36.dp)) {
                                                Icon(UniFlowIcons.More, strings.getString(R.string.project_more))
                                            }
                                            ProjectMenu(expanded, { expanded = false }) {
                                                ProjectMenuItem(strings.getString(R.string.common_edit), {
                                                    expanded = false; milestone = item; editor = "milestone"
                                                })
                                                ProjectMenuItem(strings.getString(R.string.common_delete), {
                                                    expanded = false
                                                    confirmation = Confirmation(strings.getString(R.string.project_delete_milestone_confirm),
                                                        "deleteMilestone", mapOf("id" to item.id, "version" to item.version,
                                                            "confirmed" to true, "taskIds" to linked.map { it.id }),
                                                        if (linked.isEmpty()) null else strings.getQuantityString(
                                                            R.plurals.project_delete_milestone_tasks, linked.size, linked.size))
                                                }, destructive = true)
                                            }
                                        }
                                    }
                                }
                                if (summary.total > 0) LinearProgressIndicator(progress = { summary.done.toFloat() / summary.total }, modifier = Modifier.fillMaxWidth())
                                Text(summary.percent?.let { strings.getString(R.string.project_milestone_progress, it, summary.done, summary.total) }
                                    ?: strings.getString(R.string.project_milestone_unlinked), style = MaterialTheme.typography.labelMedium)
                                linked.forEach { linkedTask ->
                                    Row(Modifier.fillMaxWidth().clickable { showTask(linkedTask) }.heightIn(min = 40.dp),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Text(linkedTask.title, Modifier.weight(1f), style = MaterialTheme.typography.bodySmall)
                                        Text(linkedTask.status.uiLabel(), style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(AppSpacing.content))
                    }
                }
            }
        }
    }
    }
    if (editor == "newProjectAi") AiProjectEditor(vm, state) { editor = null }
    if (editor == "milestoneAi" && workspace != null && manager) AiMilestoneEditor(vm, state, workspace) {
        vm.clearDraft()
        editor = null
    }
    if (editor == "milestoneDetail" && milestone != null && workspace != null) {
        val live = workspace.milestones.firstOrNull { it.id == milestone?.id }
        if (live == null) LaunchedEffect(Unit) { editor = null }
        else MilestoneDetails(live, workspace.tasks.filter { it.milestoneId == live.id }, manager, { editor = null },
            edit = { milestone = live; editor = "milestone" }, openTask = ::showTask)
    }
    if (editor == "newProject") ProjectEditor(state, null,
        vm.uid, dismiss = { editor = null }, retryCourses = vm::retryCourses) { id, payload -> vm.submit("createProject", id, payload) { editor = null } }
    if (editor == "join") JoinEditor(state, { editor = null; inviteCode = "" }, initialCode = inviteCode,
        preview = { code, result -> vm.submit("previewInvite", "", mapOf("code" to code), result) },
        save = { code, slotId -> vm.submit("requestJoin", "", mapOf("code" to code, "slotId" to slotId)) { editor = null; inviteCode = "" } })
    if (editor == "task" && task != null && workspace != null) TaskEditor(state, task!!, workspace, manager, vm.uid, { editor = null }) {
        vm.submit("saveTask", pid, it) { editor = null }
    }
    if (editor == "milestone" && milestone != null) MilestoneEditor(state, milestone!!, manager, { editor = null }) {
        vm.submit("saveMilestone", pid, it) { editor = null }
    }
    if (editor == "detail" && task != null && workspace != null) {
        val live = workspace.tasks.firstOrNull { it.id == task!!.id }
        if (live == null) LaunchedEffect(Unit) { editor = null }
        else TaskDetailsPopup(vm, state, workspace, live, manager, dateText, close = { editor = null },
            edit = { task = live; editor = "task" },
            delete = {
                editor = null
                confirmation = Confirmation(strings.getString(R.string.project_delete_task_confirm, live.title), "deleteTask",
                    mapOf("id" to live.id, "version" to live.version))
            })
    }
    val activity = LocalActivity.current
    val biometricScope = rememberCoroutineScope()
    var authenticating by remember { mutableStateOf(false) }
    var biometricError by remember(confirmation) { mutableStateOf(false) }
    confirmation?.let { confirm ->
        val typedRequired = confirm.action == "leaveProject" && !layout.biometricConfirmation
        val token = strings.getString(R.string.project_leave_token)
        var typed by remember(confirm) { mutableStateOf("") }
        AlertDialog(onDismissRequest = { if (!state.busy && !authenticating) confirmation = null }, title = { DialogSystemBars(); Text(confirm.title) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    confirm.description?.let { Text(it) }
                    if (confirm.action == "leaveProject") Text(strings.getString(R.string.project_leave_hint))
                    if (typedRequired) OutlinedTextField(typed, { typed = it.take(20) }, singleLine = true,
                        enabled = !state.busy, label = { Text(strings.getString(R.string.project_leave_type, token)) },
                        modifier = Modifier.testTag("project-leave-typed"))
                    if (biometricError) Text(strings.getString(R.string.settings_biometric_failed))
                    else state.error?.let { Text(strings.getString(it)) }
                }
            },
            confirmButton = {
                TextButton(enabled = !state.busy && !authenticating && (!typedRequired || typed.trim().equals(token, ignoreCase = true)), onClick = {
                    if (!layout.biometricConfirmation) {
                        vm.submit(confirm.action, pid, confirm.payload) { confirmation = null }
                    } else {
                        authenticating = true
                        biometricError = false
                        biometricScope.launch {
                            try {
                                val approved = activity != null && confirmSensitiveAction(activity)
                                if (!approved) biometricError = true
                                else if (confirmation == confirm && vm.state.value.selected == pid &&
                                    FirebaseServices.authRepository.currentUid() == vm.uid) {
                                    vm.submit(confirm.action, pid, confirm.payload) { confirmation = null }
                                }
                            } finally { authenticating = false }
                        }
                    }
                }) { Text(strings.getString(R.string.common_confirm)) }
            },
            dismissButton = { TextButton(onClick = { confirmation = null }, enabled = !state.busy && !authenticating) { Text(strings.getString(R.string.common_cancel)) } })
    }
}
