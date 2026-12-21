package vn.hcmus.uniflow.core.settings

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import vn.hcmus.uniflow.R
import vn.hcmus.uniflow.core.designsystem.AppBackdrop
import vn.hcmus.uniflow.core.designsystem.AppSpacing
import vn.hcmus.uniflow.core.designsystem.AppWindowInsets
import vn.hcmus.uniflow.core.designsystem.DialogSystemBars
import vn.hcmus.uniflow.core.designsystem.ProfileAvatar
import vn.hcmus.uniflow.core.designsystem.UniFlowIcons
import vn.hcmus.uniflow.core.designsystem.motionMillis
import kotlin.math.roundToInt
import vn.hcmus.uniflow.feature.project.notifications.MeetingReminders

@Composable
fun SettingsScreen(
    settings: UserSettings,
    email: String?,
    displayName: String?,
    avatarUrl: String?,
    signedIn: Boolean,
    passwordProvider: Boolean,
    busy: Boolean,
    error: Boolean,
    dismiss: () -> Unit,
    signOut: () -> Unit,
    updateAccount: (String, String, String, String) -> Unit,
    pickAvatar: (Uri) -> Unit,
    openNotifications: () -> Unit,
    theme: (ThemeMode) -> Unit,
    density: (DisplayDensity) -> Unit,
    date: (DateStyle) -> Unit,
    time: (TimeStyle) -> Unit,
    appearance: (AppearanceStyle) -> Unit,
    reduceMotion: (Boolean) -> Unit,
    biometricConfirmation: (Boolean) -> Unit = {},
    taskAssignments: (Boolean) -> Unit = {},
    taskDue: (Boolean) -> Unit = {},
    avatarStatus: Int? = null,
    projectWidgetDays: (Int) -> Unit = {},
    projectWidgetTheme: (WidgetTheme) -> Unit = {},
    projectWidgetOnlyMine: (Boolean) -> Unit = {},
    meetingReminder: (Int?) -> Unit = {},
    projectJoinRequests: (Boolean) -> Unit = {},
    ownedTaskChanges: (Boolean) -> Unit = {},
    linkedProviders: Set<String> = emptySet()
) {
    var page by rememberSaveable { mutableStateOf("profile") }
    var picker by rememberSaveable { mutableStateOf<String?>(null) }
    var confirmSignOut by rememberSaveable { mutableStateOf(false) }
    var name by rememberSaveable(email, displayName) { mutableStateOf(displayName.orEmpty()) }
    var changedEmail by rememberSaveable(email) { mutableStateOf(email.orEmpty()) }
    var currentPassword by remember(email) { mutableStateOf("") }
    var newPassword by remember(email) { mutableStateOf("") }
    val context = LocalContext.current
    val language = AppCompatDelegate.getApplicationLocales().toLanguageTags().substringBefore(',')
    val system = stringResource(R.string.common_system)
    val languages = listOf("" to system, "vi" to "Tiếng Việt", "en" to "English")
    val themes = listOf(
        ThemeMode.SYSTEM to system,
        ThemeMode.LIGHT to stringResource(R.string.settings_light),
        ThemeMode.DARK to stringResource(R.string.settings_dark)
    )
    val densities = listOf(
        DisplayDensity.COMPACT to stringResource(R.string.settings_compact),
        DisplayDensity.STANDARD to stringResource(R.string.settings_standard)
    )
    val dates = listOf(
        DateStyle.SYSTEM to system,
        DateStyle.DAY_FIRST to stringResource(R.string.settings_day_first),
        DateStyle.MONTH_FIRST to stringResource(R.string.settings_month_first),
        DateStyle.ISO to stringResource(R.string.settings_iso)
    )
    val times = listOf(
        TimeStyle.SYSTEM to system,
        TimeStyle.H12 to stringResource(R.string.settings_12h),
        TimeStyle.H24 to stringResource(R.string.settings_24h)
    )
    val appearances = listOf(
        AppearanceStyle.FROSTED to stringResource(R.string.settings_frosted),
        AppearanceStyle.CLASSIC to stringResource(R.string.settings_classic)
    )
    var pendingTaskSetting by rememberSaveable { mutableStateOf<String?>(null) }
    val notificationPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) when (pendingTaskSetting) {
            "assignment" -> taskAssignments(true)
            "due" -> taskDue(true)
            "projectJoin" -> projectJoinRequests(true)
            "ownedTask" -> ownedTaskChanges(true)
            else -> pendingTaskSetting?.removePrefix("meeting:")?.toIntOrNull()?.let { meetingReminder(it) }
        }
        pendingTaskSetting = null
    }
    fun changeTaskSetting(name: String, enabled: Boolean, change: (Boolean) -> Unit) {
        if (enabled && android.os.Build.VERSION.SDK_INT >= 33 &&
            androidx.core.content.ContextCompat.checkSelfPermission(context, android.Manifest.permission.POST_NOTIFICATIONS) !=
            android.content.pm.PackageManager.PERMISSION_GRANTED) {
            pendingTaskSetting = name
            notificationPermission.launch(android.Manifest.permission.POST_NOTIFICATIONS)
        } else change(enabled)
    }
    var exactMeetingAlarms by remember { mutableStateOf(MeetingReminders.canScheduleExactly(context)) }
    val exactAlarmPermission = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        exactMeetingAlarms = MeetingReminders.canScheduleExactly(context)
    }
    val avatarPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri -> uri?.let(pickAvatar) }

    Dialog(
        onDismissRequest = dismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
    ) {
        DialogSystemBars()
        Surface(Modifier.fillMaxSize().testTag("settings-surface"), color = MaterialTheme.colorScheme.background) {
            AppBackdrop {
                Column(Modifier.fillMaxSize().windowInsetsPadding(AppWindowInsets.safeDrawing)) {
                    Row(
                        Modifier.fillMaxWidth().heightIn(min = 52.dp).padding(horizontal = AppSpacing.small),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = { if (page == "profile") dismiss() else page = "profile" },
                            modifier = Modifier.testTag("settings-back")
                        ) {
                            Icon(UniFlowIcons.Back, stringResource(R.string.settings_back), Modifier.size(20.dp))
                        }
                        Text(
                            stringResource(pageTitle(page)),
                            Modifier.weight(1f),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    val pageTransitionMillis = motionMillis(180)
                    AnimatedContent(
                        targetState = page,
                        modifier = Modifier.weight(1f),
                        transitionSpec = {
                            (fadeIn(tween(pageTransitionMillis)) + slideInHorizontally(tween(pageTransitionMillis)) { it / 24 }) togetherWith
                                (fadeOut(tween(pageTransitionMillis)) + slideOutHorizontally(tween(pageTransitionMillis)) { -it / 32 })
                        },
                        label = "settings-page"
                    ) { currentPage ->
                        Column(
                            Modifier.fillMaxSize().verticalScroll(rememberScrollState())
                                .padding(horizontal = AppSpacing.content, vertical = AppSpacing.xSmall),
                            verticalArrangement = Arrangement.spacedBy(AppSpacing.xSmall)
                        ) {
                            when (currentPage) {
                                "profile" -> ProfileSettingsPage(
                                    email, displayName, avatarUrl, signedIn, busy,
                                    avatarStatus = avatarStatus,
                                    openAccount = { page = "account" },
                                    pickAvatar = {
                                        avatarPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                    },
                                    openPage = { page = it },
                                    openNotifications = { page = "notifications" },
                                    theme = themes.first { it.first == settings.theme }.second,
                                    language = languages.firstOrNull { it.first == language }?.second ?: system,
                                    appearance = appearances.first { it.first == settings.appearance }.second,
                                    density = densities.first { it.first == settings.density }.second,
                                    reduceMotion = settings.reduceMotion,
                                    date = dates.first { it.first == settings.date }.second,
                                    time = times.first { it.first == settings.time }.second,
                                    error = error,
                                    select = { picker = it },
                                    toggleMotion = reduceMotion,
                                    signOut = { confirmSignOut = true }
                                )
                                "account" -> AccountSettingsPage(
                                    email = email,
                                    name = name,
                                    onNameChange = { name = it.take(80) },
                                    changedEmail = changedEmail,
                                    onEmailChange = { changedEmail = it.take(254) },
                                    currentPassword = currentPassword,
                                    onCurrentPasswordChange = { currentPassword = it },
                                    newPassword = newPassword,
                                    onNewPasswordChange = { newPassword = it },
                                    passwordProvider = passwordProvider,
                                    linkedProviders = linkedProviders,
                                    busy = busy,
                                    error = error,
                                    update = {
                                        updateAccount(name.trim(), changedEmail.trim(), currentPassword, newPassword)
                                    }
                                )
                                "notifications" -> PreferenceGroup(stringResource(R.string.settings_notifications)) {
                                    ToggleRow(stringResource(R.string.settings_task_assignment), settings.notifyTaskAssignments,
                                        signedIn && !busy, UniFlowIcons.File, { changeTaskSetting("assignment", it, taskAssignments) }, tag = "setting-task-assignment")
                                    ToggleRow(stringResource(R.string.settings_task_due), settings.notifyTaskDue,
                                        signedIn && !busy, UniFlowIcons.Clock, { changeTaskSetting("due", it, taskDue) }, tag = "setting-task-due")
                                    PreferenceDivider()
                                    ToggleRow(stringResource(R.string.settings_project_join_requests), settings.notifyProjectJoinRequests,
                                        signedIn && !busy, UniFlowIcons.Team, { changeTaskSetting("projectJoin", it, projectJoinRequests) }, tag = "setting-project-join-requests")
                                    ToggleRow(stringResource(R.string.settings_owned_task_changes), settings.notifyOwnedTaskChanges,
                                        signedIn && !busy, UniFlowIcons.Project, { changeTaskSetting("ownedTask", it, ownedTaskChanges) }, tag = "setting-owned-task-changes")
                                    PreferenceDivider()
                                    Box {
                                        var choosingMeetingTime by remember { mutableStateOf(false) }
                                        PreferenceRow(stringResource(R.string.meeting_reminder_setting),
                                            meetingReminderLabel(settings.meetingReminderMinutes), "meeting-reminder", signedIn && !busy, UniFlowIcons.Calendar) {
                                            choosingMeetingTime = true
                                        }
                                        DropdownMenu(choosingMeetingTime, { choosingMeetingTime = false },
                                            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh) {
                                            (listOf<Int?>(null) + meetingReminderOptions).forEach { minutes ->
                                                DropdownMenuItem(text = { Text(meetingReminderLabel(minutes)) }, onClick = {
                                                    choosingMeetingTime = false
                                                    if (minutes == null) meetingReminder(null)
                                                    else changeTaskSetting("meeting:$minutes", true) { meetingReminder(minutes) }
                                                }, trailingIcon = if (settings.meetingReminderMinutes == minutes) {{ Text("✓") }} else null)
                                            }
                                        }
                                    }
                                    if (settings.meetingReminderMinutes != null && !exactMeetingAlarms) {
                                        Text(stringResource(R.string.meeting_reminder_timing_hint), Modifier.padding(horizontal = AppSpacing.medium),
                                            style = MaterialTheme.typography.bodySmall)
                                        TextButton(onClick = {
                                            MeetingReminders.exactAlarmSettings(context)?.let { exactAlarmPermission.launch(it) }
                                        }, modifier = Modifier.padding(horizontal = AppSpacing.medium)) {
                                            Text(stringResource(R.string.meeting_reminder_exact_access))
                                        }
                                    }
                                    Text(stringResource(R.string.settings_task_notification_hint), Modifier.padding(AppSpacing.medium),
                                        style = MaterialTheme.typography.bodySmall)
                                    TextButton(onClick = openNotifications, modifier = Modifier.padding(horizontal = AppSpacing.medium)) {
                                        Text(stringResource(R.string.settings_manage_device_notifications))
                                    }
                                }
                                "widget" -> PreferenceGroup(stringResource(R.string.widget_task_title)) {
                                    var showManual by rememberSaveable { mutableStateOf(false) }
                                    Text(stringResource(R.string.widget_settings_help), Modifier.padding(AppSpacing.medium),
                                        style = MaterialTheme.typography.bodySmall)
                                    Text(stringResource(R.string.widget_theme), Modifier.padding(horizontal = AppSpacing.medium),
                                        style = MaterialTheme.typography.labelLarge)
                                    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth().padding(horizontal = AppSpacing.medium)) {
                                        WidgetTheme.entries.forEachIndexed { index, theme ->
                                            SegmentedButton(selected = settings.projectWidgetTheme == theme, enabled = !busy,
                                                onClick = { projectWidgetTheme(theme) },
                                                shape = SegmentedButtonDefaults.itemShape(index, WidgetTheme.entries.size)) {
                                                Text(stringResource(when (theme) {
                                                    WidgetTheme.LIGHT -> R.string.settings_light
                                                    WidgetTheme.DARK -> R.string.settings_dark
                                                    WidgetTheme.GLASS -> R.string.widget_glass
                                                }))
                                            }
                                        }
                                    }
                                    ToggleRow(stringResource(R.string.widget_only_mine), settings.projectWidgetOnlyMine,
                                        signedIn && !busy, UniFlowIcons.Person, projectWidgetOnlyMine, tag = "project-widget-only-mine")
                                    Text(stringResource(R.string.widget_lookahead), Modifier.padding(horizontal = AppSpacing.medium),
                                        style = MaterialTheme.typography.labelLarge)
                                    var widgetDays by remember(settings.projectWidgetDays) { mutableIntStateOf(settings.projectWidgetDays) }
                                    Text(androidx.compose.ui.res.pluralStringResource(R.plurals.widget_day_count, widgetDays, widgetDays),
                                        Modifier.padding(horizontal = AppSpacing.medium), style = MaterialTheme.typography.bodyMedium)
                                    Slider(value = widgetDays.toFloat(), onValueChange = { widgetDays = it.roundToInt() },
                                        valueRange = 1f..30f, steps = 28, enabled = !busy,
                                        onValueChangeFinished = { projectWidgetDays(widgetDays) },
                                        modifier = Modifier.padding(horizontal = AppSpacing.medium).testTag("project-widget-days"))
                                    TextButton(onClick = { showManual = !vn.hcmus.uniflow.feature.project.widget.ProjectTasksWidget.add(context) },
                                        modifier = Modifier.padding(horizontal = AppSpacing.small)) {
                                        Text(stringResource(R.string.widget_add))
                                    }
                                    TextButton(onClick = {
                                        vn.hcmus.uniflow.feature.project.widget.ProjectTasksWidget.update(context,
                                            vn.hcmus.uniflow.core.firebase.FirebaseServices.auth.currentUser?.uid)
                                    }, modifier = Modifier.padding(horizontal = AppSpacing.small)) {
                                        Text(stringResource(R.string.widget_refresh))
                                    }
                                    if (showManual) Text(stringResource(R.string.widget_add_manual), Modifier.padding(AppSpacing.medium),
                                        style = MaterialTheme.typography.bodySmall)
                                }
                                "security" -> {
                                    PreferenceGroup(stringResource(R.string.settings_security_privacy)) {
                                        ToggleRow(stringResource(R.string.settings_biometric), settings.biometricConfirmation,
                                            signedIn && !busy && android.os.Build.VERSION.SDK_INT >= 30, UniFlowIcons.Fingerprint, biometricConfirmation,
                                            tag = "setting-biometric")
                                        Text(stringResource(R.string.settings_biometric_hint), Modifier.padding(AppSpacing.medium),
                                            style = MaterialTheme.typography.bodySmall)
                                        if (error) Text(stringResource(R.string.settings_biometric_failed), Modifier.padding(AppSpacing.medium),
                                            color = MaterialTheme.colorScheme.error)
                                    }
                                    InfoSettingsPage(
                                        title = stringResource(R.string.settings_manage_account),
                                        body = stringResource(R.string.settings_security_body),
                                        action = stringResource(R.string.settings_manage_account),
                                        onAction = { page = "account" }
                                    )
                                }
                                "help" -> InfoSettingsPage(
                                    title = stringResource(R.string.settings_help_center),
                                    body = stringResource(R.string.settings_help_body)
                                )
                                "legal" -> InfoSettingsPage(
                                    title = stringResource(R.string.settings_terms_privacy),
                                    body = stringResource(R.string.settings_legal_body)
                                )
                                "about" -> {
                                    val version = remember {
                                        runCatching { context.packageManager.getPackageInfo(context.packageName, 0).versionName }
                                            .getOrNull().orEmpty()
                                    }
                                    InfoSettingsPage(
                                        title = stringResource(R.string.settings_about),
                                        body = stringResource(R.string.settings_about_body),
                                        detail = stringResource(R.string.settings_app_version, version.ifBlank { "—" })
                                    )
                                }
                            }
                        }
                    }
                    if (busy) LinearProgressIndicator(Modifier.fillMaxWidth())
                }
            }
        }
    }

    if (picker != null) {
        val key = picker!!
        val title = stringResource(
            when (key) {
                "language" -> R.string.settings_language
                "appearance" -> R.string.settings_style
                "theme" -> R.string.settings_theme
                "density" -> R.string.settings_density
                "date" -> R.string.settings_date
                else -> R.string.settings_time
            }
        )
        val choices = when (key) {
            "language" -> languages
            "appearance" -> appearances.map { it.first.name to it.second }
            "theme" -> themes.map { it.first.name to it.second }
            "density" -> densities.map { it.first.name to it.second }
            "date" -> dates.map { it.first.name to it.second }
            else -> times.map { it.first.name to it.second }
        }
        val selected = when (key) {
            "language" -> language
            "appearance" -> settings.appearance.name
            "theme" -> settings.theme.name
            "density" -> settings.density.name
            "date" -> settings.date.name
            else -> settings.time.name
        }
        AlertDialog(
            onDismissRequest = { picker = null },
            title = { DialogSystemBars(); Text(title) },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    choices.forEach { (value, label) ->
                        Row(
                            Modifier.fillMaxWidth().heightIn(min = 48.dp)
                                .testTag("pref-$key-${value.ifEmpty { "system" }}")
                                .selectable(selected == value, enabled = !busy, role = Role.RadioButton, onClick = {
                                    picker = null
                                    when (key) {
                                        "language" -> AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(value))
                                        "theme" -> theme(ThemeMode.valueOf(value))
                                        "appearance" -> appearance(AppearanceStyle.valueOf(value))
                                        "density" -> density(DisplayDensity.valueOf(value))
                                        "date" -> date(DateStyle.valueOf(value))
                                        else -> time(TimeStyle.valueOf(value))
                                    }
                                }),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(selected == value, onClick = null)
                            Spacer(Modifier.width(10.dp))
                            Text(label, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = { TextButton(onClick = { picker = null }) { Text(stringResource(R.string.common_cancel)) } }
        )
    }
    if (confirmSignOut) {
        AlertDialog(
            onDismissRequest = { confirmSignOut = false },
            title = { DialogSystemBars(); Text(stringResource(R.string.settings_sign_out_title)) },
            text = { Text(stringResource(R.string.settings_sign_out_hint)) },
            confirmButton = {
                TextButton(onClick = { confirmSignOut = false; signOut() }, enabled = !busy) {
                    Text(stringResource(R.string.settings_sign_out), color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = { TextButton(onClick = { confirmSignOut = false }) { Text(stringResource(R.string.common_cancel)) } }
        )
    }
}

@Composable
private fun ProfileSettingsPage(
    email: String?,
    displayName: String?,
    avatarUrl: String?,
    signedIn: Boolean,
    busy: Boolean,
    avatarStatus: Int?,
    openAccount: () -> Unit,
    pickAvatar: () -> Unit,
    openPage: (String) -> Unit,
    openNotifications: () -> Unit,
    theme: String,
    language: String,
    appearance: String,
    density: String,
    reduceMotion: Boolean,
    date: String,
    time: String,
    error: Boolean,
    select: (String) -> Unit,
    toggleMotion: (Boolean) -> Unit,
    signOut: () -> Unit
) {
    Column(Modifier.fillMaxWidth().padding(top = AppSpacing.xSmall, bottom = AppSpacing.small), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.size(66.dp)) {
            Surface(
                onClick = pickAvatar, enabled = signedIn && !busy,
                modifier = Modifier.align(Alignment.TopStart).size(64.dp).testTag("change-avatar"),
                shape = CircleShape, color = MaterialTheme.colorScheme.surfaceContainerHigh
            ) {
                ProfileAvatar(email, avatarUrl, Modifier.fillMaxSize(), stringResource(R.string.settings_change_avatar))
            }
            Surface(
                onClick = pickAvatar, enabled = signedIn && !busy,
                modifier = Modifier.align(Alignment.BottomEnd).size(22.dp),
                shape = CircleShape, color = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                border = BorderStroke(2.dp, MaterialTheme.colorScheme.surface)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(UniFlowIcons.Pencil, stringResource(R.string.settings_change_avatar), Modifier.size(12.dp))
                }
            }
        }
        Text(displayName?.takeIf(String::isNotBlank) ?: accountName(email).ifBlank { stringResource(R.string.app_name) },
            style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(email ?: stringResource(R.string.settings_signed_out),
            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1,
            overflow = TextOverflow.Ellipsis)
    }

    avatarStatus?.let { status ->
        Text(stringResource(status), Modifier.padding(horizontal = AppSpacing.medium),
            style = MaterialTheme.typography.bodySmall,
            color = if (status == R.string.settings_avatar_failed) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant)
    }

    PreferenceGroup(stringResource(R.string.settings_account)) {
        PreferenceRow(stringResource(R.string.settings_account_details), email.orEmpty(), "account", !busy, UniFlowIcons.Person) { openAccount() }
    }
    PreferenceGroup(stringResource(R.string.settings_notifications)) {
        PreferenceRow(
            stringResource(R.string.settings_notifications), stringResource(R.string.settings_notifications_device),
            "notifications", !busy, UniFlowIcons.Bell, openNotifications
        )
    }
    PreferenceGroup(stringResource(R.string.settings_appearance)) {
        PreferenceRow(stringResource(R.string.settings_theme), theme, "theme", !busy, UniFlowIcons.Sun) { select("theme") }
        PreferenceDivider()
        PreferenceRow(stringResource(R.string.settings_style), appearance, "appearance", !busy, UniFlowIcons.Palette) { select("appearance") }
        PreferenceDivider()
        PreferenceRow(stringResource(R.string.settings_density), density, "density", !busy, UniFlowIcons.Rows) { select("density") }
        PreferenceDivider()
        ToggleRow(stringResource(R.string.settings_reduce_motion), reduceMotion, !busy, UniFlowIcons.Motion, toggleMotion)
    }
    PreferenceGroup(stringResource(R.string.settings_language_region)) {
        PreferenceRow(stringResource(R.string.settings_language), language, "language", !busy, UniFlowIcons.Globe) { select("language") }
        PreferenceDivider()
        PreferenceRow(stringResource(R.string.settings_date), date, "date", !busy, UniFlowIcons.Calendar) { select("date") }
        PreferenceDivider()
        PreferenceRow(stringResource(R.string.settings_time), time, "time", !busy, UniFlowIcons.Clock) { select("time") }
    }
    PreferenceGroup(stringResource(R.string.widget_settings)) {
        PreferenceRow(stringResource(R.string.widget_task_title), stringResource(R.string.widget_settings_summary),
            "widget", !busy, UniFlowIcons.Rows) { openPage("widget") }
    }
    PreferenceGroup(stringResource(R.string.settings_security_privacy)) {
        PreferenceRow(stringResource(R.string.settings_security_privacy), stringResource(R.string.settings_security_summary),
            "security", !busy, UniFlowIcons.Shield) { openPage("security") }
    }
    PreferenceGroup(stringResource(R.string.settings_support)) {
        PreferenceRow(stringResource(R.string.settings_help_center), stringResource(R.string.settings_help_summary),
            "help", !busy, UniFlowIcons.Help) { openPage("help") }
        PreferenceDivider()
        PreferenceRow(stringResource(R.string.settings_terms_privacy), stringResource(R.string.settings_legal_summary),
            "legal", !busy, UniFlowIcons.File) { openPage("legal") }
        PreferenceDivider()
        PreferenceRow(stringResource(R.string.settings_about), stringResource(R.string.app_name),
            "about", !busy, UniFlowIcons.Info) { openPage("about") }
    }
    if (error) {
        Text(stringResource(R.string.settings_save_error), Modifier.padding(12.dp),
            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
    }
    Spacer(Modifier.height(AppSpacing.medium))
    OutlinedButton(
        onClick = signOut,
        enabled = signedIn && !busy,
        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("settings-sign-out"),
        shape = RoundedCornerShape(16.dp),
        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.6f))
    ) {
        Icon(UniFlowIcons.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(AppSpacing.small))
        Text(stringResource(R.string.settings_sign_out), style = MaterialTheme.typography.labelLarge)
    }
    Spacer(Modifier.height(AppSpacing.content))
}

@Composable
private fun AccountSettingsPage(
    email: String?,
    name: String,
    onNameChange: (String) -> Unit,
    changedEmail: String,
    onEmailChange: (String) -> Unit,
    currentPassword: String,
    onCurrentPasswordChange: (String) -> Unit,
    newPassword: String,
    onNewPasswordChange: (String) -> Unit,
    passwordProvider: Boolean,
    linkedProviders: Set<String>,
    busy: Boolean,
    error: Boolean,
    update: () -> Unit
) {
    PreferenceGroup(stringResource(R.string.settings_account_details)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(stringResource(R.string.settings_linked_providers), style = MaterialTheme.typography.labelLarge)
            val emailProviderLabel = stringResource(R.string.settings_email_password_provider)
            Text(linkedProviders.sorted().joinToString { provider ->
                when (provider) {
                    "google.com" -> "Google"
                    "github.com" -> "GitHub"
                    "password" -> emailProviderLabel
                    else -> provider
                }
            }.ifBlank { stringResource(R.string.settings_no_linked_providers) }, style = MaterialTheme.typography.bodyMedium)
            OutlinedTextField(
                name, onNameChange, Modifier.fillMaxWidth().testTag("account-display-name"),
                label = { Text(stringResource(R.string.settings_display_name)) }, singleLine = true,
                enabled = !busy, shape = RoundedCornerShape(16.dp)
            )
            OutlinedTextField(
                changedEmail, onEmailChange, Modifier.fillMaxWidth().testTag("account-email"),
                label = { Text(stringResource(R.string.settings_email)) }, singleLine = true,
                enabled = !busy, shape = RoundedCornerShape(16.dp)
            )
            if (changedEmail.trim() != email.orEmpty()) {
                Text(stringResource(R.string.settings_email_verify_hint), style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
    PreferenceGroup(stringResource(R.string.settings_password)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            if (passwordProvider) {
                OutlinedTextField(
                    currentPassword, onCurrentPasswordChange, Modifier.fillMaxWidth().testTag("account-current-password"),
                    label = { Text(stringResource(R.string.settings_current_password)) },
                    visualTransformation = PasswordVisualTransformation(), singleLine = true,
                    enabled = !busy, shape = RoundedCornerShape(16.dp)
                )
            } else {
                Text(stringResource(R.string.settings_google_reauth_hint), style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            OutlinedTextField(
                newPassword, onNewPasswordChange, Modifier.fillMaxWidth().testTag("account-new-password"),
                label = { Text(stringResource(R.string.settings_new_password_optional)) },
                visualTransformation = PasswordVisualTransformation(), singleLine = true,
                enabled = !busy, shape = RoundedCornerShape(16.dp)
            )
        }
    }
    if (error) {
        Text(stringResource(R.string.settings_account_update_error), Modifier.padding(12.dp),
            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
    }
    Button(
        onClick = update, enabled = !busy && (name.isNotBlank() || changedEmail.isNotBlank()),
        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("account-save"),
        shape = RoundedCornerShape(16.dp)
    ) {
        Text(stringResource(R.string.settings_save_account))
    }
}

@Composable
private fun InfoSettingsPage(title: String, body: String, detail: String? = null, action: String? = null, onAction: (() -> Unit)? = null) {
    PreferenceGroup(title) {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(body, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            detail?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
            if (action != null && onAction != null) {
                OutlinedButton(onClick = onAction, modifier = Modifier.fillMaxWidth().heightIn(min = 46.dp),
                    shape = RoundedCornerShape(14.dp)) { Text(action) }
            }
        }
    }
}

@Composable
private fun PreferenceGroup(title: String, content: @Composable ColumnScope.() -> Unit) {
    Column {
        Text(
            title,
            Modifier.padding(start = AppSpacing.medium, top = AppSpacing.medium, bottom = AppSpacing.xSmall),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary
        )
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            shape = RoundedCornerShape(18.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f))
        ) {
            Column(content = content)
        }
    }
}

@Composable
private fun PreferenceRow(
    title: String,
    value: String,
    tag: String,
    enabled: Boolean,
    icon: ImageVector,
    click: () -> Unit
) {
    Row(
        Modifier.fillMaxWidth().clickable(enabled = enabled, onClick = click)
            .testTag("setting-$tag").heightIn(min = 48.dp).padding(horizontal = AppSpacing.medium),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(AppSpacing.medium)
    ) {
        Icon(icon, null, Modifier.size(19.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
        Column(Modifier.weight(1f).padding(vertical = AppSpacing.small), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (value.isNotBlank()) Text(value, style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Icon(UniFlowIcons.Arrow, null, Modifier.size(17.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun PreferenceDivider() {
    HorizontalDivider(Modifier.padding(start = 44.dp), color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))
}

@Composable
private fun ToggleRow(title: String, checked: Boolean, enabled: Boolean, icon: ImageVector, onChange: (Boolean) -> Unit, tag: String = "setting-reduce-motion") {
    Row(
        Modifier.fillMaxWidth().testTag(tag)
            .toggleable(checked, enabled = enabled, role = Role.Switch, onValueChange = onChange)
            .heightIn(min = 48.dp).padding(horizontal = AppSpacing.medium),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, null, Modifier.size(19.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(title, Modifier.weight(1f).padding(horizontal = AppSpacing.medium), style = MaterialTheme.typography.bodyMedium)
        Switch(checked = checked, onCheckedChange = null, enabled = enabled)
    }
}

@Composable
private fun meetingReminderLabel(minutes: Int?) = when (minutes) {
    null -> stringResource(R.string.meeting_reminder_off)
    60 -> stringResource(R.string.meeting_reminder_hour)
    else -> stringResource(R.string.meeting_reminder_minutes, minutes)
}

private fun pageTitle(page: String): Int = when (page) {
    "account" -> R.string.settings_account_details
    "notifications" -> R.string.settings_notifications
    "widget" -> R.string.widget_settings
    "security" -> R.string.settings_security_privacy
    "help" -> R.string.settings_help_center
    "legal" -> R.string.settings_terms_privacy
    "about" -> R.string.settings_about
    else -> R.string.settings_profile_title
}

private fun accountName(email: String?): String =
    email.orEmpty().substringBefore('@').replace(Regex("[._-]+"), " ")
        .split(Regex("\\s+")).filter(String::isNotBlank)
        .joinToString(" ") { it.replaceFirstChar(Char::uppercase) }
