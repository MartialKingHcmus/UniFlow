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

class UserSettingsRepository(context: Context) {
    private val store = context.applicationContext.userSettingsStore
    private val theme = stringPreferencesKey("theme")
    private val density = stringPreferencesKey("density")
    private val date = stringPreferencesKey("date_style")
    private val time = stringPreferencesKey("time_style")
    // Application lifetime: Activity recreation must not reset the current theme to SYSTEM.
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    val currentSettings: StateFlow<UserSettings?> = store.data.catch { error ->
        if (error is IOException) emit(emptyPreferences()) else throw error
    }.map { p -> UserSettings(enumValue(p[theme], ThemeMode.SYSTEM), enumValue(p[density], DisplayDensity.COMPACT),
        enumValue(p[date], DateStyle.SYSTEM), enumValue(p[time], TimeStyle.SYSTEM)) }
        .stateIn(scope, SharingStarted.Eagerly, null)
    val settings = currentSettings.filterNotNull()

    suspend fun setTheme(value: ThemeMode) { store.edit { it[theme] = value.name } }
    suspend fun setDensity(value: DisplayDensity) { store.edit { it[density] = value.name } }
    suspend fun setDate(value: DateStyle) { store.edit { it[date] = value.name } }
    suspend fun setTime(value: TimeStyle) { store.edit { it[time] = value.name } }
}

internal inline fun <reified T : Enum<T>> enumValue(value: String?, fallback: T): T =
    enumValues<T>().firstOrNull { it.name == value } ?: fallback
