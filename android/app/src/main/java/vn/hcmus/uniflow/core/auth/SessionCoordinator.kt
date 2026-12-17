package vn.hcmus.uniflow.core.auth

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class SessionScope(
    val uid: String,
    val coroutineScope: CoroutineScope,
) {
    val isActive: Boolean
        get() = coroutineScope.isActive

    fun cancel() {
        coroutineScope.cancel()
    }
}

sealed interface SessionState {
    data object Bootstrapping : SessionState
    data object SignedOut : SessionState
    data class SignedIn(
        val uid: String,
        val email: String?,
        val scope: SessionScope,
    ) : SessionState
}

/** Coordinates Firebase Auth transitions with per-UID coroutine scope lifetimes. */
class SessionCoordinator(
    private val auth: AuthRepository,
    appScope: CoroutineScope,
    private val dispatcher: CoroutineDispatcher = Dispatchers.Default,
) {
    private val lock = Any()
    private val mutableState = MutableStateFlow<SessionState>(SessionState.Bootstrapping)
    val state: StateFlow<SessionState> = mutableState.asStateFlow()

    init {
        appScope.launch {
            try {
                auth.state.collect { authState ->
                    when (authState) {
                        AuthState.Loading -> Unit
                        AuthState.SignedOut -> clearActiveScope()
                        is AuthState.SignedIn -> activateScope(authState.uid, authState.email)
                    }
                }
            } catch (cancelled: CancellationException) {
                clearActiveScope()
                throw cancelled
            }
        }
    }

    fun signOut() {
        clearActiveScope()
        auth.signOut()
    }

    private fun activateScope(uid: String, email: String?) {
        synchronized(lock) {
            val liveUid = auth.currentUid()
            if (liveUid != uid) {
                if (liveUid == null) {
                    clearActiveScope()
                }
                return
            }
            val current = mutableState.value as? SessionState.SignedIn
            if (current != null && current.uid == uid && current.scope.isActive) {
                if (current.email != email) {
                    mutableState.value = current.copy(email = email)
                }
                return
            }
            current?.scope?.cancel()
            val freshScope = SessionScope(uid, CoroutineScope(SupervisorJob() + dispatcher))
            mutableState.value = SessionState.SignedIn(uid, email, freshScope)
        }
    }

    private fun clearActiveScope() {
        synchronized(lock) {
            val current = mutableState.value as? SessionState.SignedIn
            current?.scope?.cancel()
            if (mutableState.value !is SessionState.SignedOut) {
                mutableState.value = SessionState.SignedOut
            }
        }
    }
}
