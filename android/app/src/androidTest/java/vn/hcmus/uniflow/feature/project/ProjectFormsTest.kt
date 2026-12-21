package vn.hcmus.uniflow.feature.project

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import vn.hcmus.uniflow.R
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import vn.hcmus.uniflow.core.designsystem.theme.UniFlowTheme
import vn.hcmus.uniflow.feature.project.domain.*
import vn.hcmus.uniflow.feature.project.ui.*

/** Real Compose form interactions on-device; never call Cloud or send test form data. */
@RunWith(AndroidJUnit4::class)
class ProjectFormsTest {
    @get:Rule val compose = createComposeRule()
    private fun text(id: Int) = InstrumentationRegistry.getInstrumentation().targetContext.getString(id)
    private val ready = ProjectState(loading = false, coursesLoading = false)

    @Test fun projectCreationSendsTheSelectedTemplate() {
        var result: Map<String, Any?>? = null
        compose.setContent { UniFlowTheme { ProjectEditor(ready, null, "owner", dismiss = {}) { _, data -> result = data } } }
        compose.onNodeWithTag("project-title").performTextInput("Flow test")
        compose.onNodeWithText(text(R.string.project_template_standard)).performScrollTo().performClick()
        compose.onNodeWithText(text(R.string.project_template_kanban)).performClick()
        compose.onNodeWithTag("form-save").performClick()
        compose.runOnIdle { assertEquals("kanban", result?.get("templateId")) }
    }

    @Test fun settingsSaveOtherEditsWhenALinkedCourseIsUnavailableAndTemplateIsLocked() {
        val project = Project("settings-project", "Initial project", ownerUid = "owner", courseId = "deleted-course",
            linkedCourseName = "Previous course", version = 5, template = ProjectTemplate.SCRUM)
        val workspace = Workspace(project, members = listOf(Member("owner", "", "OWNER")))
        var saved: Map<String, Any?>? = null
        compose.setContent {
            UniFlowTheme {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    ProjectEditor(ready.copy(workspace = workspace), project, "owner", dismiss = {}, inline = true) { _, data -> saved = data }
                }
            }
        }
        compose.onNodeWithTag("project-template-picker").assertDoesNotExist()
        compose.onNodeWithText(text(R.string.project_template_locked_after_creation)).assertExists()
        compose.onNodeWithTag("project-title").performTextReplacement("Updated project")
        compose.onNodeWithTag("project-course-name").performScrollTo().performTextInput("Capstone")
        compose.onNodeWithTag("project-settings-save").performScrollTo().assertIsEnabled().performClick()
        compose.runOnIdle {
            assertEquals("Updated project", saved?.get("title"))
            assertEquals("Capstone", saved?.get("courseName"))
            assertEquals(5, saved?.get("version"))
            assertFalse(saved?.containsKey("courseId") ?: true)
            assertFalse(saved?.containsKey("templateId") ?: true)
        }
    }

    @Test fun milestoneEditorLinksAnExistingTaskWithItsVersion() {
        val task = ProjectTask(id = "existing", title = "Test inventory search", version = 3)
        val workspace = Workspace(Project(id = "project"), tasks = listOf(task))
        var result: Map<String, Any?>? = null
        compose.setContent {
            UniFlowTheme {
                MilestoneEditor(ready.copy(workspace = workspace), Milestone(id = "new", version = 0), true, {}) {
                    result = it
                }
            }
        }
        compose.onNodeWithTag("milestone-title").performTextInput("Validate the inventory")
        compose.onNodeWithText(InstrumentationRegistry.getInstrumentation().targetContext
            .getString(R.string.project_milestone_link_tasks, 0)).performScrollTo().performClick()
        compose.onNodeWithText(task.title).performScrollTo().performClick().assertIsOn()
        compose.onNodeWithTag("form-save").performClick()
        compose.runOnIdle {
            assertEquals(listOf(mapOf("id" to task.id, "version" to task.version, "linked" to true)), result?.get("taskLinks"))
        }
    }

    @Test fun projectRequiresVisibleNameAndBlocksOversizedDescription() {
        var saves = 0
        compose.setContent { UniFlowTheme { ProjectEditor(ready, null, "owner", dismiss = {}) { _, _ -> saves++ } } }
        compose.onNodeWithTag("form-save").assertIsNotEnabled()
        compose.onNodeWithTag("project-title").performTextInput("\u200B ")
        compose.onNodeWithTag("form-save").assertIsNotEnabled()
        compose.onNodeWithTag("project-title").performTextReplacement("Dự án Android")
        compose.onNodeWithTag("form-save").assertIsEnabled()
        compose.onNodeWithTag("project-details-toggle").performScrollTo().performClick()
        compose.onNodeWithTag("project-description").performScrollTo().performTextInput("x".repeat(4001))
        compose.onNodeWithTag("form-save").assertIsNotEnabled()
        compose.onNodeWithText(InstrumentationRegistry.getInstrumentation().targetContext.getString(R.string.input_description_limit, 4000)).assertExists()
        compose.onNodeWithTag("project-description").performTextReplacement("Mô tả hợp lệ")
        compose.onNodeWithTag("form-save").performClick()
        compose.runOnIdle { assertEquals(1, saves) }
    }
    @Test fun joinNormalizesPastedCodeAndSubmitsOnlyValidCode() {
        var sent: String? = null
        compose.setContent { UniFlowTheme { JoinEditor(ready, {}, preview = { _, result -> result(mapOf("requiresSlot" to false)) }) { code, _ -> sent = code } } }
        compose.onNodeWithTag("invite-code").performTextInput("XYZ")
        compose.onNodeWithTag("form-save").assertIsNotEnabled()
        compose.onNodeWithTag("invite-code").performTextReplacement("abcd-ef01 2345 6789")
        compose.onNodeWithTag("form-save").assertIsEnabled().performClick()
        compose.runOnIdle { assertEquals("ABCDEF0123456789", sent) }
    }
    @Test fun dirtyFormRequiresDiscardConfirmation() {
        var dismissed = 0
        compose.setContent { UniFlowTheme { ProjectEditor(ready, null, "owner", dismiss = { dismissed++ }) { _, _ -> } } }
        compose.onNodeWithTag("project-title").performTextInput("Bản nháp")
        compose.onNodeWithText(text(R.string.common_cancel)).performClick()
        compose.onNodeWithText(text(R.string.editor_discard_title)).assertExists()
        compose.onNodeWithText(text(R.string.editor_keep)).performClick()
        compose.onNodeWithTag("project-title").assertTextContains("Bản nháp")
        compose.runOnIdle { assertEquals(0, dismissed) }
    }
    @Test fun taskHoursValidateInlineAndAcceptVietnameseDecimal() {
        val project = Project(id = "p", title = "Project", ownerUid = "owner")
        val workspace = Workspace(project, members = listOf(Member("owner", "owner@example.test", "OWNER")))
        var result: Map<String, Any?>? = null
        compose.setContent { UniFlowTheme { TaskEditor(ready.copy(workspace = workspace), ProjectTask(id = "task", title = "Việc", version = 0),
            workspace, true, "owner", {}) { result = it } } }
        compose.onNodeWithTag("task-hours").performScrollTo().performTextReplacement("NaN")
        compose.onNodeWithTag("form-save").assertIsNotEnabled()
        compose.onNodeWithTag("task-hours").performTextReplacement("2,5")
        compose.onNodeWithTag("form-save").assertIsEnabled().performClick()
        compose.runOnIdle { assertEquals(2.5, result?.get("estimatedHours")) }
    }
    @Test fun busyFormDisablesInputAndPreventsDuplicateSaves() {
        val busy = mutableStateOf(false)
        var saves = 0
        compose.setContent { UniFlowTheme { ProjectEditor(ready.copy(busy = busy.value), null, "owner", dismiss = {}) { _, _ -> saves++; busy.value = true } } }
        compose.onNodeWithTag("project-title").performTextInput("Một lần")
        compose.onNodeWithTag("form-save").performClick()
        compose.onNodeWithTag("form-save").assertIsNotEnabled()
        compose.onNodeWithTag("project-title").assertIsNotEnabled()
        compose.runOnIdle { assertEquals(1, saves) }
    }
    @Test fun projectDraftSurvivesSavedStateRestoration() {
        val restoration = StateRestorationTester(compose)
        restoration.setContent { UniFlowTheme { ProjectEditor(ready, null, "owner", dismiss = {}) { _, _ -> } } }
        compose.onNodeWithTag("project-title").performTextInput("Bản nháp chưa lưu")
        restoration.emulateSavedInstanceStateRestore()
        compose.onNodeWithTag("project-title").assertTextContains("Bản nháp chưa lưu")
        compose.onNodeWithTag("form-save").assertIsEnabled()
    }
    @Test fun roleChangeDoesNotSilentlyDropManagerDraft() {
        val project = Project(id = "p", title = "Project", ownerUid = "owner")
        val task = ProjectTask(id = "task", title = "Việc", assigneeUid = "owner", version = 1)
        val workspace = Workspace(project, tasks = listOf(task), members = listOf(Member("owner", "owner@example.test", "OWNER")))
        val manager = mutableStateOf(true)
        compose.setContent { UniFlowTheme { TaskEditor(ready.copy(workspace = workspace), task,
            workspace, manager.value, "owner", {}) { fail("Changed role must prevent saving this draft") } } }
        compose.onNodeWithTag("task-title").performTextReplacement("Nội dung vừa sửa")
        compose.onNodeWithTag("form-save").assertIsEnabled()
        compose.runOnIdle { manager.value = false }
        compose.onNodeWithTag("form-save").assertIsNotEnabled()
        compose.onNodeWithText(text(R.string.editor_role_changed)).assertExists()
    }
    @Test fun changedTaskVersionBlocksStaleEditor() {
        val project = Project(id = "p", title = "Project", ownerUid = "owner")
        val task = ProjectTask(id = "task", title = "Việc", version = 1)
        val workspace = mutableStateOf(Workspace(project, tasks = listOf(task), members = listOf(Member("owner", "owner@example.test", "OWNER"))))
        compose.setContent { UniFlowTheme { TaskEditor(ready.copy(workspace = workspace.value), task,
            workspace.value, true, "owner", {}) { fail("Stale task must not save") } } }
        compose.onNodeWithTag("task-title").performTextReplacement("Bản cũ đang sửa")
        compose.onNodeWithTag("form-save").assertIsEnabled()
        compose.runOnIdle { workspace.value = workspace.value.copy(tasks = listOf(task.copy(title = "Bản mới từ nhóm", version = 2))) }
        compose.onNodeWithTag("form-save").assertIsNotEnabled()
    }
    @Test fun memberOnlyTogglesExistingChecklistWithoutRenamingServerText() {
        val project = Project(id = "p", title = "Project", ownerUid = "owner")
        // Older/server-created text may not match the new manager input policy.
        val item = ChecklistItem("\u200BLegacy item\u200B")
        val task = ProjectTask(id = "task", title = "Việc", assigneeUid = "member", checklist = listOf(item), version = 1)
        val workspace = Workspace(project, tasks = listOf(task), members = listOf(Member("member", "member@example.test", "MEMBER")))
        var result: Map<String, Any?>? = null
        compose.setContent { UniFlowTheme { TaskEditor(ready.copy(workspace = workspace), task,
            workspace, false, "member", {}) { result = it } } }
        compose.onNode(isToggleable()).performScrollTo().performClick()
        compose.onNodeWithTag("form-save").assertIsEnabled().performClick()
        compose.runOnIdle {
            assertEquals(listOf(mapOf("title" to item.title, "done" to true)), result?.get("checklist"))
            assertEquals(setOf("id", "version", "status", "checklist"), result?.keys)
        }
    }
}
