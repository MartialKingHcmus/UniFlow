package vn.hcmus.uniflow

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.enableEdgeToEdge
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.launch
import vn.hcmus.uniflow.core.auth.AuthScreen
import vn.hcmus.uniflow.core.auth.AuthState
import vn.hcmus.uniflow.core.designsystem.theme.UniFlowTheme
import vn.hcmus.uniflow.core.designsystem.UniFlowIcons
import vn.hcmus.uniflow.core.firebase.FirebaseServices
import vn.hcmus.uniflow.navigation.RootNavGraph

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            UniFlowTheme {
                val scope = rememberCoroutineScope()
                var signingOut by remember { mutableStateOf(false) }
                Box(Modifier.fillMaxSize().safeDrawingPadding()) {
                    val state by FirebaseServices.authRepository.state.collectAsState(initial = AuthState.Loading)
                    when (val current = state) {
                        AuthState.Loading -> Text("Đang kiểm tra đăng nhập…")
                        AuthState.SignedOut -> AuthScreen(FirebaseServices.authRepository, FirebaseServices.usesEmulator,
                            googleSignIn = if (!FirebaseServices.usesEmulator && FirebaseServices.googleSignIn.configured)
                                ({ FirebaseServices.googleSignIn.idToken(this@MainActivity) }) else null)
                        is AuthState.SignedIn -> Column(Modifier.fillMaxSize()) {
                            Row(Modifier.fillMaxWidth().padding(start = 20.dp, end = 12.dp, top = 4.dp, bottom = 8.dp),
                                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.primaryContainer) {
                                    Icon(UniFlowIcons.Project, null, Modifier.padding(10.dp).size(22.dp), tint = MaterialTheme.colorScheme.primary)
                                }
                                Column(Modifier.weight(1f)) {
                                    Text("UniFlow", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                    Text(current.email ?: current.uid, style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                IconButton(enabled = !signingOut, onClick = {
                                    signingOut = true
                                    scope.launch {
                                        try { if (!FirebaseServices.usesEmulator) FirebaseServices.googleSignIn.clearSession() }
                                        finally { FirebaseServices.authRepository.signOut(); signingOut = false }
                                    }
                                }) {
                                    Icon(UniFlowIcons.Logout, "Đăng xuất", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                            RootNavGraph(Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }
}
