package vn.hcmus.uniflow.core.auth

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

@Composable
fun AuthScreen(repository: AuthRepository, usesEmulator: Boolean, googleSignIn: (suspend () -> String)? = null) {
    var email by rememberSaveable { mutableStateOf("") }
    // Do not put passwords or Google tokens in saved instance state.
    var password by remember { mutableStateOf("") }
    var visible by remember { mutableStateOf(false) }
    var creating by rememberSaveable { mutableStateOf(false) }
    var emailTouched by remember { mutableStateOf(false) }
    var passwordTouched by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    val focus = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    val emailError = AuthInput.emailError(email)
    val passwordError = AuthInput.passwordError(password, creating)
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
            catch (_: NoCredentialException) { message = "Chưa chọn được tài khoản Google. Thử lại và chọn hoặc thêm tài khoản trên thiết bị." }
            catch (_: GetCredentialProviderConfigurationException) { message = "Dịch vụ đăng nhập Google chưa sẵn sàng trên thiết bị. Kiểm tra Google Play Services." }
            catch (error: FirebaseAuthException) { message = AuthInput.firebaseMessage(error.errorCode) }
            catch (_: FirebaseNetworkException) { message = "Chưa kết nối được. Kiểm tra Internet và thử lại." }
            catch (_: FirebaseTooManyRequestsException) { message = "Bạn đã thử nhiều lần. Đợi một lúc rồi thử lại." }
            catch (_: Exception) { message = "Chưa đăng nhập được. Kiểm tra kết nối hoặc thử phương thức khác." }
            finally { busy = false }
        }
    }
    Column(Modifier.fillMaxSize().imePadding().verticalScroll(rememberScrollState()).padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Spacer(Modifier.height(20.dp))
        Text("UniFlow", style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
        Text(if (creating) "Tạo tài khoản" else "Chào mừng trở lại", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold)
        Text("Học tập, công việc và tiến độ nhóm trong một nơi.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        if (BuildConfig.DEBUG) SuggestionChip(onClick = {}, enabled = false,
            label = { Text(if (usesEmulator) "Thử nghiệm · Dữ liệu local" else "Thử nghiệm · Firebase Cloud") })
        if (!usesEmulator) {
            OutlinedButton(onClick = { submit(google = true) }, enabled = !busy && googleSignIn != null,
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("auth-google")) { Text("Đăng nhập bằng Google") }
            if (googleSignIn == null) Text("Đăng nhập Google chưa khả dụng cho bản này. Bạn có thể dùng email bên dưới.",
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                HorizontalDivider(Modifier.weight(1f).padding(top = 10.dp)); Text("hoặc", style = MaterialTheme.typography.bodySmall); HorizontalDivider(Modifier.weight(1f).padding(top = 10.dp))
            }
        }
        OutlinedTextField(email, onValueChange = { if (it.length <= 512) { email = it; message = null } }, label = { Text("Email") },
            singleLine = true, enabled = !busy, isError = emailTouched && emailError != null,
            supportingText = { if (emailTouched && emailError != null) Text(emailError) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, autoCorrectEnabled = false, imeAction = ImeAction.Next),
            modifier = Modifier.fillMaxWidth().testTag("auth-email").onFocusChanged { if (it.isFocused) emailTouched = true })
        OutlinedTextField(password, onValueChange = { if (it.length <= 4096) { password = it; message = null } }, label = { Text("Mật khẩu") },
            singleLine = true, enabled = !busy, isError = passwordTouched && passwordError != null,
            supportingText = { Text(if (passwordTouched && passwordError != null) passwordError else if (creating) "Ít nhất 6 ký tự; có thể cần mạnh hơn theo yêu cầu tài khoản." else "") },
            visualTransformation = if (visible) VisualTransformation.None else PasswordVisualTransformation(),
            trailingIcon = { TextButton(onClick = { visible = !visible }, enabled = !busy) { Text(if (visible) "Ẩn" else "Hiện") } },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done),
            keyboardActions = androidx.compose.foundation.text.KeyboardActions(onDone = { submit() }),
            modifier = Modifier.fillMaxWidth().testTag("auth-password").onFocusChanged { if (it.isFocused) passwordTouched = true })
        message?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium) }
        Button(onClick = { submit() }, enabled = !busy && emailError == null && passwordError == null,
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("auth-submit")) {
            if (busy) { CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp); Spacer(Modifier.width(8.dp)) }
            Text(if (busy) "Đang xử lý…" else if (creating) "Tạo tài khoản" else "Đăng nhập")
        }
        TextButton(onClick = { creating = !creating; message = null; passwordTouched = false }, enabled = !busy,
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
            Text(if (creating) "Đã có tài khoản? Đăng nhập" else "Chưa có tài khoản? Đăng ký")
        }
        Spacer(Modifier.height(12.dp))
    }
}
