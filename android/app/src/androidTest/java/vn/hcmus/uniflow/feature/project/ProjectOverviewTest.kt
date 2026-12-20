package vn.hcmus.uniflow.feature.project

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import androidx.lifecycle.ViewModelStore
import kotlinx.coroutines.flow.flowOf
import vn.hcmus.uniflow.core.model.CourseRef
import vn.hcmus.uniflow.core.model.CourseRepository
import vn.hcmus.uniflow.feature.project.data.ProjectRepository
import vn.hcmus.uniflow.feature.project.ui.ProjectScreen
import vn.hcmus.uniflow.feature.project.ui.ProjectViewModel
import vn.hcmus.uniflow.feature.project.widget.WidgetTaskTarget
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import vn.hcmus.uniflow.R
import vn.hcmus.uniflow.core.designsystem.theme.UniFlowTheme
import vn.hcmus.uniflow.core.model.ProjectDocument
import vn.hcmus.uniflow.feature.project.domain.*
import vn.hcmus.uniflow.feature.project.ui.ProjectFilesState
import vn.hcmus.uniflow.feature.project.ui.ProjectOverview
import vn.hcmus.uniflow.feature.project.ui.ProjectSearchField
import vn.hcmus.uniflow.feature.project.ui.ProjectState

@RunWith(AndroidJUnit4::class)
class ProjectOverviewTest {
    @get:Rule val compose = createComposeRule()
    private val resources get() = InstrumentationRegistry.getInstrumentation().targetContext.resources

    @Test fun overviewCountsLinkedFileOnlyOnceAndShowsUpcomingMeetingAndTask() {
        val now = 1_786_536_000_000L // Wednesday UTC
        val assignee = Member("one", "one@example.test", "OWNER")
        val task = ProjectTask("due", "Check fixture", status = TaskStatus.REVIEW, assigneeUid = assignee.uid,
            dueAt = now, estimatedHours = 3.0)
        val ready = ProjectDocument("linked", "notes.txt", "text/plain", 12, "", "", "READY", assignee.uid)
        val files = ProjectFilesState(listOf(ready, ready.copy(id = "pending", status = "PENDING")), loading = false)
        val state = ProjectState(p1 = P1Workspace(
            meetings = listOf(
                P1Record("past", mapOf("title" to "Previous sync", "startAt" to now - 1)),
                P1Record("future", mapOf("title" to "Sprint sync", "startAt" to now + 3_600_000))
            ),
            resources = listOf(
                P1Record("reference", mapOf("documentId" to ready.id)),
                P1Record("link", mapOf("url" to "https://example.com"))
            )
        ), p1Loading = false)
        var selected: ProjectTask? = null
        compose.setContent {
            UniFlowTheme {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    ProjectOverview(Workspace(Project("p"), listOf(task), listOf(assignee)), state, files, now,
                        dateText = { "01:00" }, openSection = {}, openTask = { selected = it })
                }
            }
        }
        compose.onNodeWithText("Sprint sync", substring = true).assertExists()
        compose.onNodeWithText("Previous sync", substring = true).assertDoesNotExist()
        compose.onNodeWithText(resources.getQuantityString(R.plurals.project_asset_total, 2, 2)).assertExists()
        compose.onNodeWithText("Check fixture").performScrollTo().performClick()
        compose.runOnIdle { assertEquals(task, selected) }
    }

    @Test fun widgetTaskOpensTheRegularProjectTaskDetails() {
        val project = Project("project-1", title = "Fixture project")
        val todo = ProjectTask("task-1", title = "Bring the sprint notes", description = "Notes for the meeting")
        val workspace = Workspace(project, listOf(todo), listOf(Member("tester", "", "MEMBER")))
        val repository = object : ProjectRepository {
            override fun observeProjects(uid: String) = flowOf(listOf(project))
            override fun observeWorkspace(id: String) = flowOf(workspace)
            override suspend fun command(action: String, projectId: String, payload: Map<String, Any?>, requestId: String) =
                emptyMap<String, Any?>()
        }
        val courses = object : CourseRepository {
            override fun observeCourses(ownerUid: String) = flowOf(emptyList<CourseRef>())
        }
        val store = ViewModelStore()
        val vm = ProjectViewModel("tester", repository, courses)
        store.put("test", vm)
        val target = WidgetTaskTarget("tester", project.id, todo.id)
        val input = mutableStateOf<WidgetTaskTarget?>(target)
        try {
            compose.setContent {
                UniFlowTheme { ProjectScreen(vm, widgetTask = input.value, widgetTaskHandled = { input.value = null }) }
            }
            compose.waitUntil(10_000) { input.value == null }
            compose.onNodeWithText(todo.description).assertIsDisplayed()
        } finally {
            store.clear()
        }
    }

    @Test fun searchRequestFocusesFieldAndAcceptsInputImmediately() {
        val request = mutableIntStateOf(0)
        val query = mutableStateOf("")
        compose.setContent {
            UniFlowTheme {
                ProjectSearchField(query.value, { query.value = it }, R.string.project_search, request.intValue, close = {})
            }
        }
        compose.runOnIdle { request.intValue++ }
        compose.onNode(hasSetTextAction()).assertIsFocused().performTextInput("Sprint")
        compose.runOnIdle { assertEquals("Sprint", query.value) }
    }
}
