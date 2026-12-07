package vn.hcmus.uniflow

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.ui.Modifier
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import vn.hcmus.uniflow.core.auth.AuthScreen
import vn.hcmus.uniflow.core.auth.AuthState
import vn.hcmus.uniflow.core.designsystem.theme.UniFlowTheme
import vn.hcmus.uniflow.core.firebase.FirebaseServices
import vn.hcmus.uniflow.navigation.RootNavGraph

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            UniFlowTheme {
                Box(Modifier.fillMaxSize().safeDrawingPadding()) {
                    val state by FirebaseServices.authRepository.state.collectAsState(initial = AuthState.Loading)
                    when (val current = state) {
                        AuthState.Loading -> Text("Đang kiểm tra đăng nhập…")
                        AuthState.SignedOut -> AuthScreen(FirebaseServices.authRepository, FirebaseServices.usesEmulator)
                        is AuthState.SignedIn -> Column {
                            Row {
                                Text(current.email ?: current.uid)
                                TextButton(onClick = FirebaseServices.authRepository::signOut) { Text("Đăng xuất") }
                            }
                            RootNavGraph()
                        }
                    }
                }
            }
        }
    }
}
