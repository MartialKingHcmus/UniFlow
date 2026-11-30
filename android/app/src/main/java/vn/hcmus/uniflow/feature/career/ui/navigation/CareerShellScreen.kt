package vn.hcmus.uniflow.feature.career.ui.navigation

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStoreOwner
import vn.hcmus.uniflow.feature.career.di.CareerServiceLocator
import vn.hcmus.uniflow.feature.career.ui.application.ApplicationWorkspaceScreen
import vn.hcmus.uniflow.feature.career.ui.application.ApplicationWorkspaceViewModel
import vn.hcmus.uniflow.feature.career.ui.opportunity.OpportunityHubScreen
import vn.hcmus.uniflow.feature.career.ui.opportunity.OpportunityHubViewModel
import vn.hcmus.uniflow.feature.career.ui.portfolio.PortfolioScreen
import vn.hcmus.uniflow.feature.career.ui.portfolio.PortfolioViewModel
import vn.hcmus.uniflow.feature.career.ui.profile.CareerProfileScreen
import vn.hcmus.uniflow.feature.career.ui.profile.CareerProfileViewModel
import vn.hcmus.uniflow.feature.career.ui.roadmap.CareerRoadmapScreen
import vn.hcmus.uniflow.feature.career.ui.roadmap.CareerRoadmapViewModel

private enum class CareerDestination(
    val shortCode: String,
    val label: String,
    val topBarTitle: String
) {
    PROFILE("5.1", "Hồ sơ", "5.1 Hồ sơ & Skill Gap (P0/P1)"),
    ROADMAP("5.2", "Lộ trình", "5.2 Lộ trình nghề nghiệp (P1)"),
    OPPORTUNITIES("5.3", "Cơ hội", "5.3 Cổng cơ hội & Gợi ý (P0/P1)"),
    APPLICATIONS("5.4", "Ứng tuyển", "5.4 Đối chiếu & Hồ sơ (P0/P1)"),
    PORTFOLIO("5.5", "Portfolio", "5.5 Portfolio & Chứng chỉ (P0)")
}

@Composable
private inline fun <reified VM : ViewModel> rememberCareerViewModel(
    owner: ViewModelStoreOwner,
    crossinline creator: () -> VM
): VM = remember(owner) {
    val factory = object : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T = creator() as T
    }
    ViewModelProvider(owner, factory)[VM::class.java]
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CareerShellScreen(
    viewModelStoreOwner: ViewModelStoreOwner,
    modifier: Modifier = Modifier
) {
    var currentDestination by rememberSaveable { mutableStateOf(CareerDestination.OPPORTUNITIES) }

    val profileVm = rememberCareerViewModel(viewModelStoreOwner) {
        CareerProfileViewModel(
            repository = CareerServiceLocator.careerRepository,
            fileRepository = CareerServiceLocator.fileRepository,
            analyzeSkillGapUseCase = CareerServiceLocator.analyzeSkillGapUseCase
        )
    }
    val roadmapVm = rememberCareerViewModel(viewModelStoreOwner) {
        CareerRoadmapViewModel(
            repository = CareerServiceLocator.careerRepository,
            linkedEventRepository = CareerServiceLocator.linkedEventRepository
        )
    }
    val opportunityVm = rememberCareerViewModel(viewModelStoreOwner) {
        OpportunityHubViewModel(
            repository = CareerServiceLocator.careerRepository,
            importOpportunityUseCase = CareerServiceLocator.importOpportunityUseCase,
            academicSummaryRepository = CareerServiceLocator.academicSummaryRepository,
            filterAndRankUseCase = CareerServiceLocator.filterAndRankOpportunitiesUseCase
        )
    }
    val applicationVm = rememberCareerViewModel(viewModelStoreOwner) {
        ApplicationWorkspaceViewModel(
            repository = CareerServiceLocator.careerRepository,
            trackingUseCase = CareerServiceLocator.updateApplicationTrackingUseCase,
            fileRepository = CareerServiceLocator.fileRepository,
            academicSummaryRepository = CareerServiceLocator.academicSummaryRepository,
            checkEligibilityUseCase = CareerServiceLocator.checkEligibilityUseCase
        )
    }
    val portfolioVm = rememberCareerViewModel(viewModelStoreOwner) {
        PortfolioViewModel(
            repository = CareerServiceLocator.careerRepository,
            projectSummaryRepository = CareerServiceLocator.projectSummaryRepository,
            fileRepository = CareerServiceLocator.fileRepository
        )
    }

    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = currentDestination.topBarTitle,
                        style = MaterialTheme.typography.titleMedium
                    )
                }
            )
        },
        bottomBar = {
            NavigationBar {
                CareerDestination.entries.forEach { dest ->
                    NavigationBarItem(
                        selected = currentDestination == dest,
                        onClick = { currentDestination = dest },
                        icon = { Text(dest.shortCode, style = MaterialTheme.typography.labelMedium) },
                        label = { Text(dest.label, maxLines = 1) }
                    )
                }
            }
        }
    ) { innerPadding ->
        val contentModifier = Modifier.padding(innerPadding)
        when (currentDestination) {
            CareerDestination.PROFILE -> CareerProfileScreen(
                viewModel = profileVm,
                onSendMissingSkillsToRoadmap = { roleTitle, missingSkills ->
                    roadmapVm.addMissingSkillsFromGap(roleTitle, missingSkills)
                    currentDestination = CareerDestination.ROADMAP
                },
                modifier = contentModifier
            )
            CareerDestination.ROADMAP -> CareerRoadmapScreen(
                viewModel = roadmapVm,
                modifier = contentModifier
            )
            CareerDestination.OPPORTUNITIES -> OpportunityHubScreen(
                viewModel = opportunityVm,
                onPrepareApplication = { opp ->
                    applicationVm.createFromOpportunity(opp)
                    currentDestination = CareerDestination.APPLICATIONS
                },
                modifier = contentModifier
            )
            CareerDestination.APPLICATIONS -> ApplicationWorkspaceScreen(
                viewModel = applicationVm,
                onOpenOpportunityHub = { currentDestination = CareerDestination.OPPORTUNITIES },
                modifier = contentModifier
            )
            CareerDestination.PORTFOLIO -> PortfolioScreen(
                viewModel = portfolioVm,
                modifier = contentModifier
            )
        }
    }
}
