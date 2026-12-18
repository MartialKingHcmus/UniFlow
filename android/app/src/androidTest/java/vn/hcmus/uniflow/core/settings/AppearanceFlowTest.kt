package vn.hcmus.uniflow.core.settings

import android.graphics.Bitmap
import android.graphics.Color
import android.os.Build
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
import vn.hcmus.uniflow.core.firebase.FirebaseServices
import java.io.File
import java.util.UUID

/** Shared appearance and settings regressions run on an isolated AVD, never Nam's phone. */
@RunWith(AndroidJUnit4::class)
class AppearanceFlowTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()
    private val instrumentation get() = InstrumentationRegistry.getInstrumentation()
    private val repository get() = (instrumentation.targetContext.applicationContext as UniFlowApplication).settings
    private lateinit var original: UserSettings
    private lateinit var language: String

    @Before fun rememberSettings() {
        Assume.assumeTrue(Build.HARDWARE.contains("ranchu") || Build.HARDWARE.contains("goldfish"))
        Assert.assertTrue(FirebaseServices.usesEmulator)
        original = runBlocking { repository.settings.first() }
        language = AppCompatDelegate.getApplicationLocales().toLanguageTags()
    }
    @After fun restoreSettings() {
        if (!::original.isInitialized) return
        runBlocking {
            repository.setAppearance(original.appearance); repository.setReduceMotion(original.reduceMotion)
            repository.setTheme(original.theme)
        }
        instrumentation.runOnMainSync { AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(language)) }
    }
    private fun waitFor(tag: String) {
        compose.waitUntil(20_000) { runCatching { compose.onAllNodesWithTag(tag).fetchSemanticsNodes().size == 1 }.getOrDefault(false) }
    }
    private fun choose(key: String, value: String) {
        waitFor("setting-$key")
        compose.onNodeWithTag("setting-$key").performScrollTo().performClick()
        compose.onNodeWithTag("pref-$key-$value").performScrollTo().performClick()
        compose.waitForIdle()
    }
    private fun screenshot(name: String) {
        compose.waitForIdle()
        val directory = File(instrumentation.targetContext.getExternalFilesDir(null), "appearance-evidence").apply { mkdirs() }
        val bitmap = requireNotNull(instrumentation.uiAutomation.takeScreenshot())
        val rootPage = name.substringBefore('-') in setOf("project", "academic", "learning", "performance", "career")
        if (rootPage && (name.endsWith("frosted-light") || name.endsWith("frosted-dark-reduced"))) {
            val top = bitmap.getPixel(2, 2)
            val bottom = bitmap.getPixel(2, bitmap.height - 2)
            Assert.assertTrue("Frosted must paint behind the status bar after theme recreation", top != Color.WHITE && top != Color.BLACK)
            Assert.assertTrue("Frosted dock must extend behind the navigation area",
                Color.red(bottom) < 55 && Color.green(bottom) < 55 && Color.blue(bottom) < 55)
        }
        File(directory, "$name.png").outputStream().use { Assert.assertTrue(bitmap.compress(Bitmap.CompressFormat.PNG, 100, it)) }
        bitmap.recycle()
    }
    private fun visit(route: String, suffix: String) {
        compose.onNodeWithTag("nav-$route").performClick().assertIsSelected()
        waitFor("open-settings")
        compose.onAllNodesWithTag("open-settings").assertCountEquals(1)
        if (route == "learning") compose.waitUntil(20_000) {
            compose.onAllNodesWithContentDescription("Đang tải thông tin môn học").fetchSemanticsNodes().isEmpty()
        }
        screenshot("$route-$suffix")
        compose.onNodeWithTag("open-settings").performClick()
        waitFor("setting-appearance")
        compose.onNodeWithTag("settings-back").performClick()
    }

    @Test fun sharedStyleWorksAcrossRoutesAndPersistsWithoutChangingBrightness() {
        File(instrumentation.targetContext.getExternalFilesDir(null), "appearance-evidence").deleteRecursively()
        runBlocking {
            repository.setAppearance(AppearanceStyle.FROSTED); repository.setTheme(ThemeMode.LIGHT)
            repository.setReduceMotion(false)
        }
        instrumentation.runOnMainSync { AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags("en")) }
        val auth = FirebaseServices.authRepository
        runBlocking { auth.signUp("appearance-${UUID.randomUUID().toString().take(8)}@example.test", "Local-test-123!") }
        waitFor("nav-project")
        listOf("project", "academic", "learning", "performance", "career").forEach { visit(it, "frosted-light") }
        compose.onNodeWithTag("nav-project").performClick()
        compose.onNodeWithTag("open-settings").performClick()
        val beforeStyleChange = compose.activity
        choose("appearance", "CLASSIC")
        compose.waitUntil { runBlocking { repository.settings.first() }.appearance == AppearanceStyle.CLASSIC }
        Assert.assertSame("Visual style must not recreate the Activity", beforeStyleChange, compose.activity)
        Assert.assertEquals(ThemeMode.LIGHT, runBlocking { repository.settings.first() }.theme)
        compose.onNodeWithTag("setting-reduce-motion").performScrollTo().performClick().assertIsOn()
        compose.waitUntil { runBlocking { repository.settings.first() }.reduceMotion }
        compose.activityRule.scenario.recreate()
        waitFor("setting-appearance")
        compose.onNodeWithTag("setting-reduce-motion").performScrollTo().assertIsOn()
        Assert.assertEquals(AppearanceStyle.CLASSIC, runBlocking { repository.settings.first() }.appearance)
        compose.onNodeWithTag("settings-back").performClick()
        screenshot("project-classic-light")
        compose.onNodeWithTag("open-settings").performClick()
        choose("appearance", "FROSTED")
        screenshot("settings-frosted-light")
        choose("theme", "DARK")
        compose.waitUntil { runBlocking { repository.settings.first() }.theme == ThemeMode.DARK }
        compose.onNodeWithTag("settings-back").performClick()
        listOf("project", "academic", "learning", "performance", "career").forEach { visit(it, "frosted-dark-reduced") }
    }
}
