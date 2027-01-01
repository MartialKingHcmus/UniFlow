package vn.hcmus.uniflow.feature.career

import kotlinx.coroutines.Dispatchers
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import vn.hcmus.uniflow.core.model.FakeFileRepository
import vn.hcmus.uniflow.feature.career.data.datasource.InMemoryCareerDataSource
import vn.hcmus.uniflow.feature.career.data.repository.CareerRepositoryImpl
import vn.hcmus.uniflow.feature.career.domain.model.CriterionStatus
import vn.hcmus.uniflow.feature.career.domain.model.SavedJobDescription
import vn.hcmus.uniflow.feature.career.domain.model.SkillCategory
import vn.hcmus.uniflow.feature.career.domain.model.SkillProficiency
import vn.hcmus.uniflow.feature.career.domain.model.UserSkill
import vn.hcmus.uniflow.feature.career.domain.usecase.AnalyzeSkillGapUseCase
import vn.hcmus.uniflow.feature.career.ui.profile.CareerProfileUiState
import vn.hcmus.uniflow.feature.career.ui.profile.CareerProfileViewModel

class SkillGapAnalysisTest {

    @Test
    fun `skill gap normalizes aliases and classifies met unknown and not met`() {
        val useCase = AnalyzeSkillGapUseCase()
        val userSkills = listOf(
            UserSkill(
                id = "s1",
                ownerUid = "u1",
                normalizedKey = "javascript",
                name = "JS",
                category = SkillCategory.TECHNICAL,
                proficiency = SkillProficiency.INTERMEDIATE
            ),
            UserSkill(
                id = "s2",
                ownerUid = "u1",
                normalizedKey = "jetpack compose",
                name = "Compose",
                category = SkillCategory.TECHNICAL,
                proficiency = SkillProficiency.BEGINNER,
                evidenceUrl = null
            )
        )
        val jd = SavedJobDescription(
            id = "jd1",
            ownerUid = "u1",
            company = "ACME",
            positionTitle = "Mobile Engineer",
            rawContent = "",
            requiredSkills = listOf("JavaScript", "Jetpack Compose", "Kotlin"),
            preferredSkills = listOf("k8s"),
            savedAtEpochMs = 100L
        )

        val result = useCase.analyzeJobDescription(jd, userSkills)
        assertEquals(3, result.totalRequiredCount)
        assertEquals(1, result.matchedRequiredCount)
        assertEquals(1.0 / 3.0, result.matchRate ?: -1.0, 0.0001)
        assertEquals(CriterionStatus.MET, result.requiredMatches[0].status)
        assertEquals(CriterionStatus.UNKNOWN, result.requiredMatches[1].status)
        assertEquals(CriterionStatus.NOT_MET, result.requiredMatches[2].status)
        assertEquals(CriterionStatus.NOT_MET, result.preferredMatches[0].status)
    }

    @Test
    fun `skill gap returns null matchRate when jd has no required skills and integrates with profile viewModel`() {
        val useCase = AnalyzeSkillGapUseCase()
        val emptyJd = SavedJobDescription(
            id = "jd_empty",
            ownerUid = "u1",
            company = "ACME",
            positionTitle = "Intern",
            rawContent = "",
            requiredSkills = emptyList(),
            savedAtEpochMs = 100L
        )
        assertNull(useCase.analyzeJobDescription(emptyJd, emptyList()).matchRate)

        val repo = CareerRepositoryImpl(InMemoryCareerDataSource())
        val vm = CareerProfileViewModel(
            repository = repo,
            fileRepository = FakeFileRepository(emptyMap()),
            ownerUid = "u1",
            ioDispatcher = Dispatchers.Unconfined,
            analyzeSkillGapUseCase = useCase
        )
        vm.addSkill("Kotlin", SkillCategory.TECHNICAL, SkillProficiency.ADVANCED, null, null)
        vm.addJobDescription(
            company = "Tech Co",
            positionTitle = "Android Dev",
            sourceUrl = null,
            rawContent = "Compose & Kotlin",
            requiredSkillsRaw = "Kotlin, Jetpack Compose",
            preferredSkillsRaw = ""
        )
        val state = vm.uiState.value as CareerProfileUiState.Success
        val jdId = state.jobDescriptions.first().id
        val gap = state.skillGapByJdId[jdId]!!
        assertEquals(1, gap.matchedRequiredCount)
        assertEquals(2, gap.totalRequiredCount)
        assertEquals(0.5, gap.matchRate ?: -1.0, 0.0001)
    }
}
