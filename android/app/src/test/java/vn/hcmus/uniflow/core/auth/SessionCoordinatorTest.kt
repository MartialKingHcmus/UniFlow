package vn.hcmus.uniflow.core.auth

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotSame
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class SessionCoordinatorTest {
    @Test fun transitionsManageUidScopedLifetimesAndDirectAccountSwitch() {
        val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        try {
            val auth = FakeAuthRepository()
            val coordinator = SessionCoordinator(auth, appScope, Dispatchers.Unconfined)

            assertTrue(coordinator.state.value is SessionState.Bootstrapping)

            auth.emit(AuthState.SignedIn("uid-a", "a@example.test"))
            val sessionA = coordinator.state.value as SessionState.SignedIn
            assertEquals("uid-a", sessionA.uid)
            assertEquals("a@example.test", sessionA.email)
            assertTrue(sessionA.scope.isActive)

            // Same UID with refreshed email retains the active scope.
            auth.emit(AuthState.SignedIn("uid-a", "a-new@example.test"))
            val refreshedA = coordinator.state.value as SessionState.SignedIn
            assertSame(sessionA.scope, refreshedA.scope)
            assertEquals("a-new@example.test", refreshedA.email)
            assertTrue(sessionA.scope.isActive)

            // Switching directly from A to B cancels A's scope before starting B's scope.
            auth.emit(AuthState.SignedIn("uid-b", "b@example.test"))
            val sessionB = coordinator.state.value as SessionState.SignedIn
            assertEquals("uid-b", sessionB.uid)
            assertFalse(sessionA.scope.isActive)
            assertTrue(sessionB.scope.isActive)
            assertNotSame(sessionA.scope, sessionB.scope)

            // Explicit signOut cancels B's scope immediately.
            coordinator.signOut()
            assertFalse(sessionB.scope.isActive)
            assertTrue(coordinator.state.value is SessionState.SignedOut)
            assertEquals(1, auth.signOutCalls)

            // Re-signing in with A allocates a brand-new scope rather than reusing the cancelled one.
            auth.emit(AuthState.SignedIn("uid-a", "a@example.test"))
            val restartedA = coordinator.state.value as SessionState.SignedIn
            assertTrue(restartedA.scope.isActive)
            assertNotSame(sessionA.scope, restartedA.scope)
        } finally {
            appScope.cancel()
        }
    }

    @Test fun childCoroutineCancellationInsideSessionDoesNotBreakCoordinator() {
        val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        try {
            val auth = FakeAuthRepository()
            val coordinator = SessionCoordinator(auth, appScope, Dispatchers.Unconfined)
            auth.emit(AuthState.SignedIn("uid-a", null))
            val signedIn = coordinator.state.value as SessionState.SignedIn

            val job = signedIn.scope.coroutineScope.launch {
                throw CancellationException("Child cancelled")
            }
            assertTrue(job.isCancelled)
            assertTrue(signedIn.scope.isActive)
            assertTrue(appScope.isActive)
        } finally {
            appScope.cancel()
        }
    }

    @Test fun staleSignedInEventAfterSignOutOrAccountSwitchIsIgnored() {
        val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        try {
            val auth = FakeAuthRepository()
            val coordinator = SessionCoordinator(auth, appScope, Dispatchers.Unconfined)

            auth.emit(AuthState.SignedIn("uid-a", "a@example.test"))
            val sessionA = coordinator.state.value as SessionState.SignedIn
            assertEquals("uid-a", sessionA.uid)

            // Sign out makes currentUid() null; a late SignedIn("uid-a") replay must stay SignedOut.
            coordinator.signOut()
            assertTrue(coordinator.state.value is SessionState.SignedOut)
            auth.emitStateOnly(AuthState.SignedIn("uid-a", "a@example.test"))
            assertTrue(coordinator.state.value is SessionState.SignedOut)
            assertFalse(sessionA.scope.isActive)

            // Switch to B; a stale SignedIn("uid-a") arrival must not override active B session.
            auth.emit(AuthState.SignedIn("uid-b", "b@example.test"))
            val sessionB = coordinator.state.value as SessionState.SignedIn
            auth.emitStateOnly(AuthState.SignedIn("uid-a", "a@example.test"))
            val afterStale = coordinator.state.value as SessionState.SignedIn
            assertEquals("uid-b", afterStale.uid)
            assertSame(sessionB.scope, afterStale.scope)
            assertTrue(sessionB.scope.isActive)
        } finally {
            appScope.cancel()
        }
    }

    private class FakeAuthRepository : AuthRepository {
        private val flow = MutableStateFlow<AuthState>(AuthState.Loading)
        override val state: Flow<AuthState> = flow
        private var authoritativeUid: String? = null
        var signOutCalls = 0
            private set

        fun emit(authState: AuthState) {
            authoritativeUid = (authState as? AuthState.SignedIn)?.uid
            flow.value = authState
        }

        fun emitStateOnly(authState: AuthState) {
            flow.value = authState
        }

        override fun currentUid(): String? = authoritativeUid
        override suspend fun signIn(email: String, password: String) = Unit
        override suspend fun signUp(email: String, password: String) = Unit
        override suspend fun signInWithGoogle(idToken: String) = Unit
        override fun signOut() {
            signOutCalls++
            authoritativeUid = null
            flow.value = AuthState.SignedOut
        }
    }
}
