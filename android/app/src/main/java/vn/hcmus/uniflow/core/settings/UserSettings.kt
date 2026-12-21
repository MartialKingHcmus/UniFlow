package vn.hcmus.uniflow.core.settings

import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.unit.dp
import java.text.DateFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

enum class WidgetTheme { LIGHT, DARK, GLASS }

val meetingReminderOptions = listOf(5, 10, 15, 30, 60)

enum class ThemeMode { SYSTEM, LIGHT, DARK }
enum class AppearanceStyle { CLASSIC, FROSTED }
enum class DisplayDensity { COMPACT, STANDARD }
enum class DateStyle { SYSTEM, DAY_FIRST, MONTH_FIRST, ISO }
enum class TimeStyle { SYSTEM, H12, H24 }

data class UserSettings(
    val theme: ThemeMode = ThemeMode.SYSTEM,
    val density: DisplayDensity = DisplayDensity.COMPACT,
    val date: DateStyle = DateStyle.SYSTEM,
    val time: TimeStyle = TimeStyle.SYSTEM,
    val appearance: AppearanceStyle = AppearanceStyle.FROSTED,
    val reduceMotion: Boolean = false,
    val biometricConfirmation: Boolean = false,
    val notifyTaskAssignments: Boolean = false,
    val notifyTaskDue: Boolean = false,
    val projectWidgetDays: Int = 7,
    val projectWidgetTheme: WidgetTheme = WidgetTheme.LIGHT,
    val projectWidgetOnlyMine: Boolean = false,
    val meetingReminderMinutes: Int? = null,
    val notifyProjectJoinRequests: Boolean = true,
    val notifyOwnedTaskChanges: Boolean = false
)

val LocalUserSettings = staticCompositionLocalOf { UserSettings() }
val UserSettings.gap get() = if (density == DisplayDensity.COMPACT) 8.dp else 12.dp
val UserSettings.inset get() = if (density == DisplayDensity.COMPACT) 12.dp else 18.dp
val UserSettings.rowInset get() = if (density == DisplayDensity.COMPACT) 10.dp else 16.dp

/** Display only: editor serialization and server timestamps keep their existing contracts. */
class UserDateFormatter(private val settings: UserSettings, private val locale: Locale,
    private val system24Hour: Boolean, private val zone: TimeZone = TimeZone.getDefault()) {
    fun dateTime(value: Long?): String {
        if (value == null) return ""
        return "${date(value)} · ${time(value)}"
    }
    fun date(value: Long): String = when (settings.date) {
            DateStyle.SYSTEM -> DateFormat.getDateInstance(DateFormat.SHORT, locale)
            DateStyle.DAY_FIRST -> SimpleDateFormat("dd/MM/yyyy", locale)
            DateStyle.MONTH_FIRST -> SimpleDateFormat("MM/dd/yyyy", locale)
            DateStyle.ISO -> SimpleDateFormat("yyyy-MM-dd", locale)
        }.apply { timeZone = zone }.format(Date(value))
    fun time(value: Long): String {
        val is24 = when (settings.time) { TimeStyle.SYSTEM -> system24Hour; TimeStyle.H24 -> true; TimeStyle.H12 -> false }
        return SimpleDateFormat(if (is24) "HH:mm" else "h:mm a", locale).apply { timeZone = zone }.format(Date(value))
    }
}
