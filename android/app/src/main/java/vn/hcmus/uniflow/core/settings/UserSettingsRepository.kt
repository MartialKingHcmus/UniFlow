package vn.hcmus.uniflow.core.settings

import android.content.Context
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import java.io.IOException

private val Context.userSettingsStore by preferencesDataStore("user_settings")
private const val MEETING_REMINDER_OFF = 0

class UserSettingsRepository(context: Context) {
    private val store = context.applicationContext.userSettingsStore
    private val defaults = UserSettings()
    private val theme = stringPreferencesKey("theme")
    private val density = stringPreferencesKey("density")
    private val date = stringPreferencesKey("date_style")
    private val time = stringPreferencesKey("time_style")
    private val appearance = stringPreferencesKey("appearance_style")
    private val reduceMotion = booleanPreferencesKey("reduce_motion")
    private val biometric = booleanPreferencesKey("biometric_confirmation")
    private val taskAssignments = booleanPreferencesKey("notify_task_assignments")
    private val taskDue = booleanPreferencesKey("notify_task_due")
    private val widgetOnlyMine = booleanPreferencesKey("project_widget_only_mine")
    private val widgetTheme = stringPreferencesKey("project_widget_theme")
    private val meetingReminder = intPreferencesKey("meeting_reminder_minutes")
    private val projectJoinRequests = booleanPreferencesKey("notify_project_join_requests")
    private val ownedTaskChanges = booleanPreferencesKey("notify_owned_task_changes")
    private val widgetDays = intPreferencesKey("project_widget_days")
    // Keep the saved theme available across Activity recreation.
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    val currentSettings: StateFlow<UserSettings?> = store.data.catch { error ->
        if (error is IOException) emit(emptyPreferences()) else throw error
    }.map { prefs ->
        val savedReminder = prefs[meetingReminder]
        defaults.copy(
            theme = enumValue(prefs[theme], defaults.theme),
            density = enumValue(prefs[density], defaults.density),
            date = enumValue(prefs[date], defaults.date),
            time = enumValue(prefs[time], defaults.time),
            appearance = enumValue(prefs[appearance], defaults.appearance),
            reduceMotion = prefs[reduceMotion] ?: defaults.reduceMotion,
            biometricConfirmation = prefs[biometric] ?: defaults.biometricConfirmation,
            notifyTaskAssignments = prefs[taskAssignments] ?: defaults.notifyTaskAssignments,
            notifyTaskDue = prefs[taskDue] ?: defaults.notifyTaskDue,
            projectWidgetDays = (prefs[widgetDays] ?: defaults.projectWidgetDays).coerceIn(1, 30),
            projectWidgetTheme = enumValue(prefs[widgetTheme], defaults.projectWidgetTheme),
            projectWidgetOnlyMine = prefs[widgetOnlyMine] ?: defaults.projectWidgetOnlyMine,
            meetingReminderMinutes = when (savedReminder) {
                MEETING_REMINDER_OFF -> null
                in meetingReminderOptions -> savedReminder
                else -> defaults.meetingReminderMinutes
            },
            notifyProjectJoinRequests = prefs[projectJoinRequests] ?: defaults.notifyProjectJoinRequests,
            notifyOwnedTaskChanges = prefs[ownedTaskChanges] ?: defaults.notifyOwnedTaskChanges
        )
    }
        .stateIn(scope, SharingStarted.Eagerly, null)
    val settings = currentSettings.filterNotNull()

    suspend fun setTheme(value: ThemeMode) { store.edit { it[theme] = value.name } }
    suspend fun setDensity(value: DisplayDensity) { store.edit { it[density] = value.name } }
    suspend fun setDate(value: DateStyle) { store.edit { it[date] = value.name } }
    suspend fun setTime(value: TimeStyle) { store.edit { it[time] = value.name } }
    suspend fun setAppearance(value: AppearanceStyle) { store.edit { it[appearance] = value.name } }
    suspend fun setTaskAssignments(value: Boolean) { store.edit { it[taskAssignments] = value } }
    suspend fun setProjectWidgetOnlyMine(value: Boolean) { store.edit { it[widgetOnlyMine] = value } }
    suspend fun setProjectWidgetTheme(value: WidgetTheme) { store.edit { it[widgetTheme] = value.name } }
    suspend fun setProjectJoinRequests(value: Boolean) { store.edit { it[projectJoinRequests] = value } }
    suspend fun setOwnedTaskChanges(value: Boolean) { store.edit { it[ownedTaskChanges] = value } }
    suspend fun setMeetingReminder(value: Int?) {
        require(value == null || value in meetingReminderOptions)
        store.edit { it[meetingReminder] = value ?: MEETING_REMINDER_OFF }
    }
    suspend fun setProjectWidgetDays(value: Int) { store.edit { it[widgetDays] = value.coerceIn(1, 30) } }
    suspend fun setTaskDue(value: Boolean) { store.edit { it[taskDue] = value } }
    suspend fun setBiometricConfirmation(value: Boolean) { store.edit { it[biometric] = value } }
    suspend fun setReduceMotion(value: Boolean) { store.edit { it[reduceMotion] = value } }
}

internal inline fun <reified T : Enum<T>> enumValue(value: String?, fallback: T): T =
    enumValues<T>().firstOrNull { it.name == value } ?: fallback
