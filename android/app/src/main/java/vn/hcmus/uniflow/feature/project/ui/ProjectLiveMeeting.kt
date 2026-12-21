package vn.hcmus.uniflow.feature.project.ui

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource as s
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.google.firebase.functions.FirebaseFunctionsException
import io.livekit.android.RoomOptions
import io.livekit.android.compose.local.RoomScope
import io.livekit.android.compose.state.rememberParticipants
import io.livekit.android.compose.state.rememberTracks
import io.livekit.android.compose.ui.VideoTrackView
import io.livekit.android.room.Room
import io.livekit.android.util.flow
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import vn.hcmus.uniflow.R

// Join credentials exist only for the lifetime of this dialog.
private class MeetingAccess(val url: String, val token: String)

@Composable
internal fun ProjectLiveMeeting(title: String, load: suspend () -> Map<String, Any?>, close: () -> Unit) {
    var access by remember { mutableStateOf<MeetingAccess?>(null) }
    var error by remember { mutableStateOf<Int?>(null) }
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val onClose by rememberUpdatedState(close)
    DisposableEffect(lifecycle) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP) onClose()
        }
        lifecycle.addObserver(observer)
        onDispose { lifecycle.removeObserver(observer) }
    }
    LaunchedEffect(Unit) {
        try {
            val result = load()
            access = MeetingAccess(result["url"] as String, result["token"] as String)
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (failure: Exception) {
            error = when ((failure as? FirebaseFunctionsException)?.code) {
                FirebaseFunctionsException.Code.PERMISSION_DENIED,
                FirebaseFunctionsException.Code.UNAUTHENTICATED -> R.string.live_meeting_members_only
                FirebaseFunctionsException.Code.FAILED_PRECONDITION -> R.string.live_meeting_join_window
                else -> R.string.live_meeting_unavailable
            }
        }
    }
    Dialog(onDismissRequest = close, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(Modifier.fillMaxWidth().fillMaxHeight(0.9f), shape = MaterialTheme.shapes.extraLarge) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(title, Modifier.weight(1f), style = MaterialTheme.typography.titleLarge)
                    TextButton(onClick = close) { Text(s(R.string.live_meeting_leave)) }
                }
                val credentials = access
                val message = error
                when {
                    message != null -> Text(s(message), color = MaterialTheme.colorScheme.error)
                    credentials == null -> CircularProgressIndicator()
                    else -> RoomScope(
                        url = credentials.url,
                        token = credentials.token,
                        roomOptions = remember { RoomOptions(adaptiveStream = true, dynacast = true) },
                        onError = { _, _ -> error = R.string.live_meeting_unavailable },
                    ) { room ->
                        LiveMeetingContent(room)
                    }
                }
            }
        }
    }
}

@Composable
private fun LiveMeetingContent(room: Room) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val state by room::state.flow.collectAsState()
    val participants by rememberParticipants()
    val tracks by rememberTracks()
    val local = room.localParticipant
    val mic by local::isMicrophoneEnabled.flow.collectAsState()
    val camera by local::isCameraEnabled.flow.collectAsState()
    var mediaError by remember { mutableStateOf(false) }
    var updatingMedia by remember { mutableStateOf(false) }

    fun changeMedia(permission: String, enabled: Boolean) {
        updatingMedia = true
        mediaError = false
        scope.launch {
            try {
                val changed = if (permission == Manifest.permission.RECORD_AUDIO) {
                    local.setMicrophoneEnabled(enabled)
                } else {
                    local.setCameraEnabled(enabled)
                }
                mediaError = !changed
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                mediaError = true
            } finally {
                updatingMedia = false
            }
        }
    }

    var pendingPermission by remember { mutableStateOf<String?>(null) }
    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        val permission = pendingPermission
        pendingPermission = null
        if (granted && permission != null && room.state == Room.State.CONNECTED) changeMedia(permission, true)
        else if (!granted) mediaError = true
    }
    fun toggle(permission: String, enabled: Boolean) {
        if (enabled && ContextCompat.checkSelfPermission(context, permission) != PackageManager.PERMISSION_GRANTED) {
            pendingPermission = permission
            permissionLauncher.launch(permission)
        } else changeMedia(permission, enabled)
    }
    val connected = state == Room.State.CONNECTED
    val canToggle = connected && !updatingMedia && pendingPermission == null
    Text(
        if (connected) s(R.string.live_meeting_participants, participants.size) else s(
            if (state == Room.State.DISCONNECTED) R.string.live_meeting_disconnected else R.string.live_meeting_connecting
        ),
        style = MaterialTheme.typography.bodyMedium
    )
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedButton(enabled = canToggle, onClick = { toggle(Manifest.permission.RECORD_AUDIO, !mic) }) {
            Text(s(if (mic) R.string.live_meeting_mute else R.string.live_meeting_unmute))
        }
        OutlinedButton(enabled = canToggle, onClick = { toggle(Manifest.permission.CAMERA, !camera) }) {
            Text(s(if (camera) R.string.live_meeting_camera_off else R.string.live_meeting_camera_on))
        }
    }
    if (mediaError) Text(s(R.string.live_meeting_media_failed), color = MaterialTheme.colorScheme.error)
    LazyColumn(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        items(tracks) { track ->
            VideoTrackView(trackReference = track, modifier = Modifier.fillMaxWidth().aspectRatio(16f / 9f))
        }
    }
}
