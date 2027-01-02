package vn.hcmus.uniflow.feature.career

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.Assert.assertFalse
import vn.hcmus.uniflow.core.model.LinkedEvent
import vn.hcmus.uniflow.core.model.DocumentRef
import vn.hcmus.uniflow.core.model.FakeFileRepository
import vn.hcmus.uniflow.core.model.FileScope
import vn.hcmus.uniflow.feature.career.data.datasource.InMemoryCareerDataSource
import vn.hcmus.uniflow.feature.career.data.repository.CareerLinkedEventRepository
import vn.hcmus.uniflow.feature.career.data.repository.CareerRepositoryImpl
import vn.hcmus.uniflow.feature.career.domain.model.ApplicationRecord
import vn.hcmus.uniflow.feature.career.domain.model.ApplicationStage
import vn.hcmus.uniflow.feature.career.domain.model.ApplicationStatus
import vn.hcmus.uniflow.feature.career.domain.model.Opportunity
import vn.hcmus.uniflow.feature.career.domain.model.OpportunityCategory
import vn.hcmus.uniflow.feature.career.domain.model.OpportunityStatus
import vn.hcmus.uniflow.feature.career.domain.model.OpportunityVisibility
import vn.hcmus.uniflow.feature.career.domain.usecase.UpdateApplicationTrackingUseCase
import vn.hcmus.uniflow.feature.career.ui.application.ApplicationWorkspaceUiState
import vn.hcmus.uniflow.feature.career.ui.application.ApplicationWorkspaceViewModel

class ApplicationTrackingAndCalendarSyncTest {

    @Test
    fun `tracking useCase keeps status and stage consistent and records submitted timestamp`() = runBlocking {
        val repo = CareerRepositoryImpl(InMemoryCareerDataSource())
        val useCase = UpdateApplicationTrackingUseCase(repo)
        val initial = ApplicationRecord(
            id = "app_1",
            ownerUid = "user_a",
            opportunityId = "opp_1",
            opportunityTitle = "Học bổng XYZ",
            status = ApplicationStatus.SAVED,
            createdAtEpochMs = 100L
        )

        val submitted = useCase.changeStatus(initial, ApplicationStatus.SUBMITTED, nowEpochMs = 500L).getOrThrow()
        assertEquals(ApplicationStatus.SUBMITTED, submitted.status)
        assertEquals(500L, submitted.submittedAtEpochMs)

        val interview = useCase.changeStage(initial, ApplicationStage.INTERVIEW, nowEpochMs = 700L).getOrThrow()
        assertEquals(ApplicationStatus.SUBMITTED, interview.status)
        assertEquals(ApplicationStage.INTERVIEW, interview.stage)
        assertEquals(700L, interview.submittedAtEpochMs)

        val accepted = useCase.changeStage(interview, ApplicationStage.ACCEPTED, nowEpochMs = 900L).getOrThrow()
        assertEquals(ApplicationStatus.CLOSED, accepted.status)
        assertEquals(ApplicationStage.ACCEPTED, accepted.stage)
        assertEquals(700L, accepted.submittedAtEpochMs)

        val reverted = useCase.changeStatus(accepted, ApplicationStatus.PREPARING, nowEpochMs = 950L).getOrThrow()
        assertEquals(ApplicationStatus.PREPARING, reverted.status)
        assertEquals(ApplicationStage.NONE, reverted.stage)
    }

    @Test
    fun `linkedEventRepository emits events only when syncToCalendar is enabled and without duplicates`() = runBlocking {
        val repo = CareerRepositoryImpl(InMemoryCareerDataSource())
        val linkedRepo = CareerLinkedEventRepository(repo)

        val appOptOut = ApplicationRecord(
            id = "app_opt_out",
            ownerUid = "user_a",
            opportunityId = "opp_1",
            opportunityTitle = "Opt out",
            status = ApplicationStatus.SAVED,
            deadlineDate = "2026-12-10",
            interviewAtEpochMs = 1_800_000_000_000L,
            syncToCalendar = false,
            createdAtEpochMs = 100L
        )
        val appOptIn = ApplicationRecord(
            id = "app_opt_in",
            ownerUid = "user_a",
            opportunityId = "opp_2",
            opportunityTitle = "Opt in",
            status = ApplicationStatus.SUBMITTED,
            deadlineDate = "2026-12-15",
            interviewAtEpochMs = 1_800_100_000_000L,
            syncToCalendar = true,
            createdAtEpochMs = 200L
        )
        repo.upsertApplication(appOptOut)
        repo.upsertApplication(appOptIn)

        val events = linkedRepo.observeEvents("user_a").first()
        assertEquals(2, events.size)
        assertTrue(events.all { it.sourceId == "app_opt_in" })
        assertEquals(
            setOf(
                CareerLinkedEventRepository.SOURCE_TYPE_DEADLINE to "app_opt_in",
                CareerLinkedEventRepository.SOURCE_TYPE_INTERVIEW to "app_opt_in"
            ),
            events.map { it.sourceType to it.sourceId }.toSet()
        )
    }

    @Test
    fun `applicationWorkspaceViewModel manages checklist documents and calendar sync`() = runBlocking {
        val repo = CareerRepositoryImpl(InMemoryCareerDataSource())
        val fileRepo = FakeFileRepository(
            mapOf("doc_1" to DocumentRef("doc_1", "users/user_a/documents/doc_1/cv.pdf", FileScope.PRIVATE))
        )
        val vm = ApplicationWorkspaceViewModel(
            repository = repo,
            trackingUseCase = UpdateApplicationTrackingUseCase(repo),
            fileRepository = fileRepo,
            ownerUid = "user_a",
            ioDispatcher = Dispatchers.Unconfined
        )

        assertTrue(vm.uiState.value is ApplicationWorkspaceUiState.Empty)

        vm.createFromOpportunity(
            Opportunity(
                id = "opp_1",
                title = "Học bổng",
                category = OpportunityCategory.SCHOLARSHIP,
                organizer = "CTSV",
                sourceUrl = "https://ctsv.hcmus.edu.vn/hb",
                summary = "",
                deadlineDate = "2026-12-20",
                status = OpportunityStatus.APPROVED,
                visibility = OpportunityVisibility.PRIVATE,
                ownerUid = "user_a",
                createdAtEpochMs = 100L
            ),
            nowEpochMs = 200L
        )

        val createdState = vm.uiState.value as ApplicationWorkspaceUiState.Success
        assertEquals(1, createdState.items.size)
        val app = createdState.items.first()
        assertFalse(app.syncToCalendar)
        assertTrue(app.checklist.any { it.isSensitiveIdentityDoc })

        val firstItemId = app.checklist.first().id
        vm.toggleChecklistItem(app, firstItemId)
        val toggledState = vm.uiState.value as ApplicationWorkspaceUiState.Success
        assertTrue(toggledState.items.first().checklist.first().completed)

        vm.attachDocumentId(toggledState.items.first(), "doc_1")
        val docState = vm.uiState.value as ApplicationWorkspaceUiState.Success
        assertNotNull(docState.resolvedDocuments["doc_1"])
    }

    @Test
    fun `calendar events require consent and are removed on opt out or deletion`() = runBlocking {
        val repo = CareerRepositoryImpl(InMemoryCareerDataSource())
        val linkedRepo = CareerLinkedEventRepository(repo)
        val vm = ApplicationWorkspaceViewModel(
            repository = repo,
            trackingUseCase = UpdateApplicationTrackingUseCase(repo),
            fileRepository = FakeFileRepository(emptyMap()),
            ownerUid = "user_a",
            ioDispatcher = Dispatchers.Unconfined
        )

        var events: List<LinkedEvent> = emptyList()
        val observer = launch(Dispatchers.Unconfined) {
            linkedRepo.observeEvents("user_a").collect { events = it }
        }

        suspend fun currentApplication(): ApplicationRecord =
            repo.observeApplications("user_a").first().single()

        try {
            vm.createFromOpportunity(
                Opportunity(
                    id = "opp_consent",
                    title = "Học bổng kiểm thử consent",
                    category = OpportunityCategory.SCHOLARSHIP,
                    organizer = "Demo",
                    sourceUrl = "https://example.com/calendar-consent",
                    summary = "Dữ liệu kiểm thử",
                    deadlineDate = "2026-12-31",
                    status = OpportunityStatus.APPROVED,
                    visibility = OpportunityVisibility.PRIVATE,
                    ownerUid = "user_a",
                    createdAtEpochMs = 100L
                ),
                nowEpochMs = 200L
            )

            val created = currentApplication()
            assertEquals("2026-12-31", created.deadlineDate)
            assertFalse(created.syncToCalendar)
            assertTrue(events.isEmpty())

            // Thêm lịch phỏng vấn cũng không tự cấp consent.
            vm.updateScheduleAndNotes(
                record = created,
                deadlineDateRaw = "2026-12-31",
                interviewDateTimeRaw = "2026-12-28 09:00",
                interviewNotes = "Phỏng vấn demo"
            )
            assertFalse(currentApplication().syncToCalendar)
            assertTrue(events.isEmpty())

            // Người dùng chủ động bật: có hạn nộp và phỏng vấn.
            vm.toggleSyncToCalendar(currentApplication())
            assertTrue(currentApplication().syncToCalendar)
            assertEquals(2, events.size)
            assertEquals(
                setOf(
                    CareerLinkedEventRepository.SOURCE_TYPE_DEADLINE to created.id,
                    CareerLinkedEventRepository.SOURCE_TYPE_INTERVIEW to created.id
                ),
                events.map { it.sourceType to it.sourceId }.toSet()
            )

            // Tắt consent: rút mọi sự kiện của hồ sơ.
            vm.toggleSyncToCalendar(currentApplication())
            assertFalse(currentApplication().syncToCalendar)
            assertTrue(events.isEmpty())

            // Bật lại: không nhân đôi sự kiện.
            vm.toggleSyncToCalendar(currentApplication())
            assertEquals(2, events.size)
            assertEquals(2, events.map { it.sourceType to it.sourceId }.toSet().size)

            // Xóa hồ sơ đang đồng bộ: sự kiện cũng phải biến mất.
            vm.deleteApplication(created.id)
            assertTrue(repo.observeApplications("user_a").first().isEmpty())
            assertTrue(events.isEmpty())
        } finally {
            observer.cancelAndJoin()
        }
    }
}
