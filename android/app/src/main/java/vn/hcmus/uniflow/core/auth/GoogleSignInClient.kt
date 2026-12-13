package vn.hcmus.uniflow.core.auth

import android.app.Activity
import android.content.Context
import android.content.MutableContextWrapper
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.ClearCredentialException
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential

/** Gets an ID token; Firebase Auth validates it in signInWithCredential. Never persist or log it. */
class GoogleSignInClient(context: Context) {
    private val app = context.applicationContext
    private val manager = CredentialManager.create(app)
    // The Google Services plugin generates this resource only when the JSON includes a web OAuth client.
    private val webClientId: String? = app.resources.getIdentifier("default_web_client_id", "string", app.packageName)
        .takeIf { it != 0 }?.let(app::getString)?.takeIf { it.endsWith(".apps.googleusercontent.com") }
    val configured: Boolean get() = webClientId != null

    suspend fun idToken(activity: Activity): String {
        val clientId = checkNotNull(webClientId) { "Google Sign-In is not configured" }
        val option = GetSignInWithGoogleOption.Builder(clientId).build()
        val result = manager.getCredential(MutableContextWrapper(activity), GetCredentialRequest(listOf(option)))
        val credential = result.credential
        check(credential is CustomCredential && credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
            "Unexpected Google credential type"
        }
        return GoogleIdTokenCredential.createFrom(credential.data).idToken
    }

    suspend fun clearSession() {
        try { manager.clearCredentialState(ClearCredentialStateRequest()) }
        catch (_: ClearCredentialException) {
            // Firebase sign-out must still complete when the device credential provider is unavailable.
        }
    }
}
