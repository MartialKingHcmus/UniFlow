package vn.hcmus.uniflow.core.auth

import android.util.Log
import vn.hcmus.uniflow.BuildConfig
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch

@Composable
fun AuthScreen(repository: AuthRepository, usesEmulator: Boolean) {
    var email by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    var busy by rememberSaveable { mutableStateOf(false) }
    var message by rememberSaveable { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    Column(
        Modifier.fillMaxSize().padding(24.dp),
        verticalArrangement = Arrangement.Center
    ) {
        Text("Đăng nhập UniFlow", style = MaterialTheme.typography.headlineMedium)
        if (usesEmulator) Text("Chế độ local: Firebase Emulator, dữ liệu demo-uniflow")
        OutlinedTextField(email, { email = it }, label = { Text("Email") },
            singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(password, { password = it }, label = { Text("Mật khẩu") },
            visualTransformation = PasswordVisualTransformation(), modifier = Modifier.fillMaxWidth())
        message?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        Button(
            onClick = {
                busy = true
                message = null
                scope.launch {
                    try { repository.signIn(email, password) }
                    catch (error: Exception) {
                        if (BuildConfig.DEBUG) Log.e("UniFlowAuth", "Sign-in failed", error)
                        message = "Đăng nhập thất bại. Kiểm tra tài khoản và kết nối Firebase."
                    }
                    finally { busy = false }
                }
            }, enabled = !busy && email.isNotBlank() && password.isNotBlank()
        ) { Text("Đăng nhập") }
        TextButton(
            onClick = {
                busy = true
                message = null
                scope.launch {
                    try { repository.signUp(email, password) }
                    catch (error: Exception) {
                        if (BuildConfig.DEBUG) Log.e("UniFlowAuth", "Sign-up failed", error)
                        message = "Tạo tài khoản thất bại. Kiểm tra email, mật khẩu và kết nối Firebase."
                    }
                    finally { busy = false }
                }
            }, enabled = !busy && email.isNotBlank() && password.isNotBlank()
        ) { Text("Tạo tài khoản") }
    }
}
