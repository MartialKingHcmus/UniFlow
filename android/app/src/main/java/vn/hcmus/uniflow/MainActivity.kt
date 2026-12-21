package vn.hcmus.uniflow

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.activity.enableEdgeToEdge
import androidx.activity.SystemBarStyle
import android.content.res.Configuration
import android.content.Intent
import android.graphics.Color as AndroidColor
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.setContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.core.tween
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.background
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.dp
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.core.view.WindowCompat
import com.google.android.gms.tasks.Task
import com.google.firebase.auth.EmailAuthProvider
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.UserProfileChangeRequest
import com.google.firebase.storage.StorageMetadata
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import com.google.firebase.auth.OAuthProvider
import vn.hcmus.uniflow.core.auth.awaitResult
import vn.hcmus.uniflow.core.auth.AuthScreen
import vn.hcmus.uniflow.core.auth.SessionState
import vn.hcmus.uniflow.core.designsystem.theme.UniFlowTheme
import vn.hcmus.uniflow.core.designsystem.LocalUserEmail
import vn.hcmus.uniflow.core.designsystem.LocalUserPhotoUrl
import vn.hcmus.uniflow.core.designsystem.AppWindowInsets
import vn.hcmus.uniflow.core.firebase.FirebaseServices
import vn.hcmus.uniflow.core.settings.*
import vn.hcmus.uniflow.navigation.RootNavGraph
import vn.hcmus.uniflow.R
import vn.hcmus.uniflow.feature.project.widget.WidgetTaskTarget

class MainActivity : AppCompatActivity() {
    private var projectInvite by mutableStateOf<String?>(null)

    private fun readProjectInvite(intent: Intent): String? {
        val uri = intent.data ?: return null
        if (intent.action != Intent.ACTION_VIEW) return null
        val web = uri.scheme == "https" && uri.host == "uniflow-test-c5cb2-invites.web.app" && uri.path == "/project-invite"
        val app = uri.scheme == "uniflow" && uri.host == "project-invite"
        return if (web || app) uri.fragment?.takeIf { it.matches(Regex("[A-Fa-f0-9]{16}")) }?.uppercase() else null
    }

    private var widgetTask by mutableStateOf<WidgetTaskTarget?>(null)

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        readProjectInvite(intent)?.let { projectInvite = it }
        widgetTask = WidgetTaskTarget.fromIntent(intent)
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putBundle("pending-widget-task", widgetTask?.extras())
        outState.putString("pending-project-invite", projectInvite)
    }

    override fun onPostResume() {
        super.onPostResume()
        // AppCompat reapplies its window theme during recreation. Restore edge-to-edge
        // after that work, including icon contrast for Frosted's dark navigation dock.
        val settings = (application as UniFlowApplication).settings.currentSettings.value ?: UserSettings()
        val dark = when (settings.theme) {
            ThemeMode.DARK -> true
            ThemeMode.LIGHT -> false
            ThemeMode.SYSTEM -> resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK == Configuration.UI_MODE_NIGHT_YES
        }
        val darkDock = settings.appearance == AppearanceStyle.FROSTED && FirebaseServices.authRepository.currentUid() != null
        // Older Android versions cannot draw dark navigation icons; retain a dark fallback.
        val lightBars = SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.BLACK)
        val darkBars = SystemBarStyle.dark(AndroidColor.TRANSPARENT)
        enableEdgeToEdge(statusBarStyle = if (dark) darkBars else lightBars,
            navigationBarStyle = if (dark || darkDock) darkBars else lightBars)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        projectInvite = if (savedInstanceState == null) readProjectInvite(intent) else savedInstanceState.getString("pending-project-invite")
        widgetTask = if (savedInstanceState == null) WidgetTaskTarget.fromIntent(intent)
            else WidgetTaskTarget.fromExtras(savedInstanceState.getBundle("pending-widget-task"))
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
                    isAppearanceLightStatusBars = !dark
                }
            }
            val sessionState by FirebaseServices.sessionCoordinator.state.collectAsState(
                initial = SessionState.Bootstrapping
            )
            val current = sessionState as? SessionState.SignedIn
            var githubCollision by remember { mutableStateOf<FirebaseAuthUserCollisionException?>(null) }
            var confirmGithubLink by remember(current?.uid) { mutableStateOf(false) }
            LaunchedEffect(current?.uid) {
                val user = FirebaseServices.auth.currentUser ?: return@LaunchedEffect
                if (user.uid != current?.uid) return@LaunchedEffect
                val collision = githubCollision ?: return@LaunchedEffect
                githubCollision = null
                val email = collision.email
                if (email != null && !email.equals(user.email, ignoreCase = true)) {
                    Toast.makeText(this@MainActivity, R.string.auth_github_wrong_account, Toast.LENGTH_LONG).show()
                    return@LaunchedEffect
                }
                val credential = collision.updatedCredential
                if (email.isNullOrBlank() || credential?.provider != "github.com") {
                    confirmGithubLink = true
                    return@LaunchedEffect
                }
                try {
                    user.linkWithCredential(credential).awaitResult()
                    Toast.makeText(this@MainActivity, R.string.auth_github_linked, Toast.LENGTH_SHORT).show()
                } catch (error: CancellationException) {
                    throw error
                } catch (_: Exception) {
                    confirmGithubLink = true
                }
            }
            val remindersEnabled = settings.notifyTaskAssignments || settings.notifyTaskDue
            LaunchedEffect(sessionState, remindersEnabled, preferences != null) {
                if (preferences != null && sessionState !is SessionState.Bootstrapping) vn.hcmus.uniflow.feature.project.notifications.TaskReminderWorker.configure(
                    applicationContext, current?.uid?.takeIf { remindersEnabled }
                )
            }
            LaunchedEffect(sessionState, settings.notifyProjectJoinRequests, settings.notifyOwnedTaskChanges, preferences != null) {
                if (preferences != null && sessionState !is SessionState.Bootstrapping) {
                    vn.hcmus.uniflow.feature.project.notifications.OwnerProjectNotifications.configure(
                        applicationContext, current?.uid, settings.notifyProjectJoinRequests, settings.notifyOwnedTaskChanges
                    )
                }
            }
            LaunchedEffect(sessionState, settings.meetingReminderMinutes, preferences != null) {
                if (preferences != null && sessionState !is SessionState.Bootstrapping) {
                    vn.hcmus.uniflow.feature.project.notifications.MeetingReminders.configure(
                        applicationContext, current?.uid, settings.meetingReminderMinutes
                    )
                }
            }
            LaunchedEffect(settings.projectWidgetTheme, preferences != null) {
                if (preferences != null) vn.hcmus.uniflow.feature.project.widget.ProjectTasksWidget.restyle(applicationContext)
            }
            LaunchedEffect(sessionState, settings.projectWidgetDays, settings.projectWidgetOnlyMine, preferences != null) {
                if (preferences != null && sessionState !is SessionState.Bootstrapping) {
                    vn.hcmus.uniflow.feature.project.widget.ProjectTasksWidget.update(applicationContext, current?.uid)
                }
            }
            LaunchedEffect(sessionState, widgetTask) {
                val uid = (sessionState as? SessionState.SignedIn)?.uid
                if (uid != null && widgetTask?.uid != uid) widgetTask = null
            }
            var avatarUrl by remember(current?.uid) {
                mutableStateOf(current?.uid?.let { uid ->
                    if (BuildConfig.USE_SUPABASE_PROJECT_BACKEND) DeviceAvatar.uri(applicationContext, uid) else null
                } ?: FirebaseServices.auth.currentUser?.photoUrl?.toString())
            }
            var minimumSplashElapsed by remember { mutableStateOf(false) }
            LaunchedEffect(Unit) {
                delay(1_500)
                minimumSplashElapsed = true
            }
            CompositionLocalProvider(
                LocalUserSettings provides settings,
                LocalUserEmail provides current?.email,
                LocalUserPhotoUrl provides avatarUrl
            ) {
                UniFlowTheme(darkTheme = dark) {
                    val scope = rememberCoroutineScope()
                    var settingsOpen by rememberSaveable { mutableStateOf(false) }
                    var saving by remember { mutableStateOf(false) }
                    var saveError by remember { mutableStateOf(false) }
                    var avatarStatus by remember(current?.uid) { mutableStateOf<Int?>(null) }
                    if (current == null) SideEffect {
                        WindowCompat.getInsetsController(window, window.decorView).isAppearanceLightNavigationBars = !dark
                    }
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
                    val appReady = preferences != null && sessionState !is SessionState.Bootstrapping
                    Box(Modifier.fillMaxSize()) {
                        if (appReady && minimumSplashElapsed) {
                            Column(Modifier.fillMaxSize().then(if (current == null) Modifier.windowInsetsPadding(AppWindowInsets.safeDrawing) else Modifier)) {
                                if (current == null) Column(
                                    Modifier.fillMaxWidth().padding(start = 20.dp, top = 16.dp, end = 20.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    UniFlowWordmark(dark)
                                    Text(
                                        stringResource(R.string.auth_subtitle),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        textAlign = TextAlign.Center
                                    )
                                }
                                when (val currentState = sessionState) {
                                    SessionState.Bootstrapping -> Unit
                                    SessionState.SignedOut -> AuthScreen(FirebaseServices.authRepository, FirebaseServices.usesEmulator,
                                        googleSignIn = if (!FirebaseServices.usesEmulator && FirebaseServices.googleSignIn.configured)
                                            ({ FirebaseServices.googleSignIn.idToken(this@MainActivity) }) else null,
                                        githubSignIn = if (BuildConfig.ENABLE_GITHUB_AUTH && !FirebaseServices.usesEmulator) ({
                                            val auth = FirebaseServices.auth
                                            githubCollision = null
                                            try {
                                                (auth.pendingAuthResult ?: auth.startActivityForSignInWithProvider(
                                                    this@MainActivity, OAuthProvider.newBuilder("github.com").build())).awaitResult()
                                            } catch (error: FirebaseAuthUserCollisionException) {
                                                if (error.errorCode == "ERROR_ACCOUNT_EXISTS_WITH_DIFFERENT_CREDENTIAL") githubCollision = error
                                                throw error
                                            }
                                            Unit
                                        }) else null)
                                    is SessionState.SignedIn -> key(currentState.uid) {
                                        val target = widgetTask?.takeIf { it.uid == currentState.uid }
                                        LaunchedEffect(target, projectInvite) { if (target != null || projectInvite != null) settingsOpen = false }
                                        RootNavGraph(Modifier.weight(1f), openSettings = { settingsOpen = true },
                                            widgetTask = target, widgetTaskHandled = { if (widgetTask == it) widgetTask = null },
                                            projectInvite = projectInvite, projectInviteHandled = { if (projectInvite == it) projectInvite = null })
                                    }
                                }
                            }
                        }
                        AnimatedVisibility(
                            visible = !appReady || !minimumSplashElapsed,
                            modifier = Modifier.fillMaxSize(),
                            enter = fadeIn(),
                            exit = fadeOut() + scaleOut(targetScale = 1.02f)
                        ) {
                            UniFlowLoadingSplash(dark)
                        }
                    }
                    if (confirmGithubLink && current != null) AlertDialog(
                        onDismissRequest = { confirmGithubLink = false },
                        title = { Text(stringResource(R.string.auth_github_link)) },
                        text = { Text(stringResource(R.string.auth_github_finish_link)) },
                        confirmButton = {
                            TextButton(onClick = {
                                confirmGithubLink = false
                                val user = FirebaseServices.auth.currentUser
                                if (user?.uid == current.uid) scope.launch {
                                    try {
                                        user.startActivityForLinkWithProvider(this@MainActivity,
                                            OAuthProvider.newBuilder("github.com").build()).awaitResult()
                                        Toast.makeText(this@MainActivity, R.string.auth_github_linked, Toast.LENGTH_SHORT).show()
                                    } catch (error: CancellationException) {
                                        throw error
                                    } catch (_: Exception) {
                                        Toast.makeText(this@MainActivity, R.string.auth_github_link_error, Toast.LENGTH_LONG).show()
                                    }
                                }
                            }) { Text(stringResource(R.string.auth_github_link)) }
                        },
                        dismissButton = { TextButton(onClick = { confirmGithubLink = false }) { Text(stringResource(R.string.common_cancel)) } }
                    )
                    if (settingsOpen) SettingsScreen(
                        settings = settings,
                        email = current?.email,
                        displayName = FirebaseServices.auth.currentUser?.displayName,
                        avatarUrl = avatarUrl,
                        signedIn = current != null,
                        linkedProviders = FirebaseServices.auth.currentUser?.providerData.orEmpty()
                            .map { it.providerId }.filterNot { it == "firebase" }.toSet(),
                        passwordProvider = FirebaseServices.auth.currentUser?.providerData
                            ?.any { it.providerId == EmailAuthProvider.PROVIDER_ID } == true,
                        busy = saving,
                        error = saveError,
                        dismiss = { settingsOpen = false },
                        signOut = { save {
                            try { if (!FirebaseServices.usesEmulator) FirebaseServices.googleSignIn.clearSession() }
                            finally { FirebaseServices.sessionCoordinator.signOut(); settingsOpen = false }
                        } },
                        updateAccount = { displayName, email, currentPassword, newPassword ->
                            save {
                                val user = checkNotNull(FirebaseServices.auth.currentUser) { "Sign in before editing account details" }
                                val emailChanged = email != user.email
                                val passwordChanged = newPassword.isNotBlank()
                                if (emailChanged || passwordChanged) {
                                    val passwordAccount = user.providerData.any { it.providerId == EmailAuthProvider.PROVIDER_ID }
                                    val credential = if (passwordAccount) {
                                        require(currentPassword.isNotBlank()) { "Enter your current password to confirm this change" }
                                        EmailAuthProvider.getCredential(checkNotNull(user.email), currentPassword)
                                    } else {
                                        GoogleAuthProvider.getCredential(FirebaseServices.googleSignIn.idToken(this@MainActivity), null)
                                    }
                                    user.reauthenticate(credential).awaitResult()
                                }
                                if (displayName != user.displayName) {
                                    user.updateProfile(UserProfileChangeRequest.Builder()
                                        .setDisplayName(displayName.ifBlank { null }).build()).awaitResult()
                                }
                                if (emailChanged) {
                                    require(email.contains('@')) { "Enter a valid email address" }
                                    user.verifyBeforeUpdateEmail(email).awaitResult()
                                }
                                if (passwordChanged) {
                                    require(newPassword.length >= 6) { "Password must contain at least 6 characters" }
                                    user.updatePassword(newPassword).awaitResult()
                                }
                            }
                        },
                        pickAvatar = { uri ->
                            val uid = current?.uid
                            if (uid != null && !saving) {
                                avatarStatus = R.string.settings_avatar_saving
                                save {
                                    try {
                                        val user = checkNotNull(FirebaseServices.auth.currentUser)
                                        check(user.uid == uid)
                                        val newAvatar = if (BuildConfig.USE_SUPABASE_PROJECT_BACKEND) {
                                            DeviceAvatar.save(applicationContext, uid, uri)
                                        } else {
                                            val contentType = contentResolver.getType(uri)?.lowercase()
                                            require(contentType in setOf("image/jpeg", "image/png", "image/webp"))
                                            val reference = FirebaseServices.currentUserAvatarStorageReference()
                                            reference.putFile(uri, StorageMetadata.Builder().setContentType(contentType).build()).awaitResult()
                                            val photoUri = reference.downloadUrl.awaitResult()
                                            check(FirebaseServices.auth.currentUser?.uid == uid)
                                            user.updateProfile(UserProfileChangeRequest.Builder().setPhotoUri(photoUri).build()).awaitResult()
                                            photoUri.buildUpon().fragment(System.currentTimeMillis().toString()).build().toString()
                                        }
                                        if (FirebaseServices.auth.currentUser?.uid == uid) {
                                            avatarUrl = newAvatar
                                            avatarStatus = if (BuildConfig.USE_SUPABASE_PROJECT_BACKEND)
                                                R.string.settings_avatar_saved_device else R.string.settings_avatar_saved
                                        }
                                    } catch (error: CancellationException) {
                                        throw error
                                    } catch (_: Exception) {
                                        avatarStatus = R.string.settings_avatar_failed
                                    }
                                }
                            }
                        },
                        avatarStatus = avatarStatus,
                        openNotifications = {
                            val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                                Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                                    .putExtra(Settings.EXTRA_APP_PACKAGE, packageName)
                            } else {
                                Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$packageName"))
                            }
                            startActivity(intent)
                        },
                        theme = { save { repository.setTheme(it) } },
                        density = { save { repository.setDensity(it) } },
                        date = { save { repository.setDate(it) } },
                        time = { save { repository.setTime(it) } },
                        appearance = { save { repository.setAppearance(it) } },
                        reduceMotion = { save { repository.setReduceMotion(it) } },
                        taskAssignments = { save { repository.setTaskAssignments(it) } },
                        taskDue = { save { repository.setTaskDue(it) } },
                        projectWidgetOnlyMine = { save { repository.setProjectWidgetOnlyMine(it) } },
                        projectWidgetTheme = { save { repository.setProjectWidgetTheme(it) } },
                        projectJoinRequests = { save { repository.setProjectJoinRequests(it) } },
                        ownedTaskChanges = { save { repository.setOwnedTaskChanges(it) } },
                        meetingReminder = { save { repository.setMeetingReminder(it) } },
                        projectWidgetDays = { save { repository.setProjectWidgetDays(it) } },
                        biometricConfirmation = { enable ->
                            save {
                                check(vn.hcmus.uniflow.core.settings.confirmSensitiveAction(this@MainActivity, allowDeviceCredential = !enable))
                                repository.setBiometricConfirmation(enable)
                            }
                        }
                    )
                }
            }

        }
    }
}

@Composable
private fun UniFlowLoadingSplash(dark: Boolean) {
    Box(
        Modifier.fillMaxSize().background(if (dark) Color.Black else Color.White),
        contentAlignment = Alignment.Center
    ) {
        AnimatedVisibility(
            visible = true,
            enter = fadeIn(tween(420)) + scaleIn(initialScale = 0.9f, animationSpec = tween(520))
        ) {
            UniFlowWordmark(dark)
        }
    }
}

@Composable
private fun UniFlowWordmark(dark: Boolean) {
    Text(
                text = "UniFlow",
                style = TextStyle(
                    fontFamily = FontFamily(Font(R.font.dancing_script, FontWeight.Normal)),
                    fontSize = 54.sp,
                    fontWeight = FontWeight.Normal,
                    letterSpacing = 0.sp,
                    brush = Brush.linearGradient(
                        if (dark) listOf(Color(0xFFFF8FAF), Color(0xFFC68AE0), Color(0xFF78B8FF))
                        else listOf(Color(0xFFEC5790), Color(0xFF9758D3), Color(0xFF377DD7))
                    )
                )
    )
}

private suspend fun <T> Task<T>.awaitResult(): T = suspendCancellableCoroutine { continuation ->
    addOnCompleteListener { task ->
        if (continuation.isActive) {
            if (task.isSuccessful) continuation.resume(task.result)
            else continuation.resumeWithException(task.exception ?: IllegalStateException("Firebase request failed"))
        }
    }
}
