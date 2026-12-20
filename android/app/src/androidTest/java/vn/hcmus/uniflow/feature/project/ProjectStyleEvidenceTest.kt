package vn.hcmus.uniflow.feature.project

import android.graphics.Bitmap
import android.os.Build
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.runBlocking
import org.junit.*
import org.junit.runner.RunWith
import vn.hcmus.uniflow.MainActivity
import vn.hcmus.uniflow.UniFlowApplication
import vn.hcmus.uniflow.R
import vn.hcmus.uniflow.core.firebase.FirebaseServices
import vn.hcmus.uniflow.core.settings.ThemeMode
import vn.hcmus.uniflow.feature.project.data.FirebaseProjectRepository
import java.io.File
import java.util.Calendar
import java.util.UUID

/** Real screens and local callable fixtures. Theme/locale automation runs only on an AVD. */
@RunWith(AndroidJUnit4::class)
class ProjectStyleEvidenceTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()
    private val instrumentation get() = InstrumentationRegistry.getInstrumentation()
    private val preferences get() = (instrumentation.targetContext.applicationContext as UniFlowApplication).settings
    private fun label(id: Int) = compose.activity.getString(id)
    private fun waitFor(matcher: SemanticsMatcher) {
        compose.waitUntil(60_000) { runCatching { compose.onAllNodes(matcher).fetchSemanticsNodes().isNotEmpty() }.getOrDefault(false) }
    }
    private fun tab(id: Int) {
        val key = when (id) {
            R.string.project_overview -> "overview"; R.string.project_board -> "board"; R.string.p1_delivery -> "delivery"
            R.string.project_members -> "members"; R.string.project_milestones -> "milestones"; R.string.p1_planning -> "planning"
            R.string.p1_meetings -> "meetings"; R.string.p1_insights -> "insights"; else -> error("Unknown Project tab")
        }
        if (compose.onAllNodesWithTag("project-tab-$key").fetchSemanticsNodes().isEmpty())
            compose.onNodeWithTag("project-tools-menu").performClick()
        compose.onNodeWithTag("project-tab-$key").performClick()
    }
    private fun screenshot(name: String) {
        compose.waitForIdle()
        val dir = File(instrumentation.targetContext.getExternalFilesDir(null), "p1-style-evidence").apply { mkdirs() }
        val bitmap = requireNotNull(instrumentation.uiAutomation.takeScreenshot())
        File(dir, "$name.png").outputStream().use { Assert.assertTrue(bitmap.compress(Bitmap.CompressFormat.PNG, 100, it)) }
        bitmap.recycle()
    }
    private fun choose(key: String, value: String) {
        compose.onNodeWithTag("setting-$key").performScrollTo().performClick()
        compose.onNodeWithTag("pref-$key-$value").performScrollTo().performClick()
    }
    @Test fun referenceStyleUsesRealDataAndP1Shortcuts() {
        Assume.assumeTrue(Build.HARDWARE.contains("ranchu") || Build.HARDWARE.contains("goldfish"))
        Assert.assertTrue(FirebaseServices.usesEmulator)
        File(instrumentation.targetContext.getExternalFilesDir(null), "p1-style-evidence").deleteRecursively()
        runBlocking { preferences.setTheme(ThemeMode.LIGHT) }
        instrumentation.runOnMainSync { AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags("en")) }
        val auth = FirebaseServices.authRepository
        auth.signOut(); waitFor(hasTestTag("auth-email"))
        runBlocking { auth.signUp("nam-demo-${UUID.randomUUID().toString().take(8)}@example.test", "Local-test-123!") }
        val uid = requireNotNull(auth.currentUid())
        val repo = FirebaseProjectRepository(FirebaseServices.firestore, FirebaseServices.functions)
        val pid = UUID.randomUUID().toString()
        runBlocking {
            suspend fun command(action: String, payload: Map<String, Any?>) = repo.command(action, pid, payload, UUID.randomUUID().toString())
            command("createProject", mapOf("title" to "Semester workspace", "description" to "A shared space for our next release.", "courseId" to null, "deadlineAt" to System.currentTimeMillis() + 7 * 86400000L))
            val milestone = command("saveMilestone", mapOf("title" to "First review", "dueAt" to System.currentTimeMillis() + 5 * 86400000L))
            val tasks = listOf("Sketch the project flow" to "TODO", "Build the workspace" to "IN_PROGRESS", "Agree on the scope" to "DONE", "Review upload permissions" to "BLOCKED")
            tasks.forEach { (title, status) -> command("saveTask", mapOf("title" to title, "description" to "Synthetic local test task", "status" to status, "priority" to "MEDIUM",
                "assigneeUid" to uid, "milestoneId" to milestone["id"], "dueAt" to System.currentTimeMillis() + 3 * 86400000L, "estimatedHours" to 2.0, "checklist" to emptyList<Any>())) }
            command("saveCapacity", mapOf("version" to 0, "skills" to listOf("Kotlin", "Design"), "availableHours" to 12.0))
            val start = Calendar.getInstance().apply { add(Calendar.DAY_OF_MONTH, 1); set(Calendar.HOUR_OF_DAY, 16); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0) }.timeInMillis
            val poll = command("savePoll", mapOf("version" to 0, "title" to "Weekly check-in", "options" to listOf(mapOf("startAt" to start, "endAt" to start + 1800000))))
            command("confirmMeeting", mapOf("pollId" to poll["id"], "version" to 1, "optionIndex" to 0, "meetUrl" to ""))
            command("saveResource", mapOf("version" to 0, "title" to "Design notes", "url" to "https://github.com/MartialKingHcmus/UniFlow", "taskId" to null))
        }
        waitFor(hasText("Semester workspace")); screenshot("workspace-list-light")
        // The circular search action must expose a usable filter, not be decorative.
        compose.onNodeWithContentDescription(label(R.string.project_search)).performClick()
        compose.onNode(hasSetTextAction() and hasText(label(R.string.project_search))).performTextInput("No matching workspace")
        compose.onNodeWithText(label(R.string.project_search_empty)).assertIsDisplayed()
        compose.onNode(hasSetTextAction() and hasText(label(R.string.project_search))).performTextClearance()
        compose.onNodeWithText("Semester workspace").performClick()
        waitFor(hasText("25%")); screenshot("workspace-overview-light")
        compose.onNodeWithTag("project-tool-planning").performScrollTo().performClick()
        waitFor(hasText(label(R.string.p1_analyze)))
        compose.onNodeWithText(label(R.string.p1_analyze)).assertIsDisplayed(); screenshot("planning-light")
        compose.onNode(hasSetTextAction() and hasText(label(R.string.p1_source))).performTextInput("Assignment draft kept locally")
        compose.runOnUiThread {
            (compose.activity.getSystemService(android.content.Context.INPUT_METHOD_SERVICE) as android.view.inputmethod.InputMethodManager)
                .hideSoftInputFromWindow(compose.activity.window.decorView.windowToken, 0)
        }
        tab(R.string.p1_meetings)
        waitFor(hasText(label(R.string.project_confirmed_calendar))); screenshot("meetings-light")
        compose.onNodeWithContentDescription(label(R.string.project_previous_month)).assertIsDisplayed()
        compose.onNodeWithContentDescription(label(R.string.project_next_month)).performClick()
        compose.onNodeWithContentDescription(label(R.string.project_previous_month)).performClick()
        tab(R.string.p1_planning)
        compose.onNode(hasSetTextAction() and hasText(label(R.string.p1_source))).assertTextContains("Assignment draft kept locally")
        tab(R.string.p1_insights)
        compose.onNodeWithText(label(R.string.p1_workload)).performScrollTo(); screenshot("insights-light")
        tab(R.string.p1_delivery)
        waitFor(hasText("Design notes")); screenshot("delivery-light")
        tab(R.string.project_board)
        waitFor(hasText("Sketch the project flow")); screenshot("board-light")
        tab(R.string.project_overview)
        compose.onNodeWithTag("open-settings").performClick()
        choose("theme", "DARK")
        waitFor(hasText(label(R.string.settings_dark)))
        compose.onNodeWithTag("settings-back").performClick()
        waitFor(hasText("25%")); screenshot("workspace-overview-dark")
        compose.onNodeWithTag("open-settings").performClick()
        choose("language", "vi")
        waitFor(hasText("Ngôn ngữ"))
        compose.onNodeWithTag("settings-back").performClick()
        compose.onNodeWithTag("project-tool-planning").performScrollTo().performClick()
        waitFor(hasText(label(R.string.p1_analyze))); screenshot("planning-vi-dark")
        // Leave the isolated AVD in a predictable state for existing regression classes.
        instrumentation.runOnMainSync { AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags("en")) }
        runBlocking { preferences.setTheme(ThemeMode.LIGHT) }
        waitFor(hasText(label(R.string.project_all)))
        compose.onNodeWithText(label(R.string.project_all)).performClick()
        // Moving the signed-in header must preserve Settings on the other root routes.
        compose.onNodeWithContentDescription(label(R.string.nav_academic)).performClick()
        compose.onAllNodesWithTag("open-settings").assertCountEquals(1)
        compose.onNodeWithTag("open-settings").performClick()
        waitFor(hasTestTag("setting-theme"))
        compose.onNodeWithTag("settings-back").performClick()
        compose.onNodeWithContentDescription(label(R.string.nav_project)).performClick()
    }
}
