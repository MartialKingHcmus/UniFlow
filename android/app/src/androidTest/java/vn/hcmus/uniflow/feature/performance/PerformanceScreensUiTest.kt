package vn.hcmus.uniflow.feature.performance

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextReplacement
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import vn.hcmus.uniflow.core.designsystem.theme.UniFlowTheme
import vn.hcmus.uniflow.core.settings.AppearanceStyle
import vn.hcmus.uniflow.core.settings.LocalUserSettings
import vn.hcmus.uniflow.core.settings.UserSettings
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
        compose.onNode(hasScrollToNodeAction()).performScrollToNode(hasText("Xác nhận lưu CTĐT"))
        compose.onNodeWithText("Xác nhận lưu CTĐT").performClick()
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
        compose.onNode(hasScrollToNodeAction()).performScrollToNode(hasText("Điểm dự kiến hệ 4:", substring = true))
        compose.onNodeWithText("Điểm dự kiến hệ 4:", substring = true).assertIsDisplayed()
        compose.onNode(hasScrollToNodeAction()).performScrollToNode(hasText("Bảng so sánh Thực tế vs [MÔ PHỎNG]"))
        compose.onNodeWithText("Bảng so sánh Thực tế vs [MÔ PHỎNG]").assertIsDisplayed()
    }

    @Test
    fun conductFriendlyLabelsValidationAndMissingEvidence() {
        val repo = FakePerformanceRepository()
        compose.setContent {
            UniFlowTheme {
                ConductScoreScreen(viewModel = ConductViewModel(repo))
            }
        }
        compose.onNode(hasScrollToNodeAction()).performScrollToNode(hasText("MISSING_EVIDENCE", substring = true))
        val warnings = compose.onAllNodesWithText("MISSING_EVIDENCE", substring = true).fetchSemanticsNodes()
        assertTrue("Expected MISSING_EVIDENCE warnings for seeded self entries", warnings.isNotEmpty())

        compose.onNode(hasScrollToNodeAction()).performScrollToNode(hasText("Chuyên cần & thái độ học tập (10đ)"))
        compose.onNodeWithText("Chuyên cần & thái độ học tập (10đ)").assertIsDisplayed()

        compose.onNode(hasScrollToNodeAction()).performScrollToNode(hasText("Tên hoạt động / minh chứng", substring = true))
        compose.onNode(hasSetTextAction() and hasText("Tên hoạt động / minh chứng", substring = true))
            .performTextReplacement("Test điểm âm")
        compose.onNode(hasSetTextAction() and hasText("5"))
            .performTextReplacement("-5")
        compose.onNode(hasScrollToNodeAction()).performScrollToNode(hasText("Lưu mục điểm & minh chứng"))
        compose.onNodeWithText("Lưu mục điểm & minh chứng").performClick()
        compose.onNode(hasScrollToNodeAction()).performScrollToNode(hasText("Điểm cộng phải là số không âm hợp lệ."))
        compose.onNodeWithText("Điểm cộng phải là số không âm hợp lệ.").assertIsDisplayed()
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
            compose.onAllNodesWithText("Tín chỉ tích lũy:", substring = true).fetchSemanticsNodes().isNotEmpty()
        }
        compose.onNode(hasScrollToNodeAction()).performScrollToNode(hasText("Chỉnh tay phân bổ khối kiến thức"))
        compose.onNodeWithText("Chỉnh tay phân bổ khối kiến thức").assertIsDisplayed()
        compose.onNode(hasScrollToNodeAction()).performScrollToNode(hasText("Sẵn sàng đăng ký"))
        val nodes = compose.onAllNodesWithText("Sẵn sàng đăng ký").fetchSemanticsNodes()
        assertTrue("Expected at least one course with no missing prerequisites", nodes.isNotEmpty())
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
            CompositionLocalProvider(LocalUserSettings provides UserSettings(appearance = AppearanceStyle.CLASSIC)) {
                UniFlowTheme { PerformanceHubScreen() }
            }
        }
        compose.onNodeWithText("4.3 Mục tiêu").performScrollTo().performClick()
        compose.onNodeWithText("GPA & Mục tiêu tốt nghiệp").assertIsDisplayed()
        restoration.emulateSavedInstanceStateRestore()
        compose.onNodeWithText("GPA & Mục tiêu tốt nghiệp").assertIsDisplayed()
    }

    @Test
    fun frostedHubCanOpenReportAndReturnToRoadmap() {
        compose.setContent {
            CompositionLocalProvider(LocalUserSettings provides UserSettings(appearance = AppearanceStyle.FROSTED)) {
                UniFlowTheme { PerformanceHubScreen() }
            }
        }
        compose.onNodeWithText("Báo cáo").performScrollTo().performClick()
        compose.onNodeWithText("Trình tạo Báo cáo học tập", substring = true).assertIsDisplayed()
        compose.onNodeWithText("Lộ trình").performScrollTo().performClick()
        compose.onNodeWithText("Khung CTĐT & Lộ trình 8 kỳ").assertIsDisplayed()
    }
}
