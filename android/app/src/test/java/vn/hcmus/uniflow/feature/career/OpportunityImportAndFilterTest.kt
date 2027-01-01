package vn.hcmus.uniflow.feature.career

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import vn.hcmus.uniflow.feature.career.data.datasource.InMemoryCareerDataSource
import vn.hcmus.uniflow.feature.career.data.dto.OpportunityDto
import vn.hcmus.uniflow.feature.career.data.repository.CareerRepositoryImpl
import vn.hcmus.uniflow.feature.career.domain.model.ApplicationRecord
import vn.hcmus.uniflow.feature.career.domain.model.CareerGoal
import vn.hcmus.uniflow.feature.career.domain.model.CareerPosition
import vn.hcmus.uniflow.feature.career.domain.model.CareerRoadmap
import vn.hcmus.uniflow.feature.career.domain.model.CertificateRecord
import vn.hcmus.uniflow.feature.career.domain.model.Opportunity
import vn.hcmus.uniflow.feature.career.domain.model.OpportunityCategory
import vn.hcmus.uniflow.feature.career.domain.model.OpportunityStatus
import vn.hcmus.uniflow.feature.career.domain.model.OpportunityVisibility
import vn.hcmus.uniflow.feature.career.domain.model.PortfolioItem
import vn.hcmus.uniflow.feature.career.domain.model.SavedJobDescription
import vn.hcmus.uniflow.feature.career.domain.model.UserSkill
import vn.hcmus.uniflow.feature.career.domain.repository.CareerRepository
import vn.hcmus.uniflow.feature.career.domain.usecase.ImportOpportunityInput
import vn.hcmus.uniflow.feature.career.domain.usecase.ImportOpportunityUseCase
import vn.hcmus.uniflow.feature.career.ui.opportunity.OpportunityHubUiState
import vn.hcmus.uniflow.feature.career.ui.opportunity.OpportunityHubViewModel

class OpportunityImportAndFilterTest {

    @Test
    fun `observeVisibleOpportunities enforces public approved and owner private rules`() = runBlocking {
        val dataSource = InMemoryCareerDataSource(
            initialOpportunities = listOf(
                OpportunityDto(
                    id = "pub_ok",
                    title = "Public Approved",
                    category = "SCHOLARSHIP",
                    organizer = "CTSV",
                    sourceUrl = "https://ctsv.hcmus.edu.vn/1",
                    status = OpportunityStatus.APPROVED.name,
                    visibility = OpportunityVisibility.PUBLIC.name
                ),
                OpportunityDto(
                    id = "pub_pending",
                    title = "Public Pending",
                    category = "SCHOLARSHIP",
                    organizer = "User",
                    sourceUrl = "https://example.com/2",
                    status = OpportunityStatus.PENDING_REVIEW.name,
                    visibility = OpportunityVisibility.PUBLIC.name
                ),
                OpportunityDto(
                    id = "priv_owner",
                    title = "Private Owner",
                    category = "INTERNSHIP",
                    organizer = "Company",
                    sourceUrl = "https://example.com/3",
                    status = OpportunityStatus.APPROVED.name,
                    visibility = OpportunityVisibility.PRIVATE.name,
                    ownerUid = "user_a"
                ),
                OpportunityDto(
                    id = "priv_other",
                    title = "Private Other",
                    category = "INTERNSHIP",
                    organizer = "Company",
                    sourceUrl = "https://example.com/4",
                    status = OpportunityStatus.APPROVED.name,
                    visibility = OpportunityVisibility.PRIVATE.name,
                    ownerUid = "user_b"
                )
            )
        )
        val repo = CareerRepositoryImpl(dataSource)
        val visibleForA = repo.observeVisibleOpportunities("user_a").first()
        assertEquals(listOf("pub_ok", "priv_owner"), visibleForA.map { it.id })
    }

    @Test
    fun `manual import validates deduplicates and preserves null deadline`() = runBlocking {
        val repo = CareerRepositoryImpl(InMemoryCareerDataSource())
        val useCase = ImportOpportunityUseCase(repo)

        val invalidUrlResult = useCase(
            input = ImportOpportunityInput(
                ownerUid = "user_a",
                title = "Học bổng A",
                organizer = "CTSV",
                category = OpportunityCategory.SCHOLARSHIP,
                sourceUrl = "invalid-url",
                summary = "",
                deadlineDate = null
            ),
            existingOpportunities = emptyList()
        )
        assertTrue(invalidUrlResult.isFailure)

        val okResult = useCase(
            input = ImportOpportunityInput(
                ownerUid = "user_a",
                title = "Học bổng A",
                organizer = "CTSV",
                category = OpportunityCategory.SCHOLARSHIP,
                sourceUrl = "HTTPS://ctsv.hcmus.edu.vn/a/#section",
                summary = "",
                deadlineDate = ""
            ),
            existingOpportunities = emptyList(),
            nowEpochMs = 1000L
        )
        assertTrue(okResult.isSuccess)
        val saved = okResult.getOrThrow()
        assertEquals("https://ctsv.hcmus.edu.vn/a", saved.sourceUrl)
        assertEquals(OpportunityVisibility.PRIVATE, saved.visibility)
        assertEquals(OpportunityStatus.APPROVED, saved.status)
        assertNull(saved.deadlineDate)

        val duplicateResult = useCase(
            input = ImportOpportunityInput(
                ownerUid = "user_a",
                title = "Học bổng A bản sao",
                organizer = "CTSV",
                category = OpportunityCategory.SCHOLARSHIP,
                sourceUrl = "https://ctsv.hcmus.edu.vn/a/",
                summary = "",
                deadlineDate = "2026-12-31"
            ),
            existingOpportunities = listOf(saved)
        )
        assertTrue(duplicateResult.isFailure)
    }

    @Test
    fun `viewModel supports empty success filter bookmark and error states`() = runBlocking {
        val repo = CareerRepositoryImpl(InMemoryCareerDataSource())
        val vm = OpportunityHubViewModel(
            repository = repo,
            importOpportunityUseCase = ImportOpportunityUseCase(repo),
            ownerUid = "user_a",
            ioDispatcher = Dispatchers.Unconfined
        )

        assertTrue(vm.uiState.value is OpportunityHubUiState.Empty)

        var importSuccess = false
        vm.importManualOpportunity(
            title = "Thực tập Android",
            organizer = "FIT HCMUS",
            category = OpportunityCategory.INTERNSHIP,
            sourceUrl = "https://fit.hcmus.edu.vn/intern",
            summary = "Thực tập Kotlin",
            deadlineDate = "2026-12-20"
        ) { res -> importSuccess = res.isSuccess }
        assertTrue(importSuccess)

        val afterImport = vm.uiState.value as OpportunityHubUiState.Success
        assertEquals(1, afterImport.items.size)

        vm.toggleBookmark(afterImport.items.first().id)
        vm.toggleSavedOnly()
        val savedState = vm.uiState.value as OpportunityHubUiState.Success
        assertEquals(1, savedState.items.size)
        assertTrue(savedState.savedOnly)

        val failingVm = OpportunityHubViewModel(
            repository = FailingCareerRepository(),
            importOpportunityUseCase = ImportOpportunityUseCase(repo),
            ownerUid = "user_a",
            ioDispatcher = Dispatchers.Unconfined
        )
        assertTrue(failingVm.uiState.value is OpportunityHubUiState.Error)
    }
}

private class FailingCareerRepository : CareerRepository {
    private fun <T> failingFlow(): Flow<T> = flow { throw IllegalStateException("Simulated network error") }

    override fun observePositions(ownerUid: String): Flow<List<CareerPosition>> = failingFlow()
    override fun observeGoals(ownerUid: String): Flow<List<CareerGoal>> = failingFlow()
    override fun observeSkills(ownerUid: String): Flow<List<UserSkill>> = failingFlow()
    override fun observeJobDescriptions(ownerUid: String): Flow<List<SavedJobDescription>> = failingFlow()
    override fun observeRoadmap(ownerUid: String): Flow<CareerRoadmap?> = failingFlow()
    override fun observeVisibleOpportunities(ownerUid: String): Flow<List<Opportunity>> = failingFlow()
    override fun observeSavedOpportunityIds(ownerUid: String): Flow<Set<String>> = failingFlow()
    override fun observeApplications(ownerUid: String): Flow<List<ApplicationRecord>> = failingFlow()
    override fun observePortfolioItems(ownerUid: String): Flow<List<PortfolioItem>> = failingFlow()
    override fun observeCertificates(ownerUid: String): Flow<List<CertificateRecord>> = failingFlow()

    override suspend fun addCustomPosition(ownerUid: String, position: CareerPosition) = Unit
    override suspend fun upsertGoal(goal: CareerGoal) = Unit
    override suspend fun deleteGoal(ownerUid: String, goalId: String) = Unit
    override suspend fun upsertSkill(skill: UserSkill) = Unit
    override suspend fun deleteSkill(ownerUid: String, skillId: String) = Unit
    override suspend fun upsertJobDescription(jd: SavedJobDescription) = Unit
    override suspend fun deleteJobDescription(ownerUid: String, jdId: String) = Unit
    override suspend fun upsertRoadmap(roadmap: CareerRoadmap) = Unit
    override suspend fun deleteRoadmap(ownerUid: String) = Unit
    override suspend fun toggleBookmark(ownerUid: String, opportunityId: String) = Unit
    override suspend fun saveOpportunity(opportunity: Opportunity) = Unit
    override suspend fun upsertApplication(application: ApplicationRecord) = Unit
    override suspend fun deleteApplication(ownerUid: String, applicationId: String) = Unit
    override suspend fun upsertPortfolioItem(item: PortfolioItem) = Unit
    override suspend fun deletePortfolioItem(ownerUid: String, itemId: String) = Unit
    override suspend fun upsertCertificate(certificate: CertificateRecord) = Unit
    override suspend fun deleteCertificate(ownerUid: String, certificateId: String) = Unit
}
