package vn.hcmus.uniflow.core.auth

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import vn.hcmus.uniflow.core.designsystem.theme.UniFlowTheme

/** Isolated UI contract tests: no Google account chooser or Firebase requests. */
@RunWith(AndroidJUnit4::class)
class AuthScreenTest {
    @get:Rule val compose = createComposeRule()
    private class FakeAuth : AuthRepository {
        override val state = MutableStateFlow<AuthState>(AuthState.SignedOut)
        var emailCalls = 0
        var token: String? = null
        override fun currentUid(): String? = null
        override suspend fun signIn(email: String, password: String) { emailCalls++ }
        override suspend fun signUp(email: String, password: String) { emailCalls++ }
        override suspend fun signInWithGoogle(idToken: String) { token = idToken }
        override fun signOut() {}
    }
    @Test fun missingOAuthConfigDisablesGoogleButAllowsEmail() {
        val auth = FakeAuth()
        compose.setContent { UniFlowTheme { AuthScreen(auth, false) } }
        compose.onNodeWithTag("auth-google").assertIsNotEnabled()
        compose.onNodeWithTag("auth-email").performTextInput("nam@example.test")
        compose.onNodeWithTag("auth-password").performTextInput("12345678")
        compose.onNodeWithTag("auth-submit").performScrollTo().assertIsEnabled().performClick()
        compose.runOnIdle { assertEquals(1, auth.emailCalls); assertNull(auth.token) }
    }
    @Test fun googleTokenIsExchangedWithoutRequiringAnEmailPasswordForm() {
        val auth = FakeAuth()
        compose.setContent { UniFlowTheme { AuthScreen(auth, false, googleSignIn = { "test-id-token" }) } }
        compose.onNodeWithTag("auth-google").performClick()
        compose.runOnIdle { assertEquals("test-id-token", auth.token); assertEquals(0, auth.emailCalls) }
    }
    @Test fun cancellingGoogleNeverSignsInAndLetsUserRetry() {
        val auth = FakeAuth()
        compose.setContent { UniFlowTheme { AuthScreen(auth, false, googleSignIn = { throw GetCredentialCancellationException() }) } }
        compose.onNodeWithTag("auth-google").performClick().assertIsEnabled()
        compose.runOnIdle { assertNull(auth.token); assertEquals(0, auth.emailCalls) }
    }
    @Test fun emulatorDoesNotOfferRealGoogleAccounts() {
        compose.setContent { UniFlowTheme { AuthScreen(FakeAuth(), true, googleSignIn = { fail("Local mode must not request Google credentials"); "" }) } }
        compose.onNodeWithTag("auth-google").assertDoesNotExist()
    }
}
