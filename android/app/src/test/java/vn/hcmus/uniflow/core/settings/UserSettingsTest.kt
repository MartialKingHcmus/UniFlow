package vn.hcmus.uniflow.core.settings

import org.junit.Assert.*
import org.junit.Test
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

class UserSettingsTest {
    private val utc = TimeZone.getTimeZone("UTC")
    private fun instant(hour: Int, minute: Int = 5) = Calendar.getInstance(utc).apply {
        clear(); set(2026, Calendar.DECEMBER, 13, hour, minute)
    }.timeInMillis
    @Test fun defaultsUseFrostedLightAndEnableAllProjectNotifications() {
        val settings = UserSettings()
        assertEquals(ThemeMode.LIGHT, settings.theme)
        assertEquals(AppearanceStyle.FROSTED, settings.appearance)
        assertTrue(settings.notifyTaskAssignments)
        assertTrue(settings.notifyTaskDue)
        assertTrue(settings.notifyProjectJoinRequests)
        assertTrue(settings.notifyOwnedTaskChanges)
        assertEquals(15, settings.meetingReminderMinutes)
    }
    @Test fun explicitDateFormatsAreUnambiguous() {
        val modes = mapOf(DateStyle.DAY_FIRST to "13/12/2026", DateStyle.MONTH_FIRST to "12/13/2026", DateStyle.ISO to "2026-12-13")
        for ((style, expected) in modes) {
            val formatter = UserDateFormatter(UserSettings(date = style, time = TimeStyle.H24), Locale.US, false, utc)
            assertEquals("$expected · 20:05", formatter.dateTime(instant(20)))
        }
    }
    @Test fun twelveHourClockHandlesMidnightAndNoon() {
        val f = UserDateFormatter(UserSettings(date = DateStyle.ISO, time = TimeStyle.H12), Locale.US, true, utc)
        assertEquals("2026-12-13 · 12:00 AM", f.dateTime(instant(0, 0)))
        assertEquals("2026-12-13 · 12:00 PM", f.dateTime(instant(12, 0)))
    }
    @Test fun systemClockAndExplicitOverrideAreIndependent() {
        val settings = UserSettings(date = DateStyle.ISO)
        assertTrue(UserDateFormatter(settings, Locale.US, true, utc).dateTime(instant(20)).endsWith("20:05"))
        assertTrue(UserDateFormatter(settings, Locale.US, false, utc).dateTime(instant(20)).endsWith("8:05 PM"))
        assertTrue(UserDateFormatter(settings.copy(time = TimeStyle.H24), Locale.US, false, utc).dateTime(instant(20)).endsWith("20:05"))
    }
    @Test fun timezoneAppliesToTheDisplayedDayWithoutChangingTheTimestamp() {
        val moment = instant(20)
        val f = UserDateFormatter(UserSettings(date = DateStyle.ISO, time = TimeStyle.H24), Locale.US, true, TimeZone.getTimeZone("Asia/Ho_Chi_Minh"))
        assertEquals("2026-12-14 · 03:05", f.dateTime(moment))
        assertEquals("", f.dateTime(null))
        assertEquals(instant(20), moment)
    }
    @Test fun appearanceDefaultsAndInvalidStoredValuesRemainIndependentOfBrightness() {
        val current = UserSettings(theme = ThemeMode.DARK, reduceMotion = true)
        assertEquals(AppearanceStyle.FROSTED, current.appearance)
        assertEquals(AppearanceStyle.FROSTED, enumValue("future-style", AppearanceStyle.FROSTED))
        assertEquals(ThemeMode.DARK, current.copy(appearance = AppearanceStyle.CLASSIC).theme)
        assertTrue(current.copy(appearance = AppearanceStyle.CLASSIC).reduceMotion)
    }
    @Test fun futureOrInvalidStoredValuesFallBackSafely() {
        assertEquals(ThemeMode.SYSTEM, enumValue("unknown", ThemeMode.SYSTEM))
        assertEquals(DisplayDensity.COMPACT, enumValue(null, DisplayDensity.COMPACT))
        assertEquals(ThemeMode.DARK, enumValue("DARK", ThemeMode.SYSTEM))
    }
}
