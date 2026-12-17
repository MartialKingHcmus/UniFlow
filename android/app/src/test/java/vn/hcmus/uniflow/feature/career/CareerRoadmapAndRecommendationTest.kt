package vn.hcmus.uniflow.feature.career

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import vn.hcmus.uniflow.core.model.AcademicSummary
import vn.hcmus.uniflow.feature.career.data.datasource.InMemoryCareerDataSource
import vn.hcmus.uniflow.feature.career.data.repository.CareerLinkedEventRepository
import vn.hcmus.uniflow.feature.career.data.repository.CareerRepositoryImpl
import vn.hcmus.uniflow.feature.career.data.repository.DevCareerFixtures
import vn.hcmus.uniflow.feature.career.domain.model.AcademicStage
import vn.hcmus.uniflow.feature.career.domain.model.EligibilityStatus
import vn.hcmus.uniflow.feature.career.domain.model.Opportunity
import vn.hcmus.uniflow.feature.career.domain.model.OpportunityCategory
import vn.hcmus.uniflow.feature.career.domain.model.OpportunityStatus
import vn.hcmus.uniflow.feature.career.domain.model.OpportunityVisibility
import vn.hcmus.uniflow.feature.career.domain.usecase.FilterAndRankOpportunitiesUseCase
import vn.hcmus.uniflow.feature.career.domain.usecase.OpportunityFilterCriteria
import vn.hcmus.uniflow.feature.career.ui.roadmap.CareerRoadmapUiState
import vn.hcmus.uniflow.feature.career.ui.roadmap.CareerRoadmapViewModel

class CareerRoadmapAndRecommendationTest {

    @Test
    fun `roadmap enforces prerequisites calculates progress pushes gap skills and syncs tv1 calendar`() = runBlocking {
        val repo = CareerRepositoryImpl(InMemoryCareerDataSource())
        val linkedRepo = CareerLinkedEventRepository(repo)
        val templates = DevCareerFixtures.seedRoadmapTemplates()

        val vm = CareerRoadmapViewModel(
            repository = repo,
            linkedEventRepository = linkedRepo,
            ownerUid = "u1",
            templates = templates,
            ioDispatcher = Dispatchers.Unconfined
        )

        assertTrue(vm.uiState.value is CareerRoadmapUiState.Empty)

        vm.applyTemplate(templates.first(), nowEpochMs = 100L)
        val afterTemplate = vm.uiState.value as CareerRoadmapUiState.Success
        assertEquals(0, afterTemplate.roadmap.progressPercent)

        val step1 = afterTemplate.roadmap.items[0]
        val step2 = afterTemplate.roadmap.items[1]

        // Trying to complete step 2 while prerequisite step 1 is incomplete must be blocked.
        vm.toggleItemCompleted(step2.id)
        val blockedState = vm.uiState.value as CareerRoadmapUiState.Success
        assertFalse(blockedState.roadmap.items[1].completed)
        assertTrue(blockedState.feedbackMessage?.contains("tiên quyết") == true)

        vm.toggleItemCompleted(step1.id)
        vm.toggleItemCompleted(step2.id)
        val completedState = vm.uiState.value as CareerRoadmapUiState.Success
        assertEquals(50, completedState.roadmap.progressPercent)

        // Push missing skills without duplicating if invoked twice.
        vm.addMissingSkillsFromGap("Android Dev", listOf("GraphQL", "Docker"))
        vm.addMissingSkillsFromGap("Android Dev", listOf("GraphQL"))
        val afterGap = vm.uiState.value as CareerRoadmapUiState.Success
        assertEquals(6, afterGap.roadmap.items.size)

        // Add item with deadline and calendar sync -> verify LinkedEvent emitted for TV1.
        vm.addItem(
            title = "Hoàn thành chứng chỉ Kotlin",
            stage = AcademicStage.YEAR_3,
            prerequisiteItemId = null,
            deadlineDate = "2026-12-25",
            syncToCalendar = true
        )
        val events = linkedRepo.observeEvents("u1").first()
        assertEquals(1, events.size)
        assertEquals(CareerLinkedEventRepository.SOURCE_TYPE_ROADMAP_DEADLINE, events.first().sourceType)
    }

    @Test
    fun `recommendation keeps unknown eligibility when hiding known ineligible and sorts nearest deadlines`() {
        val filterUseCase = FilterAndRankOpportunitiesUseCase()
        val eligibleOpp = makeOpp("opp_eligible", deadline = "2026-12-20", minGpa = 3.2)
        val unknownOpp = makeOpp("opp_unknown", deadline = null, minGpa = null)
        val ineligibleOpp = makeOpp("opp_ineligible", deadline = "2026-12-05", minGpa = 3.9)
        val expiredOpp = makeOpp("opp_expired", deadline = "2026-11-01", minGpa = 3.0)

        val ranked = filterUseCase(
            opportunities = listOf(expiredOpp, unknownOpp, ineligibleOpp, eligibleOpp),
            criteria = OpportunityFilterCriteria(
                hideKnownIneligible = true,
                sortByNearestDeadline = true,
                todayIsoDate = "2026-11-30"
            ),
            academicSummary = AcademicSummary(3.5, 4.0, 90, 90, 85.0, true),
            academicConsent = true,
            userSkills = emptyList(),
            certificates = emptyList()
        )

        assertEquals(listOf("opp_eligible", "opp_unknown", "opp_expired"), ranked.map { it.opportunity.id })
        assertEquals(EligibilityStatus.ELIGIBLE, ranked[0].eligibility.overallStatus)
        assertEquals(EligibilityStatus.UNKNOWN, ranked[1].eligibility.overallStatus)
    }

    private fun makeOpp(id: String, deadline: String?, minGpa: Double?): Opportunity = Opportunity(
        id = id,
        title = id,
        category = OpportunityCategory.SCHOLARSHIP,
        organizer = "CTSV",
        sourceUrl = "https://ctsv.hcmus.edu.vn/$id",
        summary = "",
        deadlineDate = deadline,
        status = OpportunityStatus.APPROVED,
        visibility = OpportunityVisibility.PUBLIC,
        createdAtEpochMs = 100L,
        minGpa = minGpa,
        gpaScale = if (minGpa != null) 4.0 else null
    )
}
