package vn.hcmus.uniflow.core.settings

import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import vn.hcmus.uniflow.R
import vn.hcmus.uniflow.core.designsystem.UniFlowIcons
import vn.hcmus.uniflow.core.designsystem.DialogSystemBars

@Composable
fun SettingsScreen(settings: UserSettings, email: String?, signedIn: Boolean,
    busy: Boolean, error: Boolean, dismiss: () -> Unit, signOut: () -> Unit,
    theme: (ThemeMode) -> Unit, density: (DisplayDensity) -> Unit,
    date: (DateStyle) -> Unit, time: (TimeStyle) -> Unit,
    avatar: @Composable () -> Unit = {}) {
    var picker by rememberSaveable { mutableStateOf<String?>(null) }
    var account by rememberSaveable { mutableStateOf(false) }
    var confirmSignOut by rememberSaveable { mutableStateOf(false) }
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    val language = AppCompatDelegate.getApplicationLocales().toLanguageTags().substringBefore(',')
    val system = stringResource(R.string.common_system)
    val languages = listOf("" to system, "vi" to "Tiếng Việt", "en" to "English")
    val themes = listOf(ThemeMode.SYSTEM to system, ThemeMode.LIGHT to stringResource(R.string.settings_light), ThemeMode.DARK to stringResource(R.string.settings_dark))
    val densities = listOf(DisplayDensity.COMPACT to stringResource(R.string.settings_compact), DisplayDensity.STANDARD to stringResource(R.string.settings_standard))
    val dates = listOf(DateStyle.SYSTEM to system, DateStyle.DAY_FIRST to stringResource(R.string.settings_day_first), DateStyle.MONTH_FIRST to stringResource(R.string.settings_month_first), DateStyle.ISO to stringResource(R.string.settings_iso))
    val times = listOf(TimeStyle.SYSTEM to system, TimeStyle.H12 to stringResource(R.string.settings_12h), TimeStyle.H24 to stringResource(R.string.settings_24h))
    val preview = UserDateFormatter(settings, configuration.locales[0], android.text.format.DateFormat.is24HourFormat(context)).dateTime(1797168600000L)
    Dialog(onDismissRequest = dismiss, properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
        DialogSystemBars()
        Surface(Modifier.fillMaxSize().testTag("settings-surface"), color = MaterialTheme.colorScheme.background) {
            Column(Modifier.fillMaxSize().safeDrawingPadding()) {
                Row(Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = dismiss, modifier = Modifier.testTag("settings-back")) { Icon(UniFlowIcons.Back, stringResource(R.string.settings_back), Modifier.size(22.dp)) }
                    Text(stringResource(R.string.settings_title), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
                }
                Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Section(stringResource(R.string.settings_general))
                    PreferenceRow(stringResource(R.string.settings_language), languages.firstOrNull { it.first == language }?.second ?: system, "language", !busy) { picker = "language" }
                    Section(stringResource(R.string.settings_appearance))
                    PreferenceRow(stringResource(R.string.settings_theme), themes.first { it.first == settings.theme }.second, "theme", !busy) { picker = "theme" }
                    PreferenceRow(stringResource(R.string.settings_density), densities.first { it.first == settings.density }.second, "density", !busy) { picker = "density" }
                    Text(stringResource(R.string.settings_density_hint), Modifier.padding(horizontal = 12.dp), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Section(stringResource(R.string.settings_formats))
                    PreferenceRow(stringResource(R.string.settings_date), dates.first { it.first == settings.date }.second, "date", !busy) { picker = "date" }
                    PreferenceRow(stringResource(R.string.settings_time), times.first { it.first == settings.time }.second, "time", !busy) { picker = "time" }
                    Text(stringResource(R.string.settings_preview, preview), Modifier.padding(horizontal = 12.dp), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Section(stringResource(R.string.settings_account))
                    PreferenceRow(stringResource(R.string.settings_account), stringResource(if (signedIn) R.string.settings_account_manage else R.string.settings_signed_out), "account", signedIn && !busy) { account = true }
                    if (error) Text(stringResource(R.string.settings_save_error), color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(12.dp))
                    Text(stringResource(R.string.settings_device_note), Modifier.padding(12.dp), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(12.dp))
                }
                if (busy) LinearProgressIndicator(Modifier.fillMaxWidth())
            }
        }
    }
    if (picker != null) {
        val key = picker!!
        val title = stringResource(when (key) { "language" -> R.string.settings_language; "theme" -> R.string.settings_theme; "density" -> R.string.settings_density; "date" -> R.string.settings_date; else -> R.string.settings_time })
        val choices = when (key) { "language" -> languages; "theme" -> themes.map { it.first.name to it.second }; "density" -> densities.map { it.first.name to it.second }; "date" -> dates.map { it.first.name to it.second }; else -> times.map { it.first.name to it.second } }
        val selected = when (key) { "language" -> language; "theme" -> settings.theme.name; "density" -> settings.density.name; "date" -> settings.date.name; else -> settings.time.name }
        AlertDialog(onDismissRequest = { picker = null }, title = { DialogSystemBars(); Text(title) },
            text = { Column(Modifier.verticalScroll(rememberScrollState())) {
                choices.forEach { (value, label) ->
                    Row(Modifier.fillMaxWidth().heightIn(min = 52.dp).testTag("pref-$key-${value.ifEmpty { "system" }}")
                        .selectable(selected == value, enabled = !busy, role = Role.RadioButton, onClick = {
                            picker = null
                            when (key) {
                                "language" -> AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(value))
                                "theme" -> theme(ThemeMode.valueOf(value))
                                "density" -> density(DisplayDensity.valueOf(value))
                                "date" -> date(DateStyle.valueOf(value))
                                else -> time(TimeStyle.valueOf(value))
                            }
                        }), verticalAlignment = Alignment.CenterVertically) {
                        RadioButton(selected == value, onClick = null); Spacer(Modifier.width(12.dp)); Text(label)
                    }
                }
            } }, confirmButton = {}, dismissButton = { TextButton(onClick = { picker = null }) { Text(stringResource(R.string.common_cancel)) } })
    }
    if (account && signedIn) AlertDialog(onDismissRequest = { account = false }, title = { DialogSystemBars(); Text(stringResource(R.string.settings_account)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(email ?: stringResource(R.string.settings_current_account))
                avatar()
            }
        },
        confirmButton = { TextButton(onClick = { account = false; confirmSignOut = true }, enabled = !busy) { Text(stringResource(R.string.settings_sign_out), color = MaterialTheme.colorScheme.error) } },
        dismissButton = { TextButton(onClick = { account = false }) { Text(stringResource(R.string.common_close)) } })
    if (confirmSignOut) AlertDialog(onDismissRequest = { confirmSignOut = false }, title = { DialogSystemBars(); Text(stringResource(R.string.settings_sign_out_title)) },
        text = { Text(stringResource(R.string.settings_sign_out_hint)) },
        confirmButton = { TextButton(onClick = { confirmSignOut = false; signOut() }, enabled = !busy) { Text(stringResource(R.string.settings_sign_out), color = MaterialTheme.colorScheme.error) } },
        dismissButton = { TextButton(onClick = { confirmSignOut = false }) { Text(stringResource(R.string.common_cancel)) } })
}

@Composable
private fun Section(title: String) {
    Text(title, Modifier.padding(start = 12.dp, top = 18.dp, bottom = 4.dp), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
}

@Composable
private fun PreferenceRow(title: String, value: String, tag: String, enabled: Boolean, click: () -> Unit) {
    Column(Modifier.fillMaxWidth().clickable(enabled = enabled, onClick = click).testTag("setting-$tag").padding(horizontal = 12.dp, vertical = LocalUserSettings.current.rowInset)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(title, style = MaterialTheme.typography.bodyLarge)
                Text(value, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (enabled) Icon(UniFlowIcons.Arrow, null, Modifier.size(18.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
