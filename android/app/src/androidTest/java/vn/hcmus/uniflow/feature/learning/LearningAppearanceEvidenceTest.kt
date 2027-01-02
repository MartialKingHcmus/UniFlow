package vn.hcmus.uniflow.feature.learning

import android.graphics.Bitmap
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import java.io.File
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import vn.hcmus.uniflow.core.designsystem.AppBackdrop
import vn.hcmus.uniflow.core.designsystem.theme.UniFlowTheme
import vn.hcmus.uniflow.core.settings.AppearanceStyle
import vn.hcmus.uniflow.core.settings.LocalUserSettings
import vn.hcmus.uniflow.core.settings.UserSettings
import vn.hcmus.uniflow.feature.learning.domain.model.CourseItem
import vn.hcmus.uniflow.feature.learning.domain.model.CourseSummary
import vn.hcmus.uniflow.feature.learning.ui.screen.MyCoursesScreen
import vn.hcmus.uniflow.feature.learning.ui.state.MyCoursesUiState

@RunWith(AndroidJUnit4::class)
class LearningAppearanceEvidenceTest {
    @get:Rule val compose = createComposeRule()

    @Test fun courseCardsRenderInAllAppearanceModes() {
        val appearance = mutableStateOf(AppearanceStyle.CLASSIC)
        val dark = mutableStateOf(false)
        val title = "Data Structures"
        val state = MyCoursesUiState.Success(emptyList(), null, "", false,
            listOf(CourseSummary(CourseItem("cs101", "s1", "CS101", title), 3, 2, 60),
                CourseSummary(CourseItem("cs202", "s1", "CS202", "Databases"), 2, 1, null)))
        compose.setContent {
            CompositionLocalProvider(LocalUserSettings provides UserSettings(appearance = appearance.value)) {
                UniFlowTheme(darkTheme = dark.value) {
                    AppBackdrop {
                        Box(Modifier.fillMaxSize().safeDrawingPadding()) { MyCoursesScreen(state, {}) }
                    }
                }
            }
        }
        for (style in AppearanceStyle.entries) {
            for (isDark in listOf(false, true)) {
                compose.runOnIdle { appearance.value = style; dark.value = isDark }
                compose.onNodeWithText(title).assertIsDisplayed()
                if (InstrumentationRegistry.getArguments().getString("learningEvidence") == "true") {
                    val theme = if (isDark) "dark" else "light"
                    capture("learning-${style.name.lowercase()}-$theme.png")
                }
            }
        }
    }

    private fun capture(name: String) {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val image = compose.onRoot().captureToImage().asAndroidBitmap()
        File(instrumentation.targetContext.cacheDir, name).outputStream().use {
            check(image.compress(Bitmap.CompressFormat.PNG, 100, it))
        }
        image.recycle()
    }
}
