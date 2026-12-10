package vn.hcmus.uniflow.core.auth

import com.google.android.gms.tasks.Task
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlinx.coroutines.suspendCancellableCoroutine

class FirebaseAuthRepository(private val firebase: FirebaseAuth) : AuthRepository {
    override val state: Flow<AuthState> = callbackFlow {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            val user = auth.currentUser
            trySend(if (user == null) AuthState.SignedOut else AuthState.SignedIn(user.uid, user.email))
        }
        firebase.addAuthStateListener(listener)
        awaitClose { firebase.removeAuthStateListener(listener) }
    }

    override fun currentUid(): String? = firebase.currentUser?.uid

    override suspend fun signIn(email: String, password: String) {
        require(email.isNotBlank() && password.isNotBlank()) { "Nhập email và mật khẩu" }
        firebase.signInWithEmailAndPassword(email.trim(), password).awaitResult()
    }

    override suspend fun signUp(email: String, password: String) {
        require(email.isNotBlank() && password.isNotBlank()) { "Nhập email và mật khẩu" }
        firebase.createUserWithEmailAndPassword(email.trim(), password).awaitResult()
    }

    override fun signOut() = firebase.signOut()
}

private suspend fun <T> Task<T>.awaitResult(): T = suspendCancellableCoroutine { continuation ->
    addOnCompleteListener { task ->
        if (continuation.isActive) {
            if (task.isSuccessful) continuation.resume(task.result)
            else continuation.resumeWithException(task.exception ?: IllegalStateException("Firebase operation failed"))
        }
    }
}
