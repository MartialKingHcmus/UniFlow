package vn.hcmus.uniflow.core.designsystem

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import vn.hcmus.uniflow.core.designsystem.theme.UniFlowTheme

@RunWith(AndroidJUnit4::class)
class AppTabsTest {
    @get:Rule val compose = createComposeRule()

    @Test fun labelsInScrollingTabsKeepTheirWidth() {
        compose.setContent { UniFlowTheme { AppPillTabs(listOf("Chương trình", "Cơ hội"), 1, {}) } }
        compose.onNodeWithText("Chương trình").assertIsDisplayed()
        val selected = compose.onNodeWithText("Cơ hội").assertIsDisplayed().assertIsSelected()
        val bounds = selected.getUnclippedBoundsInRoot()
        assertTrue(bounds.right - bounds.left > 24.dp)
    }
}
