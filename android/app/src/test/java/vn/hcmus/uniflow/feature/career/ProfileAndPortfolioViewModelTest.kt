package vn.hcmus.uniflow.feature.career

import kotlinx.coroutines.Dispatchers
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import vn.hcmus.uniflow.core.model.DocumentRef
import vn.hcmus.uniflow.core.model.FakeFileRepository
import vn.hcmus.uniflow.core.model.FakeProjectSummaryRepository
import vn.hcmus.uniflow.core.model.FileScope
import vn.hcmus.uniflow.core.model.ProjectSummary
import vn.hcmus.uniflow.feature.career.data.datasource.InMemoryCareerDataSource
import vn.hcmus.uniflow.feature.career.data.repository.CareerRepositoryImpl
import vn.hcmus.uniflow.feature.career.domain.model.AchievementType
import vn.hcmus.uniflow.feature.career.domain.model.GoalStatus
import vn.hcmus.uniflow.feature.career.domain.model.SkillCategory
import vn.hcmus.uniflow.feature.career.domain.model.SkillProficiency
import vn.hcmus.uniflow.feature.career.ui.portfolio.PortfolioUiState
import vn.hcmus.uniflow.feature.career.ui.portfolio.PortfolioViewModel
import vn.hcmus.uniflow.feature.career.ui.profile.CareerProfileUiState
import vn.hcmus.uniflow.feature.career.ui.profile.CareerProfileViewModel

class ProfileAndPortfolioViewModelTest {

    @Test
    fun `careerProfileViewModel handles empty crud and tv2 file resolution`() {
        val repo = CareerRepositoryImpl(InMemoryCareerDataSource())
        val fileRepo = FakeFileRepository(
            mapOf("doc_cert" to DocumentRef("doc_cert", "users/u1/documents/doc_cert/cert.pdf", FileScope.PRIVATE))
        )
        val vm = CareerProfileViewModel(
            repository = repo,
            fileRepository = fileRepo,
            ownerUid = "u1",
            ioDispatcher = Dispatchers.Unconfined
        )

        assertTrue(vm.uiState.value is CareerProfileUiState.Empty)

        vm.addCustomPosition("Android Engineer", "Mobile", "Kotlin + Compose", "Kotlin, Compose", "https://roadmap.sh/android")
        vm.addGoal("Thực tập Android", "2027-05-01", GoalStatus.ACTIVE, "Ôn coroutine")
        vm.addSkill("Kotlin", SkillCategory.TECHNICAL, SkillProficiency.INTERMEDIATE, null, "doc_cert")
        vm.addJobDescription(
            company = "Tech Co",
            positionTitle = "Android Intern",
            sourceUrl = "https://example.com/jd",
            rawContent = "Develop Android Compose apps",
            requiredSkillsRaw = "Kotlin, Jetpack Compose, Git",
            preferredSkillsRaw = "Firebase"
        )

        val state = vm.uiState.value as CareerProfileUiState.Success
        assertEquals(1, state.positions.size)
        assertTrue(state.positions.first().isCustom)
        assertEquals(1, state.goals.size)
        assertEquals(1, state.skills.size)
        assertEquals("kotlin", state.skills.first().normalizedKey)
        assertNotNull(state.resolvedDocuments["doc_cert"])
        assertEquals(1, state.jobDescriptions.size)
        assertEquals(listOf("Kotlin", "Jetpack Compose", "Git"), state.jobDescriptions.first().requiredSkills)
    }

    @Test
    fun `portfolioViewModel keeps projects private by default and imports tv3 projects without duplicates`() {
        val repo = CareerRepositoryImpl(InMemoryCareerDataSource())
        val tv3Project = ProjectSummary("p_1", "UniFlow App", null)
        val projectRepo = FakeProjectSummaryRepository(listOf(tv3Project))
        val fileRepo = FakeFileRepository(emptyMap())

        val vm = PortfolioViewModel(
            repository = repo,
            projectSummaryRepository = projectRepo,
            fileRepository = fileRepo,
            ownerUid = "u1",
            ioDispatcher = Dispatchers.Unconfined
        )

        val initialState = vm.uiState.value as PortfolioUiState.Success
        assertEquals(1, initialState.availableTeamProjects.size)

        vm.importProjectFromTv3(tv3Project, nowEpochMs = 100L)
        vm.importProjectFromTv3(tv3Project, nowEpochMs = 200L)

        val afterImport = vm.uiState.value as PortfolioUiState.Success
        assertEquals(1, afterImport.portfolioItems.size)
        assertFalse(afterImport.portfolioItems.first().isPublic)

        vm.addCertificate(
            title = "IELTS 7.5",
            issuer = "British Council",
            type = AchievementType.CERTIFICATE,
            issuedDate = "2026-06-15",
            expiresDate = "2028-06-15",
            credentialUrl = "https://example.com/cert",
            evidenceDocumentId = null
        )

        val afterCert = vm.uiState.value as PortfolioUiState.Success
        assertEquals(1, afterCert.certificates.size)

        val emptyVm = PortfolioViewModel(
            repository = repo,
            projectSummaryRepository = FakeProjectSummaryRepository(emptyList()),
            fileRepository = fileRepo,
            ownerUid = "u_empty",
            ioDispatcher = Dispatchers.Unconfined
        )
        assertTrue(emptyVm.uiState.value is PortfolioUiState.Empty)
    }
}
