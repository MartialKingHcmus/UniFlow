package vn.hcmus.uniflow.feature.project.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.google.firebase.functions.FirebaseFunctionsException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import vn.hcmus.uniflow.R

private val discordEventLabels = listOf(
    "meetingConfirmed" to R.string.project_discord_event_meeting_confirmed,
    "meetingRescheduled" to R.string.project_discord_event_meeting_rescheduled,
    "submissionPendingReview" to R.string.project_discord_event_submission_pending,
    "submissionApproved" to R.string.project_discord_event_submission_approved,
    "submissionChangesRequested" to R.string.project_discord_event_submission_changes,
)

private data class DiscordPanelState(
    val connected: Boolean = false,
    val invalid: Boolean = false,
    val maskedWebhook: String? = null,
    val events: Map<String, Boolean> = emptyMap(),
    val loading: Boolean = true,
    val busy: Boolean = false,
    val error: Int? = null,
    val notice: Int? = null,
)

private fun discordSettings(value: Map<String, Any?>) = DiscordPanelState(
    connected = value["connected"] == true,
    invalid = value["invalid"] == true,
    maskedWebhook = value["maskedWebhook"] as? String,
    events = (value["events"] as? Map<*, *>)?.entries?.associate { it.key.toString() to (it.value == true) }.orEmpty(),
    loading = false,
)

private fun discordError(error: Throwable): Int = when ((error as? FirebaseFunctionsException)?.code) {
    FirebaseFunctionsException.Code.PERMISSION_DENIED -> R.string.project_discord_error_permission
    FirebaseFunctionsException.Code.UNAUTHENTICATED -> R.string.project_discord_error_auth
    FirebaseFunctionsException.Code.RESOURCE_EXHAUSTED -> R.string.project_discord_error_rate_limit
    FirebaseFunctionsException.Code.FAILED_PRECONDITION -> R.string.project_discord_error_webhook
    FirebaseFunctionsException.Code.UNAVAILABLE, FirebaseFunctionsException.Code.DEADLINE_EXCEEDED -> R.string.project_discord_error_network
    else -> R.string.project_discord_error_generic
}

@Composable
internal fun ProjectDiscordPanel(
    projectId: String,
    manager: Boolean,
    runCommand: suspend (String, Map<String, Any?>) -> Map<String, Any?>,
) {
    val scope = rememberCoroutineScope()
    var webhookUrl by remember(projectId) { mutableStateOf("") }
    var confirmDisconnect by rememberSaveable(projectId) { mutableStateOf(false) }
    var state by remember(projectId) { mutableStateOf(DiscordPanelState()) }

    fun refresh() {
        scope.launch {
            state = state.copy(loading = true, error = null)
            try { state = discordSettings(runCommand("readSettings", emptyMap())) }
            catch (error: Exception) {
                if (error is CancellationException) throw error
                state = state.copy(loading = false, error = discordError(error))
            }
        }
    }

    fun updateEvent(name: String, enabled: Boolean) {
        val events = state.events + (name to enabled)
        scope.launch {
            state = state.copy(events = events, busy = true, error = null, notice = null)
            try {
                state = discordSettings(runCommand("updateEvents", mapOf("events" to events)))
            } catch (error: Exception) {
                if (error is CancellationException) throw error
                state = state.copy(events = events + (name to !enabled), busy = false, error = discordError(error))
            }
        }
    }

    LaunchedEffect(projectId) { refresh() }

    if (confirmDisconnect) AlertDialog(
        onDismissRequest = { confirmDisconnect = false },
        title = { Text(stringResource(R.string.project_discord_disconnect_title)) },
        text = { Text(stringResource(R.string.project_discord_disconnect_confirm)) },
        confirmButton = {
            TextButton(onClick = {
                confirmDisconnect = false
                scope.launch {
                    state = state.copy(busy = true, error = null)
                    try {
                        runCommand("disconnect", emptyMap())
                        webhookUrl = ""
                        state = DiscordPanelState(loading = false, notice = R.string.project_discord_disconnected)
                    } catch (error: Exception) {
                        if (error is CancellationException) throw error
                        state = state.copy(busy = false, error = discordError(error))
                    }
                }
            }) { Text(stringResource(R.string.project_discord_disconnect)) }
        },
        dismissButton = { TextButton(onClick = { confirmDisconnect = false }) { Text(stringResource(R.string.common_cancel)) } },
    )

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(stringResource(R.string.project_discord_visibility), style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant)

        if (state.loading) CircularProgressIndicator()
        if (state.connected) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(R.string.project_discord_connected, state.maskedWebhook.orEmpty()),
                    Modifier.weight(1f), style = MaterialTheme.typography.bodySmall)
                if (manager) TextButton(onClick = { confirmDisconnect = true }, enabled = !state.busy) {
                    Text(stringResource(R.string.project_discord_disconnect))
                }
            }
            if (state.invalid) Text(stringResource(R.string.project_discord_invalid), color = MaterialTheme.colorScheme.error)
        } else if (!state.loading && state.error == null) {
            Text(stringResource(if (state.invalid) R.string.project_discord_invalid else R.string.project_discord_not_connected),
                color = if (state.invalid) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant)
        }

        if (manager) {
            if (!state.connected) OutlinedTextField(
                value = webhookUrl,
                onValueChange = { webhookUrl = it },
                modifier = Modifier.fillMaxWidth(),
                label = { Text(stringResource(R.string.project_discord_webhook_url)) },
                placeholder = { Text("https://discord.com/api/webhooks/…") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri, imeAction = ImeAction.Done),
                visualTransformation = PasswordVisualTransformation(),
                enabled = !state.busy,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                if (!state.connected) Button(onClick = {
                    scope.launch {
                        state = state.copy(busy = true, error = null, notice = null)
                        try {
                            state = discordSettings(runCommand("configure", mapOf("url" to webhookUrl.trim())))
                                .copy(notice = R.string.project_discord_connected_notice)
                            webhookUrl = ""
                        } catch (error: Exception) {
                            if (error is CancellationException) throw error
                            state = state.copy(busy = false, error = discordError(error))
                        }
                    }
                }, enabled = webhookUrl.isNotBlank() && !state.busy) {
                    Text(stringResource(R.string.project_discord_connect))
                }
                if (state.connected) {
                    OutlinedButton(onClick = {
                        scope.launch {
                            state = state.copy(busy = true, error = null, notice = null)
                            try {
                                runCommand("test", emptyMap())
                                state = state.copy(busy = false, notice = R.string.project_discord_test_sent)
                            } catch (error: Exception) {
                                if (error is CancellationException) throw error
                                state = state.copy(busy = false, error = discordError(error))
                            }
                        }
                    }, enabled = !state.busy) { Text(stringResource(R.string.project_discord_test)) }
                }
            }
            if (state.connected) TextButton(onClick = {
                scope.launch {
                    state = state.copy(busy = true, error = null, notice = null)
                    try {
                        runCommand("brandWebhook", emptyMap())
                        state = state.copy(busy = false, notice = R.string.project_discord_brand_applied)
                    } catch (error: Exception) {
                        if (error is CancellationException) throw error
                        state = state.copy(busy = false, error = discordError(error))
                    }
                }
            }, enabled = !state.busy, contentPadding = ProjectButtonPadding) {
                Text(stringResource(R.string.project_discord_apply_brand))
            }
        }

        state.notice?.let { Text(stringResource(it), color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.bodySmall) }
        state.error?.let { error ->
            Text(stringResource(error), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            TextButton(onClick = ::refresh, enabled = !state.loading && !state.busy) { Text(stringResource(R.string.common_retry)) }
        }

        if (state.connected) {
            discordEventLabels.forEach { (name, label) ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(label), Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = state.events[name] == true, onCheckedChange = { updateEvent(name, it) },
                        enabled = manager && !state.busy)
                }
            }
        }
    }
}
