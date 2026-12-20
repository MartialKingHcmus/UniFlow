package vn.hcmus.uniflow.feature.project.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import vn.hcmus.uniflow.R
import vn.hcmus.uniflow.core.designsystem.UniFlowIcons
import vn.hcmus.uniflow.feature.project.domain.P1Record
import java.text.SimpleDateFormat
import java.util.Calendar

/** A read-only view of confirmed Project meetings; does not expose private calendars. */
@Composable
internal fun ProjectMeetingCalendar(meetings: List<P1Record>) {
    val dark = MaterialTheme.colorScheme.background.luminance() < 0.3f
    var offset by rememberSaveable { mutableIntStateOf(0) }
    val locale = LocalConfiguration.current.locales[0]
    val today = Calendar.getInstance()
    val month = Calendar.getInstance().apply { set(Calendar.DAY_OF_MONTH, 1); add(Calendar.MONTH, offset) }
    val year = month.get(Calendar.YEAR); val monthIndex = month.get(Calendar.MONTH)
    val leading = (month.get(Calendar.DAY_OF_WEEK) + 5) % 7
    val days = month.getActualMaximum(Calendar.DAY_OF_MONTH)
    val weeks = (leading + days + 6) / 7
    val events = meetings.groupingBy { meeting ->
        Calendar.getInstance().apply { timeInMillis = meeting.number("startAt").toLong() }.let {
            Triple(it.get(Calendar.YEAR), it.get(Calendar.MONTH), it.get(Calendar.DAY_OF_MONTH))
        }
    }.eachCount()
    GlassCard(Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(SimpleDateFormat("MMMM yyyy", locale).format(month.time), Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                IconButton(onClick = { offset-- }, enabled = offset > -120, modifier = Modifier.width(48.dp).height(36.dp)) {
                    Icon(UniFlowIcons.Back, stringResource(R.string.project_previous_month), Modifier.size(18.dp))
                }
                IconButton(onClick = { offset++ }, enabled = offset < 120, modifier = Modifier.width(48.dp).height(36.dp)) {
                    Icon(UniFlowIcons.Arrow, stringResource(R.string.project_next_month), Modifier.size(18.dp))
                }
            }
            val weekdays = if (locale.language == "vi") listOf("T2", "T3", "T4", "T5", "T6", "T7", "CN") else listOf("M", "T", "W", "T", "F", "S", "S")
            Row(Modifier.fillMaxWidth()) {
                weekdays.forEach { Text(it, Modifier.weight(1f), textAlign = androidx.compose.ui.text.style.TextAlign.Center, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant) }
            }
            Column {
                repeat(weeks) { week ->
                    Row(Modifier.fillMaxWidth()) {
                        repeat(7) { weekday ->
                            val day = week * 7 + weekday - leading + 1
                            val count = events[Triple(year, monthIndex, day)] ?: 0
                            val isToday = year == today.get(Calendar.YEAR) && monthIndex == today.get(Calendar.MONTH) && day == today.get(Calendar.DAY_OF_MONTH)
                            val description = if (day in 1..days) {
                                val date = (month.clone() as Calendar).apply { set(Calendar.DAY_OF_MONTH, day) }
                                SimpleDateFormat("EEE, d MMM yyyy", locale).format(date.time) + ", " + stringResource(R.string.project_meeting_count, count)
                            } else ""
                            Box(Modifier.weight(1f).heightIn(min = 31.dp).semantics { contentDescription = description }, contentAlignment = Alignment.Center) {
                                if (day in 1..days) {
                                    Box(Modifier.sizeIn(minWidth = 25.dp, minHeight = 25.dp).clip(CircleShape).background(if (isToday) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.65f)), contentAlignment = Alignment.Center) {
                                        Text(day.toString(), style = MaterialTheme.typography.labelMedium, color = if (isToday) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface)
                                    }
                                    if (count > 0) Box(Modifier.align(Alignment.BottomCenter).size(4.dp).clip(CircleShape).background(if (dark) MaterialTheme.colorScheme.secondary else Color(0xFF58CD87)))
                                }
                            }
                        }
                    }
                }
            }
            Text(stringResource(R.string.project_confirmed_calendar), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
