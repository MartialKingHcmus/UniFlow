package vn.hcmus.uniflow.feature.learning.ui.viewmodel

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import vn.hcmus.uniflow.feature.learning.data.datasource.local.mock.MockSeed
import vn.hcmus.uniflow.feature.learning.data.datasource.local.mock.MockSession
import vn.hcmus.uniflow.feature.learning.data.repository.FakeBehavior
import vn.hcmus.uniflow.feature.learning.data.repository.FakeCourseRepository
import vn.hcmus.uniflow.feature.learning.data.repository.FakeDocumentRepository
import vn.hcmus.uniflow.feature.learning.data.repository.FakeLearningRepository
import vn.hcmus.uniflow.feature.learning.domain.model.CourseItem
import vn.hcmus.uniflow.feature.learning.domain.model.LearningErrorCode
import vn.hcmus.uniflow.feature.learning.domain.model.Semester
import vn.hcmus.uniflow.feature.learning.domain.repository.CourseRepository
import vn.hcmus.uniflow.feature.learning.domain.usecase.GetCourseSummariesUseCase
import vn.hcmus.uniflow.feature.learning.domain.usecase.GetSemestersUseCase
import vn.hcmus.uniflow.feature.learning.ui.state.MyCoursesEffect
import vn.hcmus.uniflow.feature.learning.ui.state.MyCoursesEmptyReason
import vn.hcmus.uniflow.feature.learning.ui.state.MyCoursesUiEvent
import vn.hcmus.uniflow.feature.learning.ui.state.MyCoursesUiState

class MyCoursesViewModelTest {

    @After
    fun tearDown() {
        MockSession.reset()
    }

    private fun createViewModel(
        behaviorProvider: () -> FakeBehavior = { FakeBehavior(delayMs = 0L) },
        courseRepository: CourseRepository = FakeCourseRepository(behaviorProvider = behaviorProvider),
        scope: CoroutineScope,
    ): MyCoursesViewModel {
        val docRepo = FakeDocumentRepository(behaviorProvider = behaviorProvider)
        val learningRepo = FakeLearningRepository(behaviorProvider = behaviorProvider)
        return MyCoursesViewModel(
            getSemestersUseCase = GetSemestersUseCase(courseRepository),
            getCourseSummariesUseCase = GetCourseSummariesUseCase(
                courseRepository = courseRepository,
                documentRepository = docRepo,
                learningRepository = learningRepo,
            ),
            showMockBanner = true,
            searchDebounceMs = 0L,
            externalScope = scope,
        )
    }

    @Test
    fun `starts in Loading state and transitions to Success once gate completes`() = runBlocking {
        val gate = CompletableDeferred<Unit>()
        val gatedCourseRepo = object : CourseRepository {
            override fun observeSemesters(): Flow<Result<List<Semester>>> = flow {
                gate.await()
                emit(Result.success(MockSeed.semesters))
            }

            override fun observeCoursesBySemester(semesterId: String): Flow<Result<List<CourseItem>>> =
                FakeCourseRepository(behaviorProvider = { FakeBehavior(delayMs = 0L) })
                    .observeCoursesBySemester(semesterId)
        }

        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        try {
            val viewModel = createViewModel(courseRepository = gatedCourseRepo, scope = scope)
            assertTrue(viewModel.uiState.value is MyCoursesUiState.Loading)

            gate.complete(Unit)

            val success = viewModel.uiState.value as MyCoursesUiState.Success
            assertEquals("sem_2025_2026_1", success.selectedSemesterId)
            assertEquals(4, success.courses.size)
            assertTrue(success.showMockBanner)
        } finally {
            scope.cancel()
        }
    }

    @Test
    fun `switching semester shows Empty for semester without courses and Success when switching back`() = runBlocking {
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        try {
            val viewModel = createViewModel(scope = scope)
            assertTrue(viewModel.uiState.value is MyCoursesUiState.Success)

            viewModel.onEvent(MyCoursesUiEvent.SelectSemester("sem_2025_2026_2"))
            val empty = viewModel.uiState.value as MyCoursesUiState.Empty
            assertEquals("sem_2025_2026_2", empty.selectedSemesterId)
            assertEquals(MyCoursesEmptyReason.NO_ENROLLED_COURSES, empty.reason)

            viewModel.onEvent(MyCoursesUiEvent.SelectSemester("sem_2025_2026_1"))
            val restored = viewModel.uiState.value as MyCoursesUiState.Success
            assertEquals(4, restored.courses.size)
        } finally {
            scope.cancel()
        }
    }

    @Test
    fun `search filters courses and shows Empty NO_SEARCH_RESULTS when nothing matches`() = runBlocking {
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        try {
            val viewModel = createViewModel(scope = scope)

            viewModel.onEvent(MyCoursesUiEvent.SearchQueryChanged("di dong"))
            val filtered = viewModel.uiState.value as MyCoursesUiState.Success
            assertEquals(listOf("course_csc13009"), filtered.courses.map { it.course.courseId })

            viewModel.onEvent(MyCoursesUiEvent.SearchQueryChanged("Không tồn tại"))
            val noMatch = viewModel.uiState.value as MyCoursesUiState.Empty
            assertEquals(MyCoursesEmptyReason.NO_SEARCH_RESULTS, noMatch.reason)

            viewModel.onEvent(MyCoursesUiEvent.ClearSearch)
            val cleared = viewModel.uiState.value as MyCoursesUiState.Success
            assertEquals(4, cleared.courses.size)
        } finally {
            scope.cancel()
        }
    }

    @Test
    fun `error state recovers to Success on Retry`() = runBlocking {
        var behavior = FakeBehavior(failLoad = true, delayMs = 0L)
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        try {
            val viewModel = createViewModel(behaviorProvider = { behavior }, scope = scope)

            val error = viewModel.uiState.value as MyCoursesUiState.Error
            assertEquals(LearningErrorCode.UNAVAILABLE, error.errorCode)

            behavior = FakeBehavior(failLoad = false, delayMs = 0L)
            viewModel.onEvent(MyCoursesUiEvent.Retry)

            val success = viewModel.uiState.value as MyCoursesUiState.Success
            assertEquals(4, success.courses.size)
        } finally {
            scope.cancel()
        }
    }

    @Test
    fun `clicking course emits NavigateToDocumentLibrary effect with courseId`() = runBlocking {
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        try {
            val viewModel = createViewModel(scope = scope)
            var captured: MyCoursesEffect? = null
            val collectorJob = launch(Dispatchers.Unconfined) {
                captured = viewModel.effects.first()
            }

            viewModel.onEvent(MyCoursesUiEvent.CourseClicked("course_csc13009"))
            collectorJob.join()

            assertEquals(
                MyCoursesEffect.NavigateToDocumentLibrary("course_csc13009"),
                captured,
            )
        } finally {
            scope.cancel()
        }
    }
}
