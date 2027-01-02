package vn.hcmus.uniflow.feature.academic

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import vn.hcmus.uniflow.core.model.CourseRef
import vn.hcmus.uniflow.core.model.FakeCourseRepository
import vn.hcmus.uniflow.core.model.FakeSemesterRepository
import vn.hcmus.uniflow.core.model.SemesterRef
import vn.hcmus.uniflow.feature.academic.domain.model.ClassInterval
import vn.hcmus.uniflow.feature.academic.domain.model.ClassSession
import vn.hcmus.uniflow.feature.academic.domain.model.ClassSessionDraft
import vn.hcmus.uniflow.feature.academic.domain.model.LegacyClassInterval
import vn.hcmus.uniflow.feature.academic.domain.model.TimetableSnapshot
import vn.hcmus.uniflow.feature.academic.domain.repository.TimetableRepository
import vn.hcmus.uniflow.feature.academic.ui.timetable.TimetableUiState
import vn.hcmus.uniflow.feature.academic.ui.timetable.TimetableViewModel

class TimetableViewModelTest {
    private val sem1 = SemesterRef("sem-1", "HK1 2026-2027")
    private val sem2 = SemesterRef("sem-2", "HK2 2026-2027")
    private val course1 = CourseRef("course-1", "sem-1", "Phát triển ứng dụng di động")
    private val course2 = CourseRef("course-2", "sem-2", "Công nghệ phần mềm")
    private val draft = ClassSessionDraft(
        semesterId = "sem-1",
        courseId = "course-1",
        weekday = 1,
        startMinute = 480,
        endMinute = 570,
        room = "F102",
        effectiveFrom = "2026-12-07",
        effectiveUntil = "2027-01-25",
        repeatsWeekly = true,
        timezone = "Asia/Ho_Chi_Minh",
    )

    private fun testScope(): CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)

    @Test fun staysLoadingUntilTimetableEmits() = runBlocking {
        val scope = testScope()
        try {
            val repo = FakeTimetableRepository()
            val vm = TimetableViewModel(
                uid = "uid-1",
                semesters = FakeSemesterRepository(listOf(sem1)),
                courses = FakeCourseRepository(listOf(course1)),
                timetable = repo,
                externalScope = scope,
            )
            assertTrue(vm.state.value is TimetableUiState.Loading)

            repo.snapshots.emit(TimetableSnapshot())
            val ready = vm.state.value as TimetableUiState.Ready
            assertEquals("sem-1", ready.selectedSemesterId)
            assertTrue(ready.timetable.classes.isEmpty())
        } finally {
            scope.cancel()
        }
    }

    @Test fun emitsReadyWithFirstSemesterAndSwitchesSemester() = runBlocking {
        val scope = testScope()
        try {
            val repo = FakeTimetableRepository(initial = TimetableSnapshot())
            val vm = TimetableViewModel(
                uid = "uid-1",
                semesters = FakeSemesterRepository(listOf(sem1, sem2)),
                courses = FakeCourseRepository(listOf(course1, course2)),
                timetable = repo,
                externalScope = scope,
            )
            val initial = vm.state.value as TimetableUiState.Ready
            assertEquals("sem-1", initial.selectedSemesterId)

            vm.selectSemester("sem-2")
            val switched = vm.state.value as TimetableUiState.Ready
            assertEquals("sem-2", switched.selectedSemesterId)

            vm.selectSemester("unknown-sem")
            val unchanged = vm.state.value as TimetableUiState.Ready
            assertEquals("sem-2", unchanged.selectedSemesterId)
        } finally {
            scope.cancel()
        }
    }

    @Test fun emitsErrorOnObserveFailureAndRecoversOnRetry() = runBlocking {
        val scope = testScope()
        try {
            val repo = FakeTimetableRepository()
            repo.observeError = IllegalStateException("Mất kết nối")
            val vm = TimetableViewModel(
                uid = "uid-1",
                semesters = FakeSemesterRepository(listOf(sem1)),
                courses = FakeCourseRepository(listOf(course1)),
                timetable = repo,
                externalScope = scope,
            )
            val err = vm.state.value as TimetableUiState.Error
            assertEquals("Mất kết nối", err.message)

            repo.observeError = null
            repo.emitOnNextObserve = TimetableSnapshot()
            vm.retry()
            assertTrue(vm.state.value is TimetableUiState.Ready)
        } finally {
            scope.cancel()
        }
    }

    @Test fun cancellationExceptionDoesNotBecomeErrorState() = runBlocking {
        val scope = testScope()
        try {
            val repo = FakeTimetableRepository()
            repo.observeError = CancellationException("Session cancelled")
            val vm = TimetableViewModel(
                uid = "uid-1",
                semesters = FakeSemesterRepository(listOf(sem1)),
                courses = FakeCourseRepository(listOf(course1)),
                timetable = repo,
                externalScope = scope,
            )
            assertFalse(vm.state.value is TimetableUiState.Error)
        } finally {
            scope.cancel()
        }
    }

    @Test fun validateRejectsCourseOutsideSelectedSemester() = runBlocking {
        val scope = testScope()
        try {
            val repo = FakeTimetableRepository(initial = TimetableSnapshot())
            val vm = TimetableViewModel(
                uid = "uid-1",
                semesters = FakeSemesterRepository(listOf(sem1, sem2)),
                courses = FakeCourseRepository(listOf(course1, course2)),
                timetable = repo,
                externalScope = scope,
            )
            val error = vm.validate(draft.copy(courseId = "course-2"))
            assertEquals("Môn học không thuộc học kỳ đã chọn", error)
        } finally {
            scope.cancel()
        }
    }

    @Test fun validateIncludesConflictingCourseNameAndTime() = runBlocking {
        val scope = testScope()
        try {
            val savedSession = ClassSession("cls-1", "uid-1", draft)
            val repo = FakeTimetableRepository(initial = TimetableSnapshot(classes = listOf(savedSession)))
            val vm = TimetableViewModel(
                uid = "uid-1",
                semesters = FakeSemesterRepository(listOf(sem1)),
                courses = FakeCourseRepository(listOf(course1)),
                timetable = repo,
                externalScope = scope,
            )
            val warning = vm.validate(draft.copy(startMinute = 510, endMinute = 600))
            assertNotNull(warning)
            assertTrue(warning!!.contains("Trùng lịch"))
            assertTrue(warning.contains("Phát triển ứng dụng di động"))
            assertTrue(warning.contains("08:00–09:30"))
        } finally {
            scope.cancel()
        }
    }

    @Test fun conflictWarningIncludesLegacyTitle() = runBlocking {
        val scope = testScope()
        try {
            val legacyRow = LegacyClassInterval(
                id = "legacy-1",
                title = "Lịch cũ CSC13009",
                semesterId = "sem-1",
                timezone = "Asia/Ho_Chi_Minh",
                interval = ClassInterval(1796605200_000L, 1796610600_000L), // 2026-12-07 08:00–09:30 ICT
            )
            val repo = FakeTimetableRepository(initial = TimetableSnapshot(legacy = listOf(legacyRow)))
            val vm = TimetableViewModel(
                uid = "uid-1",
                semesters = FakeSemesterRepository(listOf(sem1)),
                courses = FakeCourseRepository(listOf(course1)),
                timetable = repo,
                externalScope = scope,
            )
            val warning = vm.conflictWarning(draft)
            assertNotNull(warning)
            assertTrue(warning!!.contains("Lịch cũ CSC13009"))
        } finally {
            scope.cancel()
        }
    }

    @Test fun saveTrimsDraftFieldsCallsRepositoryAndClearsOnSuccess() = runBlocking {
        val scope = testScope()
        try {
            val repo = FakeTimetableRepository(initial = TimetableSnapshot())
            val vm = TimetableViewModel(
                uid = "uid-1",
                semesters = FakeSemesterRepository(listOf(sem1)),
                courses = FakeCourseRepository(listOf(course1)),
                timetable = repo,
                externalScope = scope,
            )
            var closed = false
            vm.save(
                draft.copy(
                    room = "  F102  ",
                    effectiveFrom = " 2026-12-07 ",
                    effectiveUntil = " 2027-01-25 ",
                    timezone = " Asia/Ho_Chi_Minh ",
                ),
                editingId = null,
            ) { closed = true }

            assertTrue(closed)
            assertEquals(1, repo.savedCalls.size)
            val (_, savedDraft, editingId) = repo.savedCalls.single()
            assertNull(editingId)
            assertEquals("F102", savedDraft.room)
            assertEquals("2026-12-07", savedDraft.effectiveFrom)
            assertEquals("2027-01-25", savedDraft.effectiveUntil)
            assertEquals("Asia/Ho_Chi_Minh", savedDraft.timezone)

            val ready = vm.state.value as TimetableUiState.Ready
            assertFalse(ready.busy)
            assertFalse(ready.mutationFailed)
            assertEquals("Đã lưu ca học", ready.message)
        } finally {
            scope.cancel()
        }
    }

    @Test fun saveBlocksConflictWithoutCallingRepository() = runBlocking {
        val scope = testScope()
        try {
            val savedSession = ClassSession("cls-1", "uid-1", draft)
            val repo = FakeTimetableRepository(initial = TimetableSnapshot(classes = listOf(savedSession)))
            val vm = TimetableViewModel(
                uid = "uid-1",
                semesters = FakeSemesterRepository(listOf(sem1)),
                courses = FakeCourseRepository(listOf(course1)),
                timetable = repo,
                externalScope = scope,
            )
            var closed = false
            vm.save(draft, editingId = null) { closed = true }

            assertFalse(closed)
            assertTrue(repo.savedCalls.isEmpty())
            val ready = vm.state.value as TimetableUiState.Ready
            assertTrue(ready.mutationFailed)
            assertTrue(ready.message.orEmpty().contains("Trùng lịch"))
        } finally {
            scope.cancel()
        }
    }

    @Test fun saveIgnoresDuplicateCallWhileBusy() = runBlocking {
        val scope = testScope()
        try {
            val gate = CompletableDeferred<Unit>()
            val repo = FakeTimetableRepository(initial = TimetableSnapshot()).apply {
                saveGate = gate
            }
            val vm = TimetableViewModel(
                uid = "uid-1",
                semesters = FakeSemesterRepository(listOf(sem1)),
                courses = FakeCourseRepository(listOf(course1)),
                timetable = repo,
                externalScope = scope,
            )
            var closedCount = 0
            vm.save(draft, editingId = null) { closedCount++ }
            assertTrue((vm.state.value as TimetableUiState.Ready).busy)

            vm.save(draft.copy(startMinute = 600, endMinute = 660), editingId = null) { closedCount++ }
            gate.complete(Unit)

            assertEquals(1, repo.savedCalls.size)
            assertEquals(1, closedCount)
            assertFalse((vm.state.value as TimetableUiState.Ready).busy)
        } finally {
            scope.cancel()
        }
    }

    @Test fun saveShowsRepositoryErrorWithoutCallingOnSaved() = runBlocking {
        val scope = testScope()
        try {
            val repo = FakeTimetableRepository(initial = TimetableSnapshot()).apply {
                saveError = IllegalStateException("Không thể kết nối máy chủ")
            }
            val vm = TimetableViewModel(
                uid = "uid-1",
                semesters = FakeSemesterRepository(listOf(sem1)),
                courses = FakeCourseRepository(listOf(course1)),
                timetable = repo,
                externalScope = scope,
            )
            var closed = false
            vm.save(draft, editingId = null) { closed = true }

            assertFalse(closed)
            val ready = vm.state.value as TimetableUiState.Ready
            assertFalse(ready.busy)
            assertTrue(ready.mutationFailed)
            assertEquals("Không thể kết nối máy chủ", ready.message)
        } finally {
            scope.cancel()
        }
    }

    @Test fun deleteCallsRepositoryAndHandlesError() = runBlocking {
        val scope = testScope()
        try {
            val repo = FakeTimetableRepository(initial = TimetableSnapshot())
            val vm = TimetableViewModel(
                uid = "uid-1",
                semesters = FakeSemesterRepository(listOf(sem1)),
                courses = FakeCourseRepository(listOf(course1)),
                timetable = repo,
                externalScope = scope,
            )
            var deleted = false
            vm.delete("cls-1") { deleted = true }
            assertTrue(deleted)
            assertEquals(listOf("uid-1" to "cls-1"), repo.deletedCalls)
            assertEquals("Đã xóa ca học", (vm.state.value as TimetableUiState.Ready).message)

            repo.deleteError = NoSuchElementException("Ca học không tồn tại")
            var deletedAfterError = false
            vm.delete("cls-2") { deletedAfterError = true }
            assertFalse(deletedAfterError)
            val ready = vm.state.value as TimetableUiState.Ready
            assertTrue(ready.mutationFailed)
            assertEquals("Ca học không tồn tại", ready.message)
        } finally {
            scope.cancel()
        }
    }

    @Test fun clearMessageResetsBannerState() = runBlocking {
        val scope = testScope()
        try {
            val repo = FakeTimetableRepository(initial = TimetableSnapshot())
            val vm = TimetableViewModel(
                uid = "uid-1",
                semesters = FakeSemesterRepository(listOf(sem1)),
                courses = FakeCourseRepository(listOf(course1)),
                timetable = repo,
                externalScope = scope,
            )
            vm.save(draft, editingId = null) {}
            assertNotNull((vm.state.value as TimetableUiState.Ready).message)

            vm.clearMessage()
            val ready = vm.state.value as TimetableUiState.Ready
            assertNull(ready.message)
            assertFalse(ready.mutationFailed)
        } finally {
            scope.cancel()
        }
    }

    @Test fun retryPreservesSelectedSemesterAndIsIgnoredWhileBusy() = runBlocking {
        val scope = testScope()
        try {
            val gate = CompletableDeferred<Unit>()
            val repo = FakeTimetableRepository(initial = TimetableSnapshot()).apply {
                saveGate = gate
            }
            val vm = TimetableViewModel(
                uid = "uid-1",
                semesters = FakeSemesterRepository(listOf(sem1, sem2)),
                courses = FakeCourseRepository(listOf(course1, course2)),
                timetable = repo,
                externalScope = scope,
            )
            vm.selectSemester("sem-2")
            assertEquals("sem-2", (vm.state.value as TimetableUiState.Ready).selectedSemesterId)

            val sem2Draft = draft.copy(semesterId = "sem-2", courseId = "course-2")
            vm.save(sem2Draft, editingId = null) {}
            assertTrue((vm.state.value as TimetableUiState.Ready).busy)

            // retry() while busy must not cancel in-flight mutation.
            vm.retry()
            assertTrue((vm.state.value as TimetableUiState.Ready).busy)

            gate.complete(Unit)
            assertFalse((vm.state.value as TimetableUiState.Ready).busy)

            // retry() after mutation preserves selected sem-2.
            vm.retry()
            val refreshed = vm.state.value as TimetableUiState.Ready
            assertEquals("sem-2", refreshed.selectedSemesterId)
            assertEquals(1, repo.savedCalls.size)
            assertEquals("Công nghệ phần mềm", repo.savedTitles.single())
        } finally {
            scope.cancel()
        }
    }

    @Test fun savePassesResolvedCourseTitleToRepository() = runBlocking {
        val scope = testScope()
        try {
            val repo = FakeTimetableRepository(initial = TimetableSnapshot())
            val vm = TimetableViewModel(
                uid = "uid-1",
                semesters = FakeSemesterRepository(listOf(sem1)),
                courses = FakeCourseRepository(listOf(course1)),
                timetable = repo,
                externalScope = scope,
            )
            vm.save(draft, editingId = null) {}
            assertEquals(listOf("Phát triển ứng dụng di động"), repo.savedTitles)
        } finally {
            scope.cancel()
        }
    }

    private class FakeTimetableRepository(
        initial: TimetableSnapshot? = null,
    ) : TimetableRepository {
        val snapshots = MutableSharedFlow<TimetableSnapshot>(replay = 1).apply {
            if (initial != null) tryEmit(initial)
        }
        var emitOnNextObserve: TimetableSnapshot? = null
        var observeError: Exception? = null
        var saveError: Exception? = null
        var deleteError: Exception? = null
        var saveGate: CompletableDeferred<Unit>? = null
        val savedCalls = mutableListOf<Triple<String, ClassSessionDraft, String?>>()
        val savedTitles = mutableListOf<String>()
        val deletedCalls = mutableListOf<Pair<String, String>>()

        override fun observe(ownerUid: String): Flow<TimetableSnapshot> = flow {
            observeError?.let { throw it }
            emitOnNextObserve?.let { emit(it) }
            snapshots.collect { emit(it) }
        }

        override suspend fun save(
            ownerUid: String, draft: ClassSessionDraft, editingId: String?, title: String, expectedVersion: Long?,
        ) {
            savedCalls += Triple(ownerUid, draft, editingId)
            savedTitles += title
            saveGate?.await()
            saveError?.let { throw it }
        }

        override suspend fun delete(ownerUid: String, sessionId: String) {
            deletedCalls += ownerUid to sessionId
            deleteError?.let { throw it }
        }
    }
}
