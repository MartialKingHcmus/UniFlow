package vn.hcmus.uniflow.core.auth

import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.platform.LocalResources
import vn.hcmus.uniflow.R
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.*
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.credentials.exceptions.*
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.FirebaseTooManyRequestsException
import com.google.firebase.auth.FirebaseAuthException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import vn.hcmus.uniflow.BuildConfig
import vn.hcmus.uniflow.core.designsystem.UniFlowIcons
import vn.hcmus.uniflow.core.settings.*

private val demoAccounts = listOf(
    "owner" to R.string.auth_test_owner,
    "leader" to R.string.auth_test_leader,
    "member" to R.string.auth_test_member,
    "teammate" to R.string.auth_test_teammate,
    "outsider" to R.string.auth_test_outsider
)

@Composable
fun AuthScreen(
    repository: AuthRepository,
    usesEmulator: Boolean,
    demoPassword: String = if (usesEmulator) "12345678" else BuildConfig.CLOUD_MOCK_PASSWORD,
    googleSignIn: (suspend () -> String)? = null,
    githubSignIn: (suspend () -> Unit)? = null
) {
    val strings = LocalResources.current
    var email by rememberSaveable { mutableStateOf("") }
    // Do not put passwords or Google tokens in saved instance state.
    var password by remember { mutableStateOf("") }
    var visible by remember { mutableStateOf(false) }
    var creating by rememberSaveable { mutableStateOf(false) }
    var showTestAccounts by rememberSaveable { mutableStateOf(false) }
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
    fun submit(google: Boolean = false, demoRole: String? = null, github: Boolean = false) {
        if (busy) return
        if (!google && !github && demoRole == null && (emailError != null || passwordError != null)) {
            emailTouched = true; passwordTouched = true; return
        }
        if (google && googleSignIn == null) return
        val submittedEmail = if (demoRole == null) email.trim() else "p1-$demoRole@example.test"
        val submittedPassword = if (demoRole == null) password else demoPassword
        val register = creating && demoRole == null
        busy = true; message = null; focus.clearFocus(); keyboard?.hide()
        scope.launch {
            try {
                when {
                    github -> githubSignIn?.invoke()
                    google -> repository.signInWithGoogle(googleSignIn!!())
                    register -> repository.signUp(submittedEmail, submittedPassword)
                    else -> repository.signIn(submittedEmail, submittedPassword)
                }
            } catch (error: CancellationException) { throw error }
            catch (_: GetCredentialCancellationException) { /* User dismissed the Google account chooser. */ }
            catch (_: NoCredentialException) { message = AuthIssue.GOOGLE_NO_ACCOUNT }
            catch (_: GetCredentialProviderConfigurationException) { message = AuthIssue.GOOGLE_SERVICE_MISSING }
            catch (error: FirebaseAuthException) {
                message = if (github && error.errorCode == "ERROR_ACCOUNT_EXISTS_WITH_DIFFERENT_CREDENTIAL") {
                    creating = false
                    AuthIssue.GITHUB_ACCOUNT_EXISTS
                } else AuthInput.firebaseMessage(error.errorCode)
            }
            catch (_: FirebaseNetworkException) { message = AuthIssue.NETWORK }
            catch (_: FirebaseTooManyRequestsException) { message = AuthIssue.RATE_LIMITED }
            catch (_: Exception) { message = AuthIssue.FAILED }
            finally { busy = false }
        }
    }
    Column(Modifier.fillMaxSize().imePadding().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(layout.gap)) {
        Text(if (creating) strings.getString(R.string.auth_create) else strings.getString(R.string.auth_welcome), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold)
        if (BuildConfig.DEBUG) Text(if (usesEmulator) strings.getString(R.string.auth_local) else strings.getString(R.string.auth_cloud),
            style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        if (!usesEmulator) {
            ProviderSignInButton(
                label = strings.getString(R.string.auth_google),
                logo = R.drawable.ic_auth_google,
                background = Color.White,
                foreground = Color(0xFF1F1F1F),
                border = Color(0xFF747775),
                enabled = !busy && googleSignIn != null,
                onClick = { submit(google = true) },
                modifier = Modifier.testTag("auth-google")
            )
            if (googleSignIn == null) Text(strings.getString(R.string.auth_google_not_configured),
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            if (githubSignIn != null) {
                ProviderSignInButton(
                    label = strings.getString(R.string.auth_github),
                    logo = R.drawable.ic_auth_github,
                    background = Color(0xFF24292F),
                    foreground = Color.White,
                    border = Color(0xFF747B84),
                    enabled = !busy,
                    onClick = { submit(github = true) },
                    modifier = Modifier.testTag("auth-github")
                )
            }
        }
        if (BuildConfig.DEBUG && demoPassword.isNotEmpty() && !creating) {
            OutlinedButton(
                onClick = { showTestAccounts = !showTestAccounts },
                enabled = !busy,
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("auth-demo-toggle")
            ) {
                Text(strings.getString(R.string.auth_test_accounts), Modifier.weight(1f))
                Spacer(Modifier.width(8.dp))
                Icon(
                    UniFlowIcons.ChevronDown,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp).rotate(if (showTestAccounts) 180f else 0f)
                )
            }
            if (showTestAccounts) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    demoAccounts.forEach { (role, label) ->
                        AssistChip(
                            onClick = { submit(demoRole = role) },
                            label = { Text(strings.getString(label)) },
                            enabled = !busy,
                            modifier = Modifier.testTag("auth-demo-$role")
                        )
                    }
                }
            }
        }
        if (!usesEmulator) {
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
            trailingIcon = {
                IconButton(onClick = { visible = !visible }, enabled = !busy) {
                    Icon(
                        if (visible) UniFlowIcons.EyeOff else UniFlowIcons.Eye,
                        contentDescription = strings.getString(if (visible) R.string.auth_hide else R.string.auth_show)
                    )
                }
            },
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
            Text(
                if (creating) strings.getString(R.string.auth_to_signin) else strings.getString(R.string.auth_to_signup),
                textDecoration = if (creating) TextDecoration.None else TextDecoration.Underline
            )
        }
        Spacer(Modifier.height(12.dp))
    }
}

@Composable
private fun ProviderSignInButton(
    label: String,
    @DrawableRes logo: Int,
    background: Color,
    foreground: Color,
    border: Color,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(1.dp, if (enabled) border else MaterialTheme.colorScheme.outlineVariant),
        colors = ButtonDefaults.outlinedButtonColors(containerColor = background, contentColor = foreground),
        modifier = modifier.fillMaxWidth().heightIn(min = 48.dp),
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp)
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Image(painterResource(logo), contentDescription = null, modifier = Modifier.size(20.dp),
                alpha = if (enabled) 1f else 0.38f)
            Text(label)
        }
    }
}
