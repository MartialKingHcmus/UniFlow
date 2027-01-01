package vn.hcmus.uniflow.core.settings

import android.graphics.Bitmap
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import vn.hcmus.uniflow.R
import vn.hcmus.uniflow.core.auth.SessionState

@Composable
internal fun AccountAvatar(
    session: SessionState.SignedIn,
    sessionState: StateFlow<SessionState>,
    currentUid: () -> String?,
    onSaved: () -> Unit = {},
) {
    val context = LocalContext.current.applicationContext
    val scope = rememberCoroutineScope()
    var revision by remember { mutableIntStateOf(0) }
    var saving by remember { mutableStateOf(false) }
    var failed by remember { mutableStateOf(false) }
    fun isCurrentSession() = session.scope.isActive &&
        (sessionState.value as? SessionState.SignedIn)?.scope === session.scope && currentUid() == session.uid

    val bitmap by produceState<Bitmap?>(null, revision) {
        val image = DeviceAvatar.read(context, session.uid)
        if (isCurrentSession()) value = image
    }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { source ->
        if (source == null || !isCurrentSession() || saving) return@rememberLauncherForActivityResult
        saving = true
        failed = false
        scope.launch {
            try {
                if (!isCurrentSession()) return@launch
                DeviceAvatar.save(context, session.uid, source)
                if (isCurrentSession()) {
                    revision++
                    onSaved()
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                if (isCurrentSession()) failed = true
            } finally {
                if (isCurrentSession()) saving = false
            }
        }
    }
    Column {
        bitmap?.let {
            Image(it.asImageBitmap(), stringResource(R.string.settings_avatar),
                Modifier.size(64.dp).clip(CircleShape), contentScale = ContentScale.Crop)
        }
        OutlinedButton(onClick = { picker.launch("image/*") }, enabled = !saving) {
            Text(stringResource(R.string.settings_change_avatar))
        }
        Text(stringResource(R.string.settings_avatar_local), style = MaterialTheme.typography.bodySmall)
        if (failed) Text(stringResource(R.string.settings_save_error), color = MaterialTheme.colorScheme.error)
    }
}
