package vn.hcmus.uniflow.feature.career.ui.navigation

import vn.hcmus.uniflow.core.designsystem.AppTopBar
import vn.hcmus.uniflow.core.designsystem.pageContainerColor
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import vn.hcmus.uniflow.core.designsystem.*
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
import vn.hcmus.uniflow.feature.career.ui.roadmap.CareerRoadmapP1Screen

private enum class CareerDestination(
    val shortCode: String,
    val label: String,
    val topBarTitle: String
) {
    PROFILE("5.1", "Hồ sơ", "5.1 Hồ sơ & Kỹ năng (P0)"),
    ROADMAP("5.2", "Lộ trình", "5.2 Lộ trình (Chờ P1)"),
    OPPORTUNITIES("5.3", "Cơ hội", "5.3 Cổng cơ hội (P0)"),
    APPLICATIONS("5.4", "Ứng tuyển", "5.4 Hồ sơ ứng tuyển (P0)"),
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
    val pageState = rememberSaveableStateHolder()

    val profileVm = rememberCareerViewModel(viewModelStoreOwner) {
        CareerProfileViewModel(
            repository = CareerServiceLocator.careerRepository,
            fileRepository = CareerServiceLocator.fileRepository
        )
    }
    val opportunityVm = rememberCareerViewModel(viewModelStoreOwner) {
        OpportunityHubViewModel(
            repository = CareerServiceLocator.careerRepository,
            importOpportunityUseCase = CareerServiceLocator.importOpportunityUseCase
        )
    }
    val applicationVm = rememberCareerViewModel(viewModelStoreOwner) {
        ApplicationWorkspaceViewModel(
            repository = CareerServiceLocator.careerRepository,
            trackingUseCase = CareerServiceLocator.updateApplicationTrackingUseCase,
            fileRepository = CareerServiceLocator.fileRepository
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
        containerColor = pageContainerColor,
        modifier = modifier,
        topBar = {
            Column {
            AppTopBar(
                title = {
                    AppPageTitle(if (frostedAppearance) currentDestination.label else currentDestination.topBarTitle)
                }
            )
            if (frostedAppearance) AppPillTabs(CareerDestination.entries.map { it.label }, currentDestination.ordinal,
                { currentDestination = CareerDestination.entries[it] })
            }
        },
        bottomBar = {
            if (!frostedAppearance) NavigationBar {
                CareerDestination.entries.forEach { dest ->
                    NavigationBarItem(
                        selected = currentDestination == dest,
                        onClick = { currentDestination = dest },
                        icon = { Text(dest.shortCode, style = MaterialTheme.typography.labelMedium) },
                        label = {
                            Text(dest.label, style = MaterialTheme.typography.labelMedium,
                                maxLines = 1, softWrap = false, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                        }
                    )
                }
            }
        }
    ) { innerPadding ->
        AppTabContent(currentDestination, Modifier.padding(innerPadding)) { destination ->
        pageState.SaveableStateProvider(destination.name) {
        when (destination) {
            CareerDestination.PROFILE -> CareerProfileScreen(
                viewModel = profileVm,
                modifier = Modifier.fillMaxSize()
            )
            CareerDestination.ROADMAP -> CareerRoadmapP1Screen(
                linkedEventRepository = CareerServiceLocator.linkedEventRepository,
                modifier = Modifier.fillMaxSize()
            )
            CareerDestination.OPPORTUNITIES -> OpportunityHubScreen(
                viewModel = opportunityVm,
                onPrepareApplication = { opp ->
                    applicationVm.createFromOpportunity(opp)
                    currentDestination = CareerDestination.APPLICATIONS
                },
                modifier = Modifier.fillMaxSize()
            )
            CareerDestination.APPLICATIONS -> ApplicationWorkspaceScreen(
                viewModel = applicationVm,
                onOpenOpportunityHub = { currentDestination = CareerDestination.OPPORTUNITIES },
                modifier = Modifier.fillMaxSize()
            )
            CareerDestination.PORTFOLIO -> PortfolioScreen(
                viewModel = portfolioVm,
                modifier = Modifier.fillMaxSize()
            )
        }
        }
        }
    }
}
