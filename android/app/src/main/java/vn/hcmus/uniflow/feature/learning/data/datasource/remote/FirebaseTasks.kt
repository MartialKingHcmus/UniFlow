package vn.hcmus.uniflow.feature.learning.data.datasource.remote

import com.google.android.gms.tasks.Task
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.suspendCancellableCoroutine

internal suspend fun <T> Task<T>.awaitLearning(): T = suspendCancellableCoroutine { continuation ->
    addOnCompleteListener { result ->
        if (!continuation.isActive) return@addOnCompleteListener
        when {
            result.isCanceled -> continuation.cancel()
            result.isSuccessful -> continuation.resume(result.result)
            else -> continuation.resumeWithException(result.exception ?: IllegalStateException("Firebase request failed"))
        }
    }
}

internal suspend fun <T> learningResult(action: suspend () -> T): Result<T> = try {
    Result.success(action())
} catch (cancelled: CancellationException) {
    throw cancelled
} catch (error: Exception) {
    Result.failure(error)
}
