package vn.hcmus.uniflow.core.settings

import android.graphics.Bitmap
import android.graphics.Color
import android.net.Uri
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import java.io.File
import java.util.UUID
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.runBlocking
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import vn.hcmus.uniflow.R
import vn.hcmus.uniflow.core.auth.SessionScope
import vn.hcmus.uniflow.core.auth.SessionState
import vn.hcmus.uniflow.core.designsystem.theme.UniFlowTheme

@RunWith(AndroidJUnit4::class)
class AccountAvatarTest {
    @get:Rule val compose = createComposeRule()

    @Test fun switchingAccountsHidesThePreviousPhoto() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val context = instrumentation.targetContext
        val first = account()
        val second = account()
        val input = File.createTempFile("avatar-test", ".png", context.cacheDir)
        try {
            val bitmap = Bitmap.createBitmap(16, 16, Bitmap.Config.ARGB_8888).apply { eraseColor(Color.BLUE) }
            input.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
            bitmap.recycle()
            runBlocking { DeviceAvatar.save(context, first.uid, Uri.fromFile(input)) }
            val visible = mutableStateOf(first)
            val current = MutableStateFlow<SessionState>(first)
            val dark = mutableStateOf(false)
            val label = context.getString(R.string.settings_avatar)
            compose.setContent {
                UniFlowTheme(darkTheme = dark.value) {
                    val active = visible.value
                    SettingsScreen(
                        settings = UserSettings(), email = "avatar-review@example.test",
                        displayName = null, avatar = null, signedIn = true, passwordProvider = false,
                        busy = false, error = false, dismiss = {}, signOut = {}, updateAccount = { _, _, _, _ -> },
                        openNotifications = {}, theme = {}, density = {}, date = {}, time = {}, appearance = {}, reduceMotion = {},
                        accountAvatar = {
                            key(active.scope) {
                                AccountAvatar(active, current, currentUid = { (current.value as? SessionState.SignedIn)?.uid })
                            }
                        })
                }
            }
            compose.onNodeWithTag("setting-account").performScrollTo().performClick()
            compose.waitUntil(5_000) { compose.onAllNodesWithContentDescription(label).fetchSemanticsNodes().size == 1 }
            if (InstrumentationRegistry.getArguments().getString("avatarEvidence") == "true") {
                screenshot("avatar-light.png")
                compose.runOnIdle { dark.value = true }
                compose.waitForIdle()
                screenshot("avatar-dark.png")
            }
            compose.runOnIdle {
                first.scope.cancel()
                current.value = second
                visible.value = second
            }
            compose.onNodeWithContentDescription(label).assertDoesNotExist()
        } finally {
            input.delete()
            first.scope.cancel()
            second.scope.cancel()
        }
    }

    private fun screenshot(name: String) {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val bitmap = instrumentation.uiAutomation.takeScreenshot()
        File(instrumentation.targetContext.cacheDir, name).outputStream().use {
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, it)
        }
        bitmap.recycle()
    }

    private fun account(): SessionState.SignedIn {
        val uid = UUID.randomUUID().toString()
        return SessionState.SignedIn(uid, null, SessionScope(uid, CoroutineScope(SupervisorJob())))
    }
}
