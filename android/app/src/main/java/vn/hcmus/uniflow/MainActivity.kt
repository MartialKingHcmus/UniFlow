package vn.hcmus.uniflow

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.activity.enableEdgeToEdge
import androidx.activity.compose.setContent
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.core.view.WindowCompat
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import vn.hcmus.uniflow.core.auth.AuthScreen
import vn.hcmus.uniflow.core.auth.SessionState
import vn.hcmus.uniflow.core.designsystem.theme.UniFlowTheme
import vn.hcmus.uniflow.core.designsystem.UniFlowIcons
import vn.hcmus.uniflow.core.firebase.FirebaseServices
import vn.hcmus.uniflow.core.settings.*
import vn.hcmus.uniflow.navigation.RootNavGraph

class MainActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val repository = (application as UniFlowApplication).settings
        setContent {
            val preferences by repository.currentSettings.collectAsState()
            val settings = preferences ?: UserSettings()
            val dark = when (settings.theme) { ThemeMode.SYSTEM -> isSystemInDarkTheme(); ThemeMode.DARK -> true; ThemeMode.LIGHT -> false }
            LaunchedEffect(preferences?.theme) {
                if (preferences != null) AppCompatDelegate.setDefaultNightMode(when (settings.theme) {
                    ThemeMode.SYSTEM -> AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM
                    ThemeMode.DARK -> AppCompatDelegate.MODE_NIGHT_YES
                    ThemeMode.LIGHT -> AppCompatDelegate.MODE_NIGHT_NO
                })
            }
            SideEffect {
                WindowCompat.getInsetsController(window, window.decorView).apply {
                    isAppearanceLightStatusBars = !dark; isAppearanceLightNavigationBars = !dark
                }
            }
            CompositionLocalProvider(LocalUserSettings provides settings) {
                UniFlowTheme(darkTheme = dark) {
                    val scope = rememberCoroutineScope()
                    var settingsOpen by rememberSaveable { mutableStateOf(false) }
                    var saving by remember { mutableStateOf(false) }
                    var saveError by remember { mutableStateOf(false) }
                    val state by FirebaseServices.sessionCoordinator.state.collectAsState(initial = SessionState.Bootstrapping)
                    val current = state as? SessionState.SignedIn
                    fun save(action: suspend () -> Unit) {
                        if (saving) return
                        saving = true; saveError = false
                        scope.launch {
                            try { action() }
                            catch (error: CancellationException) { throw error }
                            catch (_: Exception) { saveError = true }
                            finally { saving = false }
                        }
                    }
                    Column(Modifier.fillMaxSize().safeDrawingPadding()) {
                        Row(Modifier.fillMaxWidth().heightIn(min = 48.dp).padding(start = 16.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text("UniFlow", Modifier.weight(1f), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                            IconButton(onClick = { settingsOpen = true }, enabled = preferences != null, modifier = Modifier.testTag("open-settings")) {
                                Icon(UniFlowIcons.Settings, stringResource(R.string.settings_title), Modifier.size(21.dp))
                            }
                        }
                        if (preferences == null) Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator(Modifier.size(24.dp)) }
                        else when (val currentState = state) {
                            SessionState.Bootstrapping -> Text(stringResource(R.string.checking_auth), Modifier.padding(16.dp))
                            SessionState.SignedOut -> AuthScreen(FirebaseServices.authRepository, FirebaseServices.usesEmulator,
                                googleSignIn = if (!FirebaseServices.usesEmulator && FirebaseServices.googleSignIn.configured)
                                    ({ FirebaseServices.googleSignIn.idToken(this@MainActivity) }) else null)
                            is SessionState.SignedIn -> key(currentState.uid) { RootNavGraph(Modifier.weight(1f)) }
                        }
                    }
                    if (settingsOpen) SettingsScreen(settings, current?.email, current != null, saving, saveError,
                        dismiss = { settingsOpen = false }, signOut = { save {
                            try { if (!FirebaseServices.usesEmulator) FirebaseServices.googleSignIn.clearSession() }
                            finally { FirebaseServices.sessionCoordinator.signOut(); settingsOpen = false }
                        } }, theme = { save { repository.setTheme(it) } }, density = { save { repository.setDensity(it) } },
                        date = { save { repository.setDate(it) } }, time = { save { repository.setTime(it) } },
                        avatar = {
                            if (current != null) key(current.scope) {
                                AccountAvatar(current, FirebaseServices.sessionCoordinator.state, FirebaseServices.authRepository::currentUid)
                            }
                        })
                }
            }
        }
    }
}
