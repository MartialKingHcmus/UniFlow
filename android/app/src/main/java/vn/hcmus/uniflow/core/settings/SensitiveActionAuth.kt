package vn.hcmus.uniflow.core.settings

import android.app.Activity
import android.hardware.biometrics.BiometricManager
import android.hardware.biometrics.BiometricPrompt
import android.os.Build
import android.os.CancellationSignal
import androidx.annotation.RequiresApi
import kotlinx.coroutines.suspendCancellableCoroutine
import vn.hcmus.uniflow.R
import kotlin.coroutines.resume

/** Local confirmation. The backend still checks the user's role and document version. */
suspend fun confirmSensitiveAction(activity: Activity, allowDeviceCredential: Boolean = false): Boolean {
    if (Build.VERSION.SDK_INT < 30 || activity.isFinishing || activity.isDestroyed) return false
    return authenticate(activity, allowDeviceCredential)
}

@RequiresApi(30)
private suspend fun authenticate(activity: Activity, allowDeviceCredential: Boolean): Boolean =
    suspendCancellableCoroutine { continuation ->
        val strong = BiometricManager.Authenticators.BIOMETRIC_STRONG
        val methods = if (allowDeviceCredential) strong or BiometricManager.Authenticators.DEVICE_CREDENTIAL else strong
        val manager = activity.getSystemService(BiometricManager::class.java)
        if (manager?.canAuthenticate(methods) != BiometricManager.BIOMETRIC_SUCCESS) {
            continuation.resume(false)
            return@suspendCancellableCoroutine
        }
        val signal = CancellationSignal()
        continuation.invokeOnCancellation { signal.cancel() }
        val builder = BiometricPrompt.Builder(activity)
            .setTitle(activity.getString(R.string.settings_biometric_prompt))
            .setAllowedAuthenticators(methods)
        if (!allowDeviceCredential) {
            builder.setNegativeButton(activity.getString(R.string.common_cancel), activity.mainExecutor) { _, _ ->
                if (continuation.isActive) continuation.resume(false)
            }
        }
        builder.build().authenticate(signal, activity.mainExecutor, object : BiometricPrompt.AuthenticationCallback() {
            override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult?) {
                if (continuation.isActive) continuation.resume(true)
            }
            override fun onAuthenticationError(errorCode: Int, errString: CharSequence?) {
                if (continuation.isActive) continuation.resume(false)
            }
        })
    }
