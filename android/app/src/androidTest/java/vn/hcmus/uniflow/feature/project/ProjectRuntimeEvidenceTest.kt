package vn.hcmus.uniflow.feature.project

import android.graphics.Bitmap
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import vn.hcmus.uniflow.MainActivity
import vn.hcmus.uniflow.R
import vn.hcmus.uniflow.core.firebase.FirebaseServices
import vn.hcmus.uniflow.feature.project.data.FirebaseProjectRepository
import vn.hcmus.uniflow.feature.project.domain.TaskStatus
import java.io.File
import java.util.UUID

/** Real MainActivity + Auth/Firestore/Functions Emulator. Only run on an isolated AVD. */
@RunWith(AndroidJUnit4::class)
class ProjectRuntimeEvidenceTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()
    private val instrumentation get() = InstrumentationRegistry.getInstrumentation()
    private fun label(id: Int) = compose.activity.getString(id)
    private fun waitFor(matcher: SemanticsMatcher) {
        compose.waitUntil(90_000) { runCatching { compose.onAllNodes(matcher).fetchSemanticsNodes().isNotEmpty() }.getOrDefault(false) }
    }
    private fun click(id: Int) { waitFor(hasText(label(id))); compose.onNodeWithText(label(id)).performClick() }
    private fun capture(name: String) {
        compose.waitForIdle()
        val directory = File(instrumentation.targetContext.getExternalFilesDir(null), "pr16-evidence").apply { mkdirs() }
        val screenshot = requireNotNull(instrumentation.uiAutomation.takeScreenshot())
        File(directory, "$name.png").outputStream().use { assertTrue(screenshot.compress(Bitmap.CompressFormat.PNG, 100, it)) }
        screenshot.recycle()
    }
    private fun preference(key: String, value: String) {
        waitFor(hasTestTag("setting-$key"))
        compose.onNodeWithTag("setting-$key").performScrollTo().performClick()
        compose.onNodeWithTag("pref-$key-$value").performScrollTo().performClick()
    }
    @Test fun realProjectSettingsAndAccountIsolation() {
        assertTrue("This fixture must never target Cloud", FirebaseServices.usesEmulator)
        instrumentation.runOnMainSync { AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags("en")) }
        val auth = FirebaseServices.authRepository
        File(instrumentation.targetContext.getExternalFilesDir(null), "pr16-evidence").deleteRecursively()
        auth.signOut()
        waitFor(hasTestTag("auth-email"))
        val email = "review-${UUID.randomUUID()}@example.test"
        val password = "Review-local-123!"
        runBlocking { auth.signUp(email, password) }
        val uid = requireNotNull(auth.currentUid())
        val repository = FirebaseProjectRepository(FirebaseServices.firestore, FirebaseServices.functions)
        val projectId = UUID.randomUUID().toString()
        val projectTitle = "UniFlow review demo"
        runBlocking {
            suspend fun command(action: String, payload: Map<String, Any?>) = repository.command(action, projectId, payload, UUID.randomUUID().toString())
            command("createProject", mapOf("title" to projectTitle, "description" to "Synthetic local fixture for PR review", "courseId" to null, "deadlineAt" to System.currentTimeMillis() + 7 * 86400000L))
            val milestone = command("saveMilestone", mapOf("title" to "P0 acceptance", "dueAt" to System.currentTimeMillis() + 3 * 86400000L))
            TaskStatus.entries.forEach { status -> command("saveTask", mapOf("title" to "Review ${status.name}", "description" to "Local demo task", "status" to status.name,
                "priority" to "MEDIUM", "assigneeUid" to uid, "milestoneId" to milestone["id"], "dueAt" to System.currentTimeMillis() + 86400000L,
                "estimatedHours" to 2.0, "checklist" to listOf(mapOf("title" to "Verify permissions", "done" to false)))) }
        }
        waitFor(hasText(projectTitle)); capture("project-list")
        compose.onNodeWithText(projectTitle).performClick()
        waitFor(hasText(label(R.string.project_overview))); capture("project-overview")
        click(R.string.project_board)
        waitFor(hasText("Review TODO")); capture("project-kanban-todo")
        compose.onNodeWithText("Review TODO").performClick()
        waitFor(hasText(label(R.string.project_recent_history))); capture("project-task-detail")
        click(R.string.project_update_task)
        waitFor(hasTestTag("task-title")); capture("project-task-editor")
        click(R.string.common_cancel)
        click(R.string.project_board)
        listOf(R.string.status_in_progress to "IN_PROGRESS", R.string.status_review to "REVIEW", R.string.status_done to "DONE", R.string.status_blocked to "BLOCKED").forEach { (id, status) ->
            compose.onNode(hasText("${label(id)} 1") and hasClickAction()).performScrollTo().performClick()
            waitFor(hasText("Review $status")); capture("project-kanban-${status.lowercase()}")
        }
        click(R.string.project_milestones)
        waitFor(hasText("P0 acceptance")); capture("project-milestones")
        compose.onNodeWithTag("open-settings").performClick()
        preference("theme", "LIGHT")
        waitFor(hasTestTag("setting-theme")); capture("settings-en-light")
        preference("date", "ISO"); preference("time", "H12")
        compose.onNodeWithTag("setting-date").performScrollTo()
        capture("settings-formats")
        preference("theme", "DARK")
        compose.onNodeWithTag("setting-theme").performScrollTo()
        capture("settings-en-dark")
        preference("language", "vi")
        waitFor(hasText("Ngôn ngữ")); capture("settings-vi-dark")
        compose.activityRule.scenario.recreate()
        waitFor(hasTestTag("setting-date"))
        compose.onNodeWithText(label(R.string.settings_iso)).assertExists()
        preference("language", "en")
        waitFor(hasText("Language"))
        compose.onNodeWithTag("setting-account").performScrollTo().performClick()
        waitFor(hasText(email)); capture("settings-account")
        click(R.string.settings_sign_out)
        waitFor(hasText(label(R.string.settings_sign_out_title)))
        click(R.string.settings_sign_out)
        compose.waitUntil(90_000) { auth.currentUid() == null }
        // Mount the signed-out UI before changing UID so a previous workspace cannot survive.
        waitFor(hasText(label(R.string.auth_welcome)))
        runBlocking { auth.signUp("other-${UUID.randomUUID()}@example.test", password) }
        waitFor(hasText(label(R.string.project_empty_title)))
        compose.onAllNodesWithText(projectTitle).assertCountEquals(0)
        capture("project-other-account-empty")
        auth.signOut()
        waitFor(hasText(label(R.string.auth_welcome)))
        runBlocking { auth.signIn(email, password) }
        waitFor(hasText(projectTitle))
        assertEquals(uid, auth.currentUid())
    }
}
