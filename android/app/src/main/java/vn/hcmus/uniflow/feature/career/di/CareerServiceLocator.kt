package vn.hcmus.uniflow.feature.career.di

import vn.hcmus.uniflow.core.model.AcademicSummaryRepository
import vn.hcmus.uniflow.core.model.FakeAcademicSummaryRepository
import vn.hcmus.uniflow.core.model.FakeFileRepository
import vn.hcmus.uniflow.core.model.FakeProjectSummaryRepository
import vn.hcmus.uniflow.core.model.FileRepository
import vn.hcmus.uniflow.core.model.LinkedEventRepository
import vn.hcmus.uniflow.core.model.ProjectSummaryRepository
import vn.hcmus.uniflow.feature.career.data.datasource.InMemoryCareerDataSource
import vn.hcmus.uniflow.feature.career.data.repository.CareerLinkedEventRepository
import vn.hcmus.uniflow.feature.career.data.repository.CareerRepositoryImpl
import vn.hcmus.uniflow.feature.career.data.repository.DevCareerFixtures
import vn.hcmus.uniflow.feature.career.domain.repository.CareerRepository
import vn.hcmus.uniflow.feature.career.domain.usecase.AnalyzeSkillGapUseCase
import vn.hcmus.uniflow.feature.career.domain.usecase.CheckEligibilityUseCase
import vn.hcmus.uniflow.feature.career.domain.usecase.FilterAndRankOpportunitiesUseCase
import vn.hcmus.uniflow.feature.career.domain.usecase.ImportOpportunityUseCase
import vn.hcmus.uniflow.feature.career.domain.usecase.UpdateApplicationTrackingUseCase

/**
 * Feature-local dependency container for development and tests until app-wide DI / Firebase adapters are wired.
 */
object CareerServiceLocator {
    private val dataSource: InMemoryCareerDataSource by lazy {
        InMemoryCareerDataSource(
            initialPositions = DevCareerFixtures.seedPositions(),
            initialOpportunities = DevCareerFixtures.seedSampleOpportunities()
        )
    }

    val careerRepository: CareerRepository by lazy {
        CareerRepositoryImpl(dataSource)
    }

    val linkedEventRepository: LinkedEventRepository by lazy {
        CareerLinkedEventRepository(careerRepository)
    }

    val projectSummaryRepository: ProjectSummaryRepository by lazy {
        FakeProjectSummaryRepository(DevCareerFixtures.seedProjectSummaries())
    }

    val fileRepository: FileRepository by lazy {
        FakeFileRepository(DevCareerFixtures.seedFiles())
    }

    val academicSummaryRepository: AcademicSummaryRepository by lazy {
        FakeAcademicSummaryRepository(DevCareerFixtures.seedAcademicSummary())
    }

    val analyzeSkillGapUseCase: AnalyzeSkillGapUseCase by lazy {
        AnalyzeSkillGapUseCase()
    }

    val checkEligibilityUseCase: CheckEligibilityUseCase by lazy {
        CheckEligibilityUseCase(analyzeSkillGapUseCase)
    }

    val filterAndRankOpportunitiesUseCase: FilterAndRankOpportunitiesUseCase by lazy {
        FilterAndRankOpportunitiesUseCase(checkEligibilityUseCase)
    }

    val importOpportunityUseCase: ImportOpportunityUseCase by lazy {
        ImportOpportunityUseCase(careerRepository)
    }

    val updateApplicationTrackingUseCase: UpdateApplicationTrackingUseCase by lazy {
        UpdateApplicationTrackingUseCase(careerRepository)
    }
}
