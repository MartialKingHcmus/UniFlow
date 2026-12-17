package vn.hcmus.uniflow.core.settings

import androidx.compose.ui.graphics.toPixelMap
import android.app.Activity
import android.app.Application
import android.os.Bundle
import android.view.WindowManager
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.*
import org.junit.runner.RunWith
import vn.hcmus.uniflow.MainActivity
import vn.hcmus.uniflow.UniFlowApplication
import vn.hcmus.uniflow.R
import vn.hcmus.uniflow.core.firebase.FirebaseServices

/** Uses real local preferences and locale recreation. Never submits Project forms or signs out. */
@RunWith(AndroidJUnit4::class)
class SettingsFlowTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()
    private val repository get() = (InstrumentationRegistry.getInstrumentation().targetContext.applicationContext as UniFlowApplication).settings
    private lateinit var original: UserSettings
    private lateinit var originalLanguage: String
    private val application get() = InstrumentationRegistry.getInstrumentation().targetContext.applicationContext as UniFlowApplication
    private val keepScreenAwake = object : Application.ActivityLifecycleCallbacks {
        override fun onActivityResumed(activity: Activity) {
            if (activity is MainActivity) activity.window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
        override fun onActivityCreated(activity: Activity, state: Bundle?) {}
        override fun onActivityStarted(activity: Activity) {}
        override fun onActivityPaused(activity: Activity) {}
        override fun onActivityStopped(activity: Activity) {}
        override fun onActivitySaveInstanceState(activity: Activity, state: Bundle) {}
        override fun onActivityDestroyed(activity: Activity) {}
    }
    @Before fun rememberPreferences() {
        application.registerActivityLifecycleCallbacks(keepScreenAwake)
        compose.runOnUiThread { compose.activity.window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON) }
        original = runBlocking { repository.settings.first() }
        originalLanguage = AppCompatDelegate.getApplicationLocales().toLanguageTags()
    }
    @After fun restorePreferences() {
        application.unregisterActivityLifecycleCallbacks(keepScreenAwake)
        compose.runOnUiThread { compose.activity.window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON) }
        runBlocking {
            repository.setTheme(original.theme); repository.setDensity(original.density)
            repository.setDate(original.date); repository.setTime(original.time)
        }
        InstrumentationRegistry.getInstrumentation().runOnMainSync {
            AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(originalLanguage))
        }
    }
    private fun waitFor(tag: String) {
        compose.waitUntil(15_000) { runCatching { compose.onAllNodes(hasTestTag(tag) and isEnabled()).fetchSemanticsNodes().isNotEmpty() }.getOrDefault(false) }
    }
    private fun waitForBackground(light: Boolean) {
        compose.waitUntil(15_000) {
            runCatching {
                val pixel = compose.onNodeWithTag("settings-surface").captureToImage().toPixelMap()[1, 1]
                if (light) pixel.red > 0.9f && pixel.green > 0.9f && pixel.blue > 0.9f
                else pixel.red < 0.2f && pixel.green < 0.2f && pixel.blue < 0.2f
            }.getOrDefault(false)
        }
    }
    private fun choose(key: String, value: String) {
        waitFor("setting-$key")
        compose.onNodeWithTag("setting-$key").performScrollTo().performClick()
        compose.onNodeWithTag("pref-$key-$value").performScrollTo().performClick()
    }
    @Test fun settingsPersistAndEnglishSurvivesActivityRecreation() {
        waitFor("open-settings")
        compose.onNodeWithTag("open-settings").performClick()
        choose("language", "en")
        waitFor("setting-theme")
        compose.onNodeWithText("Language").assertExists()
        choose("theme", "LIGHT")
        compose.waitUntil(10_000) { runBlocking { repository.settings.first() }.theme == ThemeMode.LIGHT }
        waitForBackground(light = true)
        choose("theme", "DARK")
        compose.waitUntil(10_000) { runBlocking { repository.settings.first() }.theme == ThemeMode.DARK }
        waitForBackground(light = false)
        choose("theme", "LIGHT")
        compose.waitUntil(10_000) { runBlocking { repository.settings.first() }.theme == ThemeMode.LIGHT }
        waitForBackground(light = true)
        choose("density", "STANDARD")
        choose("date", "ISO")
        choose("time", "H12")
        compose.waitUntil(10_000) {
            runBlocking { repository.settings.first() }.let { it.theme == ThemeMode.LIGHT && it.density == DisplayDensity.STANDARD && it.date == DateStyle.ISO && it.time == TimeStyle.H12 }
        }
        compose.activityRule.scenario.recreate()
        waitFor("setting-date")
        compose.onNodeWithText("Language").assertExists()
        compose.onNodeWithText("English").assertExists()
        compose.onNodeWithText("Year – Month – Day").assertExists()
        compose.onNodeWithText("12-hour").assertExists()
        Assert.assertEquals(ThemeMode.LIGHT, runBlocking { repository.settings.first() }.theme)
        compose.onNodeWithTag("settings-back").performClick()
        // Verify this PR's own screen; other feature packages retain their owner's presentation.
        compose.onNode(hasText("Projects") and hasClickAction()).performClick()
        compose.onAllNodesWithText("Projects").assertCountEquals(2)
    }
    @Test fun projectDraftSurvivesAppLocaleChange() {
        Assume.assumeNotNull(FirebaseServices.authRepository.currentUid())
        waitFor("open-settings")
        // Simulate a per-app language change from Android settings while a draft is open.
        compose.onNode(hasText(compose.activity.getString(R.string.nav_project)) and hasClickAction()).performClick()
        val createLabel = compose.activity.getString(R.string.project_create)
        compose.waitUntil(15_000) { compose.onAllNodesWithText(createLabel).fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithText(createLabel).performClick()
        waitFor("project-title")
        compose.onNodeWithTag("project-title").performTextInput("Unsent draft 🚀")
        val beforeChange = compose.activity
        val nextLanguage = if (originalLanguage.substringBefore(',').substringBefore('-') == "en") "vi" else "en"
        compose.runOnUiThread { AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(nextLanguage)) }
        compose.waitUntil(15_000) {
            runCatching { compose.activity !== beforeChange && compose.activity.resources.configuration.locales[0].language == nextLanguage }.getOrDefault(false)
        }
        waitFor("project-title")
        compose.onNodeWithTag("project-title").assertTextContains("Unsent draft 🚀")
        compose.onNodeWithTag("form-save").assertIsEnabled()
    }
}
