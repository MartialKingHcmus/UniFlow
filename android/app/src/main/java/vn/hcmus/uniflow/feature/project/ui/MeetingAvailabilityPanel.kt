package vn.hcmus.uniflow.feature.project.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.res.stringResource as s
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import vn.hcmus.uniflow.R
import vn.hcmus.uniflow.core.designsystem.UniFlowIcons
import vn.hcmus.uniflow.core.settings.userDateFormatter
import vn.hcmus.uniflow.feature.project.domain.*
import java.util.TimeZone

@Composable
internal fun MeetingAvailabilityPanel(vm: ProjectViewModel, state: ProjectState, w: Workspace, enabled: Boolean,
    now: Long, timeZone: String) {
    val dates = userDateFormatter()
    var selectedDay by rememberSaveable(w.project.id) { mutableLongStateOf(dayBoundary(now)) }
    val nextDay = dayBoundary(selectedDay, 1)
    val records = remember(state.p1.availability) { state.p1.availability.associateBy { it.id } }
    val mine = records[vm.uid]
    val ownWindows = remember(mine) { mine.declaredAvailability() }
    val zone = mine?.text("timeZone")?.takeIf(String::isNotBlank) ?: timeZone

    P1Section(s(R.string.project_availability_by_day)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { selectedDay = dayBoundary(selectedDay, -1) }, modifier = Modifier.size(40.dp)) {
                Icon(UniFlowIcons.Back, s(R.string.project_availability_previous_day))
            }
            Text(dates.date(selectedDay), Modifier.weight(1f), textAlign = TextAlign.Center, style = MaterialTheme.typography.titleSmall)
            IconButton(onClick = { selectedDay = nextDay }, modifier = Modifier.size(40.dp)) {
                Icon(UniFlowIcons.Arrow, s(R.string.project_availability_next_day))
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            listOf("00:00", "06:00", "12:00", "18:00", "24:00").forEach {
                Text(it, style = MaterialTheme.typography.labelSmall)
            }
        }
        val freeColor = MaterialTheme.colorScheme.tertiary
        val busyColor = MaterialTheme.colorScheme.errorContainer
        val grid = MaterialTheme.colorScheme.surface.copy(alpha = 0.75f)
        val span = (nextDay - selectedDay).toDouble()
        w.members.forEach { member ->
            val schedule = remember(records, member.uid) { MemberAvailability(records[member.uid]) }
            val segments = remember(schedule, selectedDay) { schedule.segments(selectedDay, nextDay) }
            val memberName = member.email.substringBefore('@').ifBlank { member.uid }
            Text(memberName, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.labelMedium)
            val ranges = segments.map { (range, free) ->
                val label = if (free) s(R.string.project_availability_free) else s(R.string.project_availability_busy)
                "${dates.time(range.first)}–${if (range.last + 1 == nextDay) "24:00" else dates.time(range.last + 1)} $label"
            }.joinToString()
            val description = s(R.string.project_availability_description, memberName, ranges)
            Canvas(Modifier.fillMaxWidth().height(9.dp).clip(RoundedCornerShape(3.dp))
                .semantics { contentDescription = description }) {
                segments.forEach { (range, free) ->
                    val left = ((range.first - selectedDay) / span * size.width).toFloat()
                    val width = ((range.last - range.first + 1) / span * size.width).toFloat()
                    drawRect(if (free) freeColor else busyColor, Offset(left, 0f), Size(width, size.height))
                }
                for (mark in 1..3) {
                    val x = size.width * mark / 4
                    drawLine(grid, Offset(x, 0f), Offset(x, size.height), strokeWidth = 1.dp.toPx())
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            AvailabilityLegend(s(R.string.project_availability_free), freeColor)
            AvailabilityLegend(s(R.string.project_availability_busy), busyColor)
        }
        Text(s(R.string.project_availability_assumption), style = MaterialTheme.typography.bodySmall)
    }

    MeetingOptions(s(R.string.project_availability_edit)) {
        var from by rememberSaveable(w.project.id) { mutableStateOf("") }
        var to by rememberSaveable(w.project.id) { mutableStateOf("") }
        var free by rememberSaveable(w.project.id) { mutableStateOf(false) }
        var share by rememberSaveable(w.project.id) { mutableStateOf(false) }
        val start = parsedDate(from)
        val end = parsedDate(to)
        val timeZoneInfo = remember(zone) { TimeZone.getTimeZone(zone) }
        val window = if (start != null && end != null && start >= now && end - start in 1..43_200_000L &&
            (!free || dayBoundary(start, zone = timeZoneInfo) == dayBoundary(end - 1, zone = timeZoneInfo)))
            AvailabilityWindow(start, end, free) else null

        fun save(windows: List<AvailabilityWindow>, done: () -> Unit = {}) {
            vm.submit("saveAvailability", w.project.id, mapOf("version" to (mine?.version() ?: 0), "timeZone" to zone,
                "consented" to windows.isNotEmpty(), "windows" to windows.map { it.payload() })) { done() }
        }

        Text(s(R.string.project_availability_edit_hint), style = MaterialTheme.typography.bodySmall)
        ownWindows.filter { it.intersects(selectedDay, nextDay) }.forEach { item ->
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Column(Modifier.weight(1f)) {
                    Text(s(if (item.free) R.string.project_availability_free else R.string.project_availability_busy),
                        style = MaterialTheme.typography.labelMedium)
                    Text("${dates.dateTime(item.start)} – ${dates.dateTime(item.end)}", style = MaterialTheme.typography.bodySmall)
                }
                TextButton(enabled = enabled, contentPadding = ProjectButtonPadding,
                    onClick = { save(ownWindows - item) }) { Text(s(R.string.common_delete)) }
            }
        }
        Text(s(R.string.p1_start)); DeadlineField(from, { from = it }, enabled)
        Text(s(R.string.p1_end)); DeadlineField(to, { to = it }, enabled)
        if (from.isNotBlank() && to.isNotBlank() && window == null) {
            Text(s(R.string.p1_interval_invalid), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
        }
        MeetingSwitch(s(R.string.project_availability_mark_free), free, enabled) { free = it }
        if (mine?.flag("consented") != true) MeetingSwitch(s(R.string.p1_share_free_busy), share, enabled) { share = it }
        val retained = ownWindows.filter { it.end > now }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            FilledTonalButton(contentPadding = ProjectButtonPadding, enabled = enabled && window != null && window !in retained &&
                retained.size < 30 && (share || mine?.flag("consented") == true), onClick = {
                window?.let { item ->
                    save(retained + item) {
                        selectedDay = dayBoundary(item.start)
                        from = ""
                        to = ""
                    }
                }
            }) { Text(s(R.string.project_availability_add)) }
            if (mine?.flag("consented") == true) TextButton(enabled = enabled, onClick = { save(emptyList()) { share = false } }) {
                Text(s(R.string.p1_revoke))
            }
        }
    }
}

@Composable
private fun AvailabilityLegend(label: String, color: androidx.compose.ui.graphics.Color) {
    Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
        Canvas(Modifier.size(8.dp)) { drawCircle(color) }
        Text(label, style = MaterialTheme.typography.labelSmall)
    }
}
