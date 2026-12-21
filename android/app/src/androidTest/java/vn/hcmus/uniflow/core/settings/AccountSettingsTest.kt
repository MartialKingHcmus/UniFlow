package vn.hcmus.uniflow.core.settings

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.*
import org.junit.runner.RunWith
import vn.hcmus.uniflow.R
import vn.hcmus.uniflow.core.designsystem.theme.UniFlowTheme

@RunWith(AndroidJUnit4::class)
class AccountSettingsTest {
    @get:Rule val compose = createComposeRule()
    private fun text(id: Int) = InstrumentationRegistry.getInstrumentation().targetContext.getString(id)
    @Test fun signOutRequiresConfirmationAndCancelPreservesSession() {
        var signOuts = 0
        compose.setContent {
            UniFlowTheme {
                SettingsScreen(
                    settings = UserSettings(),
                    email = "demo@example.test",
                    displayName = null,
                    avatarUrl = null,
                    signedIn = true,
                    passwordProvider = false,
                    busy = false,
                    error = false,
                    dismiss = {},
                    signOut = { signOuts++ },
                    updateAccount = { _, _, _, _ -> },
                    pickAvatar = {},
                    openNotifications = {},
                    theme = {},
                    density = {},
                    date = {},
                    time = {},
                    appearance = {},
                    reduceMotion = {},
                )
            }
        }
        compose.onNodeWithTag("setting-account").performScrollTo().performClick()
        compose.onNodeWithText(text(R.string.settings_sign_out)).performClick()
        compose.onNodeWithText(text(R.string.settings_sign_out_title)).assertExists()
        compose.onNodeWithText(text(R.string.common_cancel)).performClick()
        compose.runOnIdle { Assert.assertEquals(0, signOuts) }
        compose.onNodeWithTag("setting-account").performScrollTo().performClick()
        compose.onNodeWithText(text(R.string.settings_sign_out)).performClick()
        compose.onNodeWithText(text(R.string.settings_sign_out)).performClick()
        compose.runOnIdle { Assert.assertEquals(1, signOuts) }
    }
}
