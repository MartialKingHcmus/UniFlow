package vn.hcmus.uniflow

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import vn.hcmus.uniflow.core.auth.AuthScreen
import vn.hcmus.uniflow.core.auth.SessionState
import vn.hcmus.uniflow.core.designsystem.theme.UniFlowTheme
import vn.hcmus.uniflow.core.firebase.FirebaseServices
import vn.hcmus.uniflow.navigation.RootNavGraph

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            UniFlowTheme {
                val state by FirebaseServices.sessionCoordinator.state.collectAsState(
                    initial = SessionState.Bootstrapping,
                )
                when (val current = state) {
                    SessionState.Bootstrapping -> Box(
                        Modifier.fillMaxSize().safeDrawingPadding().padding(16.dp),
                    ) {
                        Text("Đang kiểm tra đăng nhập…")
                    }
                    SessionState.SignedOut -> Box(Modifier.fillMaxSize().safeDrawingPadding()) {
                        AuthScreen(FirebaseServices.authRepository, FirebaseServices.usesEmulator)
                    }
                    is SessionState.SignedIn -> Column(Modifier.fillMaxSize().statusBarsPadding()) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(current.email ?: current.uid)
                            TextButton(onClick = FirebaseServices.sessionCoordinator::signOut) {
                                Text("Đăng xuất")
                            }
                        }
                        key(current.uid) { RootNavGraph() }
                    }
                }
            }
        }
    }
}
