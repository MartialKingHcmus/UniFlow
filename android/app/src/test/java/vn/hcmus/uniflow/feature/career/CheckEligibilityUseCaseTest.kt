package vn.hcmus.uniflow.feature.career

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test
import vn.hcmus.uniflow.core.model.AcademicSummary
import vn.hcmus.uniflow.core.model.FakeAcademicSummaryRepository
import vn.hcmus.uniflow.core.model.FakeFileRepository
import vn.hcmus.uniflow.feature.career.data.datasource.InMemoryCareerDataSource
import vn.hcmus.uniflow.feature.career.data.repository.CareerRepositoryImpl
import vn.hcmus.uniflow.feature.career.domain.model.AchievementType
import vn.hcmus.uniflow.feature.career.domain.model.CertificateRecord
import vn.hcmus.uniflow.feature.career.domain.model.CriterionStatus
import vn.hcmus.uniflow.feature.career.domain.model.EligibilityStatus
import vn.hcmus.uniflow.feature.career.domain.model.Opportunity
import vn.hcmus.uniflow.feature.career.domain.model.OpportunityCategory
import vn.hcmus.uniflow.feature.career.domain.model.OpportunityStatus
import vn.hcmus.uniflow.feature.career.domain.model.OpportunityVisibility
import vn.hcmus.uniflow.feature.career.domain.usecase.CheckEligibilityUseCase
import vn.hcmus.uniflow.feature.career.domain.usecase.UpdateApplicationTrackingUseCase
import vn.hcmus.uniflow.feature.career.ui.application.ApplicationWorkspaceUiState
import vn.hcmus.uniflow.feature.career.ui.application.ApplicationWorkspaceViewModel

class CheckEligibilityUseCaseTest {

    private val checkEligibility = CheckEligibilityUseCase()

    @Test
    fun `tc_tv5_01_eligible_when_gpa_meets_requirement`() {
        val opp = baseOpportunity(minGpa = 3.60, gpaScale = 4.0)
        val summary = AcademicSummary(3.65, 4.0, 90, 90, 85.0, true)

        val result = checkEligibility(
            opportunity = opp,
            academicSummary = summary,
            academicConsent = true,
            userSkills = emptyList(),
            certificates = emptyList(),
            todayIsoDate = "2026-11-30"
        )
        assertEquals(EligibilityStatus.ELIGIBLE, result.overallStatus)
        assertEquals(CriterionStatus.MET, result.criteria.first().status)
    }

    @Test
    fun `tc_tv5_02_ineligible_when_conduct_score_is_below_minimum`() {
        val opp = baseOpportunity(minConductScore = 80.0)
        val summary = AcademicSummary(3.70, 4.0, 90, 90, 78.0, true)

        val result = checkEligibility(
            opportunity = opp,
            academicSummary = summary,
            academicConsent = true,
            userSkills = emptyList(),
            certificates = emptyList(),
            todayIsoDate = "2026-11-30"
        )
        assertEquals(EligibilityStatus.INELIGIBLE, result.overallStatus)
        assertEquals(CriterionStatus.NOT_MET, result.criteria.first().status)
    }

    @Test
    fun `returns unknown when consent is off or gpa scale differs without arbitrary conversion`() {
        val opp = baseOpportunity(minGpa = 8.0, gpaScale = 10.0)
        val summaryScale4 = AcademicSummary(3.8, 4.0, 90, 90, 85.0, true)

        val mismatchScale = checkEligibility(
            opportunity = opp,
            academicSummary = summaryScale4,
            academicConsent = true,
            userSkills = emptyList(),
            certificates = emptyList(),
            todayIsoDate = "2026-11-30"
        )
        assertEquals(EligibilityStatus.UNKNOWN, mismatchScale.overallStatus)
        assertEquals(CriterionStatus.UNKNOWN, mismatchScale.criteria.first().status)

        val noConsent = checkEligibility(
            opportunity = baseOpportunity(minGpa = 3.5, gpaScale = 4.0),
            academicSummary = summaryScale4,
            academicConsent = false,
            userSkills = emptyList(),
            certificates = emptyList(),
            todayIsoDate = "2026-11-30"
        )
        assertEquals(EligibilityStatus.UNKNOWN, noConsent.overallStatus)
    }

    @Test
    fun `rejects expired certificate and workspace viewModel evaluates after consent toggle`() = runBlocking {
        val opp = baseOpportunity(
            minGpa = 3.5,
            gpaScale = 4.0,
            requiredCertificates = listOf("IELTS")
        )
        val expiredCert = CertificateRecord(
            id = "c1",
            ownerUid = "u1",
            title = "IELTS 7.5",
            issuer = "British Council",
            type = AchievementType.CERTIFICATE,
            issuedDate = "2023-01-01",
            expiresDate = "2025-01-01"
        )
        val evalExpired = checkEligibility(
            opportunity = opp,
            academicSummary = AcademicSummary(3.8, 4.0, 90, 90, 85.0, true),
            academicConsent = true,
            userSkills = emptyList(),
            certificates = listOf(expiredCert),
            todayIsoDate = "2026-11-30"
        )
        assertEquals(EligibilityStatus.INELIGIBLE, evalExpired.overallStatus)

        val repo = CareerRepositoryImpl(InMemoryCareerDataSource())
        val simpleOpp = baseOpportunity(minGpa = 3.5, gpaScale = 4.0)
        repo.saveOpportunity(simpleOpp)
        val vm = ApplicationWorkspaceViewModel(
            repository = repo,
            trackingUseCase = UpdateApplicationTrackingUseCase(repo),
            fileRepository = FakeFileRepository(emptyMap()),
            ownerUid = "u1",
            ioDispatcher = Dispatchers.Unconfined,
            academicSummaryRepository = FakeAcademicSummaryRepository(
                AcademicSummary(3.65, 4.0, 90, 90, 85.0, true)
            ),
            checkEligibilityUseCase = checkEligibility,
            todayIsoDateProvider = { "2026-11-30" }
        )
        vm.createFromOpportunity(simpleOpp)
        val beforeConsent = vm.uiState.value as ApplicationWorkspaceUiState.Success
        val appId = beforeConsent.items.first().id
        assertEquals(EligibilityStatus.UNKNOWN, beforeConsent.eligibilityByAppId[appId]?.overallStatus)

        vm.toggleAcademicConsent()
        val afterConsent = vm.uiState.value as ApplicationWorkspaceUiState.Success
        assertEquals(EligibilityStatus.ELIGIBLE, afterConsent.eligibilityByAppId[appId]?.overallStatus)
    }

    private fun baseOpportunity(
        minGpa: Double? = null,
        gpaScale: Double? = null,
        minConductScore: Double? = null,
        requiredCertificates: List<String> = emptyList()
    ): Opportunity = Opportunity(
        id = "opp_test",
        title = "Học bổng Test",
        category = OpportunityCategory.SCHOLARSHIP,
        organizer = "CTSV",
        sourceUrl = "https://ctsv.hcmus.edu.vn/test",
        summary = "",
        status = OpportunityStatus.APPROVED,
        visibility = OpportunityVisibility.PRIVATE,
        ownerUid = "u1",
        createdAtEpochMs = 100L,
        minGpa = minGpa,
        gpaScale = gpaScale,
        minConductScore = minConductScore,
        requiredCertificates = requiredCertificates
    )
}
