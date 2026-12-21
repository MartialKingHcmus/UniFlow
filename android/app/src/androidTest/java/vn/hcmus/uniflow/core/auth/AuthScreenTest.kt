package vn.hcmus.uniflow.core.auth

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Assert.*
import org.junit.Assume.assumeTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import vn.hcmus.uniflow.BuildConfig
import vn.hcmus.uniflow.core.designsystem.theme.UniFlowTheme

/** UI contracts plus an opt-in sandbox sign-in on the Cloud mock build. */
@RunWith(AndroidJUnit4::class)
class AuthScreenTest {
    @get:Rule val compose = createComposeRule()
    private class FakeAuth : AuthRepository {
        override val state = MutableStateFlow<AuthState>(AuthState.SignedOut)
        var emailCalls = 0
        var credentials: Pair<String, String>? = null
        var token: String? = null
        override fun currentUid(): String? = null
        override suspend fun signIn(email: String, password: String) {
            emailCalls++
            credentials = email to password
        }
        override suspend fun signUp(email: String, password: String) { emailCalls++ }
        override suspend fun signInWithGoogle(idToken: String) { token = idToken }
        override fun signOut() {}
    }
    @Test fun missingOAuthConfigDisablesGoogleButAllowsEmail() {
        val auth = FakeAuth()
        compose.setContent { UniFlowTheme { AuthScreen(auth, false, demoPassword = "") } }
        compose.onNodeWithTag("auth-google").assertIsNotEnabled()
        compose.onNodeWithTag("auth-demo-toggle").assertDoesNotExist()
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
    @Test fun githubSignInUsesItsProviderWithoutAnEmailPasswordForm() {
        val auth = FakeAuth()
        var githubCalls = 0
        compose.setContent {
            UniFlowTheme {
                AuthScreen(auth, false, googleSignIn = { "google" }, githubSignIn = { githubCalls++ })
            }
        }
        compose.onNodeWithTag("auth-github").performClick()
        compose.runOnIdle {
            assertEquals(1, githubCalls)
            assertEquals(0, auth.emailCalls)
            assertNull(auth.token)
        }
    }
    @Test fun emulatorDoesNotOfferRealGoogleAccounts() {
        compose.setContent { UniFlowTheme { AuthScreen(FakeAuth(), true, googleSignIn = { fail("Local mode must not request Google credentials"); "" }) } }
        compose.onNodeWithTag("auth-google").assertDoesNotExist()
    }
    @Test fun localTestButtonsSignInWithoutEnteringCredentials() {
        val auth = FakeAuth()
        compose.setContent { UniFlowTheme { AuthScreen(auth, true) } }
        compose.onNodeWithTag("auth-demo-owner").assertDoesNotExist()
        compose.onNodeWithTag("auth-demo-toggle").performClick()
        val roles = listOf("owner", "leader", "member", "teammate", "outsider")
        roles.forEach { role ->
            compose.onNodeWithTag("auth-demo-$role").performScrollTo().assertIsEnabled().performClick()
            compose.runOnIdle { assertEquals("p1-$role@example.test" to "12345678", auth.credentials) }
        }
        compose.runOnIdle { assertEquals(roles.size, auth.emailCalls) }
    }
    @Test fun cloudTestButtonUsesTheConfiguredSandboxAccount() {
        val auth = FakeAuth()
        compose.setContent { UniFlowTheme { AuthScreen(auth, false, demoPassword = "sandbox-fixture", googleSignIn = { "google" }) } }
        compose.onNodeWithTag("auth-google").assertIsEnabled()
        compose.onNodeWithTag("auth-demo-toggle").performClick()
        compose.onNodeWithTag("auth-demo-owner").performScrollTo().performClick()
        compose.runOnIdle {
            assertEquals("p1-owner@example.test" to "sandbox-fixture", auth.credentials)
            assertNull(auth.token)
        }
    }
    @Test fun sandboxOwnerButtonSignsInToFirebase() {
        assumeTrue(BuildConfig.CLOUD_MOCK_PASSWORD.isNotEmpty())
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val options = FirebaseApp.getInstance().options
        assertEquals("uniflow-test-c5cb2", options.projectId)
        // Keep the tester's regular Firebase session separate from the instrumentation run.
        val app = FirebaseApp.initializeApp(context, options, "sandbox-auth-test")
        val firebase = FirebaseAuth.getInstance(app)
        firebase.signOut()
        try {
            compose.setContent { UniFlowTheme { AuthScreen(FirebaseAuthRepository(firebase), false) } }
            compose.onNodeWithTag("auth-demo-toggle").performClick()
            compose.onNodeWithTag("auth-demo-owner").performScrollTo().performClick()
            compose.waitUntil(30_000) { firebase.currentUser?.uid == "tv3-p1-mock-owner" }
        } finally {
            firebase.signOut()
            app.delete()
        }
    }
}
