package vn.hcmus.uniflow.core.auth

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.platform.LocalResources
import vn.hcmus.uniflow.R
import androidx.compose.ui.platform.LocalContext
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.*
import androidx.compose.ui.unit.dp
import androidx.credentials.exceptions.*
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.FirebaseTooManyRequestsException
import com.google.firebase.auth.FirebaseAuthException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import vn.hcmus.uniflow.BuildConfig
import vn.hcmus.uniflow.core.settings.*

@Composable
fun AuthScreen(repository: AuthRepository, usesEmulator: Boolean, googleSignIn: (suspend () -> String)? = null) {
    val strings = LocalResources.current
    var email by rememberSaveable { mutableStateOf("") }
    // Do not put passwords or Google tokens in saved instance state.
    var password by remember { mutableStateOf("") }
    var visible by remember { mutableStateOf(false) }
    var creating by rememberSaveable { mutableStateOf(false) }
    var emailTouched by remember { mutableStateOf(false) }
    var passwordTouched by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<AuthIssue?>(null) }
    val scope = rememberCoroutineScope()
    val focus = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    val layout = LocalUserSettings.current
    val emailError = AuthInput.emailError(email).localized()
    val passwordError = AuthInput.passwordError(password, creating).localized()
    fun submit(google: Boolean = false) {
        if (busy) return
        if (!google && (emailError != null || passwordError != null)) {
            emailTouched = true; passwordTouched = true; return
        }
        if (google && googleSignIn == null) return
        busy = true; message = null; focus.clearFocus(); keyboard?.hide()
        scope.launch {
            try {
                when {
                    google -> repository.signInWithGoogle(googleSignIn!!())
                    creating -> repository.signUp(email.trim(), password)
                    else -> repository.signIn(email.trim(), password)
                }
            } catch (error: CancellationException) { throw error }
            catch (_: GetCredentialCancellationException) { /* User dismissed the Google account chooser. */ }
            catch (_: NoCredentialException) { message = AuthIssue.GOOGLE_NO_ACCOUNT }
            catch (_: GetCredentialProviderConfigurationException) { message = AuthIssue.GOOGLE_SERVICE_MISSING }
            catch (error: FirebaseAuthException) { message = AuthInput.firebaseMessage(error.errorCode) }
            catch (_: FirebaseNetworkException) { message = AuthIssue.NETWORK }
            catch (_: FirebaseTooManyRequestsException) { message = AuthIssue.RATE_LIMITED }
            catch (_: Exception) { message = AuthIssue.FAILED }
            finally { busy = false }
        }
    }
    Column(Modifier.fillMaxSize().imePadding().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(layout.gap)) {
        Text(if (creating) strings.getString(R.string.auth_create) else strings.getString(R.string.auth_welcome), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold)
        Text(strings.getString(R.string.auth_subtitle), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        if (BuildConfig.DEBUG) Text(if (usesEmulator) strings.getString(R.string.auth_local) else strings.getString(R.string.auth_cloud),
            style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        if (!usesEmulator) {
            OutlinedButton(shape = RoundedCornerShape(8.dp), onClick = { submit(google = true) }, enabled = !busy && googleSignIn != null,
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("auth-google")) { Text(strings.getString(R.string.auth_google)) }
            if (googleSignIn == null) Text(strings.getString(R.string.auth_google_not_configured),
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                HorizontalDivider(Modifier.weight(1f).padding(top = 10.dp)); Text(strings.getString(R.string.auth_or), style = MaterialTheme.typography.bodySmall); HorizontalDivider(Modifier.weight(1f).padding(top = 10.dp))
            }
        }
        OutlinedTextField(email, onValueChange = { if (it.length <= 512) { email = it; message = null } }, label = { Text(strings.getString(R.string.auth_email)) },
            singleLine = true, enabled = !busy, isError = emailTouched && emailError != null,
            supportingText = { if (emailTouched && emailError != null) Text(emailError) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, autoCorrectEnabled = false, imeAction = ImeAction.Next),
            modifier = Modifier.fillMaxWidth().testTag("auth-email").onFocusChanged { if (it.isFocused) emailTouched = true })
        OutlinedTextField(password, onValueChange = { if (it.length <= 4096) { password = it; message = null } }, label = { Text(strings.getString(R.string.auth_password)) },
            singleLine = true, enabled = !busy, isError = passwordTouched && passwordError != null,
            supportingText = { Text(if (passwordTouched && passwordError != null) passwordError else if (creating) strings.getString(R.string.auth_password_hint) else "") },
            visualTransformation = if (visible) VisualTransformation.None else PasswordVisualTransformation(),
            trailingIcon = { TextButton(onClick = { visible = !visible }, enabled = !busy) { Text(if (visible) strings.getString(R.string.auth_hide) else strings.getString(R.string.auth_show)) } },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done),
            keyboardActions = androidx.compose.foundation.text.KeyboardActions(onDone = { submit() }),
            modifier = Modifier.fillMaxWidth().testTag("auth-password").onFocusChanged { if (it.isFocused) passwordTouched = true })
        message?.let { Text(it.localized().orEmpty(), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium) }
        Button(shape = RoundedCornerShape(8.dp), onClick = { submit() }, enabled = !busy && emailError == null && passwordError == null,
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("auth-submit")) {
            if (busy) { CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp); Spacer(Modifier.width(8.dp)) }
            Text(if (busy) strings.getString(R.string.auth_busy) else if (creating) strings.getString(R.string.auth_create) else strings.getString(R.string.auth_welcome))
        }
        TextButton(onClick = { creating = !creating; message = null; passwordTouched = false }, enabled = !busy,
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
            Text(if (creating) strings.getString(R.string.auth_to_signin) else strings.getString(R.string.auth_to_signup))
        }
        Spacer(Modifier.height(12.dp))
    }
}
