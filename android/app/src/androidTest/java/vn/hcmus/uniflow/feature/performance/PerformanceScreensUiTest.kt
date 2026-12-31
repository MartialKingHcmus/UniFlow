package vn.hcmus.uniflow.feature.performance

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import vn.hcmus.uniflow.core.designsystem.theme.UniFlowTheme
import vn.hcmus.uniflow.feature.performance.data.repository.FakePerformanceRepository
import vn.hcmus.uniflow.feature.performance.ui.conduct.ConductScoreScreen
import vn.hcmus.uniflow.feature.performance.ui.conduct.ConductViewModel
import vn.hcmus.uniflow.feature.performance.ui.navigation.PerformanceHubScreen
import vn.hcmus.uniflow.feature.performance.ui.planner.GraduationProgressScreen
import vn.hcmus.uniflow.feature.performance.ui.planner.ProgressViewModel
import vn.hcmus.uniflow.feature.performance.ui.report.ReportBuilderScreen
import vn.hcmus.uniflow.feature.performance.ui.report.ReportViewModel
import vn.hcmus.uniflow.feature.performance.ui.roadmap.AcademicRoadmapScreen
import vn.hcmus.uniflow.feature.performance.ui.roadmap.RoadmapViewModel
import vn.hcmus.uniflow.feature.performance.ui.simulator.GpaSimulatorScreen
import vn.hcmus.uniflow.feature.performance.ui.simulator.SimulatorViewModel

/**
 * Compose UI instrumentation tests for TV4 (`16`–`20`) using isolated fake data.
 * Never connects to Firebase Cloud or writes outside in-memory fixtures.
 */
@RunWith(AndroidJUnit4::class)
class PerformanceScreensUiTest {

    @get:Rule
    val compose = createComposeRule()

    @Test
    fun roadmapCsvSampleDraftAndCommitFlow() {
        val repo = FakePerformanceRepository()
        compose.setContent {
            UniFlowTheme {
                AcademicRoadmapScreen(viewModel = RoadmapViewModel(repo))
            }
        }
        compose.onNodeWithText("Nhập CTĐT").performClick()
        compose.onNodeWithText("CSV mẫu").performClick()
        compose.onNodeWithText("CSC10001 · Nhập môn lập trình", substring = true).performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Xác nhận lưu CTĐT").performScrollTo().performClick()
        compose.waitUntil(5_000) {
            compose.onAllNodesWithText("Đã lưu CTĐT", substring = true).fetchSemanticsNodes().isNotEmpty()
        }
    }

    @Test
    fun simulatorSliderAndComparisonTableRender() {
        val repo = FakePerformanceRepository()
        compose.setContent {
            UniFlowTheme {
                GpaSimulatorScreen(viewModel = SimulatorViewModel(repo))
            }
        }
        compose.onNodeWithText("THỰC TẾ").assertIsDisplayed()
        compose.onNodeWithText("Điểm dự kiến hệ 4:", substring = true).performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Bảng so sánh Thực tế vs [MÔ PHỎNG]").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun conductFriendlyLabelsValidationAndMissingEvidence() {
        val repo = FakePerformanceRepository()
        compose.setContent {
            UniFlowTheme {
                ConductScoreScreen(viewModel = ConductViewModel(repo))
            }
        }
        compose.onNodeWithText("Chuyên cần & thái độ học tập (10đ)").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("MISSING_EVIDENCE", substring = true).performScrollTo().assertIsDisplayed()

        compose.onNode(hasSetTextAction() and hasText("Tên hoạt động / minh chứng", substring = true))
            .performScrollTo()
            .performTextReplacement("Test điểm âm")
        compose.onNode(hasSetTextAction() and hasText("5"))
            .performScrollTo()
            .performTextReplacement("-5")
        compose.onNodeWithText("Lưu mục điểm & minh chứng").performScrollTo().performClick()
        compose.onNodeWithText("Điểm cộng phải là số không âm hợp lệ.").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun progressManualOverrideAndPrereqReadiness() {
        val repo = FakePerformanceRepository()
        compose.setContent {
            UniFlowTheme {
                GraduationProgressScreen(viewModel = ProgressViewModel(repo))
            }
        }
        compose.waitUntil(5_000) {
            compose.onAllNodesWithText("Chỉnh tay phân bổ khối kiến thức").fetchSemanticsNodes().isNotEmpty()
        }
        compose.onNodeWithText("Chỉnh tay phân bổ khối kiến thức").performScrollTo().assertIsDisplayed()
        compose.onAllNodesWithText("Sẵn sàng đăng ký").fetchSemanticsNodes().let { nodes ->
            assertTrue("Expected at least one course with no missing prerequisites", nodes.isNotEmpty())
        }
    }

    @Test
    fun reportBuilderFiveStepsAndHubTabRestoration() {
        val repo = FakePerformanceRepository()
        compose.setContent {
            UniFlowTheme {
                ReportBuilderScreen(viewModel = ReportViewModel(repo))
            }
        }
        compose.onNodeWithText("B4: Xem A4").performScrollTo().performClick()
        compose.onNodeWithText("Preview A4", substring = true).assertIsDisplayed()
        compose.onNodeWithText("B5: Xuất PDF").performScrollTo().performClick()
        compose.onNodeWithText("Lưu ReportVersion lên tài khoản").assertIsDisplayed()
    }

    @Test
    fun hubTabSelectionSurvivesSavedStateRestoration() {
        val restoration = StateRestorationTester(compose)
        restoration.setContent {
            UniFlowTheme {
                PerformanceHubScreen()
            }
        }
        compose.onNodeWithText("4.3 Mục tiêu").performScrollTo().performClick()
        compose.onNodeWithText("GPA & Mục tiêu tốt nghiệp").assertIsDisplayed()
        restoration.emulateSavedInstanceStateRestore()
        compose.onNodeWithText("GPA & Mục tiêu tốt nghiệp").assertIsDisplayed()
    }
}
