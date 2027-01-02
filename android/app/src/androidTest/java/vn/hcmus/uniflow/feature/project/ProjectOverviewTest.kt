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
import vn.hcmus.uniflow.feature.project.ui.InsightsPanel
import vn.hcmus.uniflow.feature.project.ui.ProjectOverview
import vn.hcmus.uniflow.feature.project.ui.ProjectList
import vn.hcmus.uniflow.feature.project.ui.ProjectSearchField
import vn.hcmus.uniflow.feature.project.ui.ProjectState

@RunWith(AndroidJUnit4::class)
class ProjectOverviewTest {
    @get:Rule val compose = createComposeRule()
    private val resources get() = InstrumentationRegistry.getInstrumentation().targetContext.resources

    @Test fun projectListGroupsOwnedAndContributedAndSearchesByCourse() {
        val owned = Project("owner", "Device lab", ownerUid = "tester", courseName = "Mobile Development", memberCount = 3)
        val joined = Project("joined", "Accessible campus", ownerUid = "other", linkedCourseName = "Interaction Design", memberCount = 5)
        val query = mutableStateOf("")
        var opened: String? = null
        compose.setContent { UniFlowTheme {
            ProjectList(ProjectState(projects = listOf(joined, owned)), "tester", query.value, { "" }) { opened = it }
        } }
        compose.onNodeWithText(resources.getString(R.string.project_yours)).assertIsDisplayed()
        compose.onNodeWithText(resources.getString(R.string.project_contributed)).assertIsDisplayed()
        compose.onNodeWithText("Mobile Development").assertIsDisplayed()
        compose.onNodeWithText(resources.getQuantityString(R.plurals.project_list_member_count, 5, 5)).assertIsDisplayed()
        compose.runOnIdle { query.value = "interaction design" }
        compose.onNodeWithText("Device lab").assertDoesNotExist()
        compose.onNodeWithText("Accessible campus").performClick()
        compose.runOnIdle { assertEquals(joined.id, opened) }
    }

    @Test fun insightWarningsOpenTheReferencedTaskMilestoneAndMemberWorkload() {
        val now = System.currentTimeMillis()
        val person = Member("one", "one@example.test", "OWNER")
        val project = Project("p")
        val milestone = Milestone("m", "Release fixture", dueAt = now + 60_000)
        val blocked = ProjectTask("blocked", "Review specimen", status = TaskStatus.BLOCKED,
            milestoneId = milestone.id, assigneeUid = person.uid, estimatedHours = 8.0)
        val identicalTitle = blocked.copy(id = "different", status = TaskStatus.TODO, estimatedHours = 0.0)
        val workspace = Workspace(project, listOf(identicalTitle, blocked), listOf(person), milestones = listOf(milestone))
        val p1 = P1Workspace(capacity = listOf(P1Record(person.uid, mapOf("availableHours" to 2))))
        val repo = object : ProjectRepository {
            override fun observeProjects(uid: String) = flowOf(listOf(project))
            override fun observeWorkspace(id: String) = flowOf(workspace)
            override suspend fun command(action: String, projectId: String, payload: Map<String, Any?>, requestId: String) =
                emptyMap<String, Any?>()
        }
        val courses = object : CourseRepository {
            override fun observeCourses(ownerUid: String) = flowOf(emptyList<CourseRef>())
        }
        val vm = ProjectViewModel(person.uid, repo, courses)
        val store = ViewModelStore().apply { put("test", vm) }
        var openedTask: ProjectTask? = null
        var openedMilestone: Milestone? = null
        try {
            compose.setContent {
                UniFlowTheme {
                    Column(Modifier.verticalScroll(rememberScrollState())) {
                        InsightsPanel(vm, ProjectState(p1 = p1), workspace, now, { openedTask = it }, { openedMilestone = it })
                    }
                }
            }
            compose.onNodeWithText(resources.getString(R.string.p1_risk_blocked, blocked.title, 1)).performScrollTo().performClick()
            compose.onNodeWithText(resources.getString(R.string.p1_risk_milestone, milestone.title, 2)).performScrollTo().performClick()
            compose.runOnIdle {
                assertEquals(blocked.id, openedTask?.id)
                assertEquals(milestone.id, openedMilestone?.id)
            }
            compose.onNodeWithText(resources.getString(R.string.p1_risk_capacity, person.email, 1)).performScrollTo().performClick()
            compose.onNodeWithText(resources.getString(R.string.project_workload_member, person.email)).assertIsDisplayed()
        } finally {
            store.clear()
        }
    }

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
            compose.onNodeWithText(resources.getString(R.string.project_task_activity)).performClick().assertIsSelected()
            compose.onNodeWithText(todo.description).assertDoesNotExist()
            compose.onNodeWithText(resources.getString(R.string.project_task_no_activity)).assertIsDisplayed()
            compose.onNodeWithText(resources.getString(R.string.project_task_details)).performClick().assertIsSelected()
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
