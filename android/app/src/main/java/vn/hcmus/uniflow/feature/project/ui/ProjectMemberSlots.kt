package vn.hcmus.uniflow.feature.project.ui

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import vn.hcmus.uniflow.R
import vn.hcmus.uniflow.feature.project.domain.MemberSlot
import vn.hcmus.uniflow.feature.project.domain.Workspace

@Composable
internal fun MemberSlot.slotLabel() = name.ifBlank { stringResource(R.string.project_slot_default, number) }

@Composable
internal fun Workspace.assignmentChoices(): List<Pair<String, String>> =
    project.slots.map { slot -> "slot:${slot.id}" to slot.slotLabel() } +
        members.map { it.uid to it.email.ifBlank { it.uid } }

@Composable
internal fun SlotFields(slot: MemberSlot, enabled: Boolean, owner: Boolean, change: (MemberSlot) -> Unit) {
    OutlinedTextField(slot.name, { if (it.length <= 80) change(slot.copy(name = it)) },
        enabled = enabled, modifier = Modifier.fillMaxWidth(), singleLine = true,
        label = { Text(stringResource(R.string.project_slot_default, slot.number)) })
    ProjectChoice(stringResource(R.string.project_slot_role), slot.role, listOf(
        "MEMBER" to stringResource(R.string.project_member),
        "LEADER" to stringResource(R.string.project_leader)
    ), stringResource(R.string.project_member), enabled && owner, fullWidth = true) {
        if (it != null) change(slot.copy(role = it))
    }
}

@Composable
internal fun ProjectMemberSlots(workspace: Workspace, role: String?, busy: Boolean,
    save: (MemberSlot) -> Unit, swap: (String, String) -> Unit, claim: (String?) -> Unit) {
    val owner = role == "OWNER"
    val manager = owner || role == "LEADER"
    val slots = workspace.project.slots
    var edit by rememberSaveable { mutableStateOf<MemberSlot?>(null) }
    var swapping by rememberSaveable { mutableStateOf(false) }
    var first by rememberSaveable { mutableStateOf<String?>(null) }
    var second by rememberSaveable { mutableStateOf<String?>(null) }
    val ownerUid = workspace.project.ownerUid
    val swappable = slots.filter { it.memberUid != null && (owner || (it.role == "MEMBER" && it.memberUid != ownerUid)) }
    val slotLimit = if (slots.any { it.memberUid == ownerUid || it.id == "slot-owner" }) 30 else 29
    GlassCard(Modifier.fillMaxWidth()) {
        Text(stringResource(R.string.project_slots_heading), style = MaterialTheme.typography.titleMedium)
        if (slots.isEmpty()) Text(stringResource(R.string.project_slots_empty), style = MaterialTheme.typography.bodySmall)
        slots.forEach { slot ->
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(slot.slotLabel(), style = MaterialTheme.typography.titleSmall)
                    val member = workspace.members.firstOrNull { it.uid == slot.memberUid }
                    val roleLabel = stringResource(when {
                        slot.memberUid == ownerUid -> R.string.project_owner
                        slot.role == "LEADER" -> R.string.project_leader
                        else -> R.string.project_member
                    })
                    Text(listOf(roleLabel, member?.email?.ifBlank { member.uid }
                        ?: slot.memberUid ?: stringResource(R.string.project_slot_vacant)).joinToString(" · "),
                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                if (owner && (slot.memberUid == null || slot.memberUid == ownerUid)) TextButton(
                    onClick = { claim(if (slot.memberUid == null) slot.id else null) },
                    enabled = !busy, contentPadding = ProjectButtonPadding
                ) { Text(stringResource(if (slot.memberUid == null) R.string.project_slot_claim else R.string.project_slot_release)) }
                if (manager && (owner || slot.role == "MEMBER")) TextButton(
                    onClick = { edit = slot }, enabled = !busy, contentPadding = ProjectButtonPadding
                ) { Text(stringResource(R.string.common_edit)) }
            }
        }
        if (manager) Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            FilledTonalButton(onClick = { edit = MemberSlot("", "", "MEMBER", number = slots.size + 1) },
                enabled = !busy && slots.size < slotLimit, contentPadding = ProjectButtonPadding) {
                Text(stringResource(R.string.project_slot_add))
            }
            if (swappable.size >= 2) OutlinedButton(onClick = { first = null; second = null; swapping = true },
                enabled = !busy, contentPadding = ProjectButtonPadding) { Text(stringResource(R.string.project_slot_swap)) }
        }
    }
    val draft = edit
    if (draft != null && manager) AlertDialog(onDismissRequest = { edit = null },
        title = { Text(draft.slotLabel()) },
        text = { Column(verticalArrangement = Arrangement.spacedBy(8.dp)) { SlotFields(draft, !busy, owner) { edit = it } } },
        confirmButton = { TextButton(enabled = !busy, onClick = { save(draft); edit = null }) { Text(stringResource(R.string.editor_save)) } },
        dismissButton = { TextButton(onClick = { edit = null }) { Text(stringResource(R.string.common_cancel)) } })
    if (swapping && manager) AlertDialog(onDismissRequest = { swapping = false },
        title = { Text(stringResource(R.string.project_slot_swap)) },
        text = { Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(stringResource(R.string.project_slot_swap_hint))
            val options = swappable.map { slot ->
                val member = workspace.members.firstOrNull { it.uid == slot.memberUid }
                slot.id to "${slot.slotLabel()} · ${member?.email?.ifBlank { member.uid } ?: slot.memberUid}"
            }
            ProjectChoice(stringResource(R.string.project_slot_first), first, options.filter { it.first != second }, "", !busy, fullWidth = true) { first = it }
            ProjectChoice(stringResource(R.string.project_slot_second), second, options.filter { it.first != first }, "", !busy, fullWidth = true) { second = it }
        } }, confirmButton = { TextButton(enabled = !busy && first != null && second != null && first != second &&
            swappable.any { it.id == first } && swappable.any { it.id == second },
            onClick = { swap(first!!, second!!); swapping = false }) { Text(stringResource(R.string.common_confirm)) } },
        dismissButton = { TextButton(onClick = { swapping = false }) { Text(stringResource(R.string.common_cancel)) } })
}
