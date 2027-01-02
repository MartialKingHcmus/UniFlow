package vn.hcmus.uniflow.feature.academic.ui.timetable

import vn.hcmus.uniflow.core.designsystem.AppRefresh
import vn.hcmus.uniflow.core.designsystem.CompactFilterChip
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import vn.hcmus.uniflow.feature.academic.domain.model.ClassSession
import vn.hcmus.uniflow.feature.academic.domain.model.ClassSessionDraft
import vn.hcmus.uniflow.feature.academic.domain.model.LegacyClassInterval
import vn.hcmus.uniflow.feature.academic.domain.usecase.DetectScheduleConflict

private val weekdays = listOf("Thứ Hai", "Thứ Ba", "Thứ Tư", "Thứ Năm", "Thứ Sáu", "Thứ Bảy", "Chủ nhật")
private val shortWeekdays = listOf("T2", "T3", "T4", "T5", "T6", "T7", "CN")

internal enum class TimetableViewMode { ALL, WEEK, DAY }

internal data class TimetableDisplayState(
    val allClasses: List<ClassSession> = emptyList(),
    val weekDays: List<String> = emptyList(),
    val weekClassesByDay: Map<String, List<ClassSession>> = emptyMap(),
    val weekLegacyByDay: Map<String, List<LegacyClassInterval>> = emptyMap(),
    val dayClasses: List<ClassSession> = emptyList(),
    val visibleLegacy: List<LegacyClassInterval> = emptyList(),
    val emptyMessage: String? = null,
) {
    val showLegacySection: Boolean get() = visibleLegacy.isNotEmpty()
    val showEmptyState: Boolean get() = emptyMessage != null
    val hasWeekClasses: Boolean get() = weekClassesByDay.values.any { it.isNotEmpty() }

    fun dayScheduleCount(day: String): Int =
        weekClassesByDay[day].orEmpty().size + weekLegacyByDay[day].orEmpty().size
}

internal fun buildTimetableDisplayState(
    classes: List<ClassSession>,
    legacy: List<LegacyClassInterval>,
    selectedSemesterId: String?,
    viewMode: TimetableViewMode,
    anchorDate: String,
    filterWeekday: Int,
): TimetableDisplayState {
    val normalizedWeekday = filterWeekday.takeIf { it in 1..7 } ?: 0
    val semesterClasses = if (selectedSemesterId == null) {
        emptyList()
    } else {
        classes.filter { it.schedule.semesterId == selectedSemesterId }.distinctBy { it.id }
    }
    val weekDays = if (selectedSemesterId != null && viewMode == TimetableViewMode.WEEK) {
        DetectScheduleConflict.weekDays(anchorDate)
    } else {
        emptyList()
    }
    val visibleLegacy = legacy.asSequence()
        .distinctBy { it.id }
        .filter { row ->
            row.interval.endEpochMs > row.interval.startEpochMs &&
                DetectScheduleConflict.isKnownTimezone(row.timezone) &&
                (selectedSemesterId == null || row.semesterId == null || row.semesterId == selectedSemesterId) &&
                when {
                    selectedSemesterId == null -> true
                    viewMode == TimetableViewMode.ALL -> normalizedWeekday == 0 ||
                        DetectScheduleConflict.legacyOccursOnWeekday(row.interval, row.timezone, normalizedWeekday)
                    viewMode == TimetableViewMode.WEEK -> weekDays.any {
                        DetectScheduleConflict.legacyOccursOn(row.interval, row.timezone, it)
                    }
                    else -> DetectScheduleConflict.legacyOccursOn(row.interval, row.timezone, anchorDate)
                }
        }
        .toList()

    if (selectedSemesterId == null) {
        return TimetableDisplayState(visibleLegacy = visibleLegacy)
    }

    return when (viewMode) {
        TimetableViewMode.ALL -> {
            val filtered = semesterClasses.filter {
                normalizedWeekday == 0 || it.schedule.weekday == normalizedWeekday
            }
            val empty = if (filtered.isEmpty() && visibleLegacy.isEmpty()) {
                if (normalizedWeekday == 0) {
                    "Chưa có ca học nào trong học kỳ này."
                } else {
                    "Không có ca học vào ${weekdays[normalizedWeekday - 1]}."
                }
            } else {
                null
            }
            TimetableDisplayState(
                allClasses = filtered,
                visibleLegacy = visibleLegacy,
                emptyMessage = empty,
            )
        }

        TimetableViewMode.WEEK -> {
            if (weekDays.size != 7) {
                return TimetableDisplayState(visibleLegacy = visibleLegacy)
            }
            val byDay = weekDays.associateWith { day ->
                semesterClasses
                    .filter { DetectScheduleConflict.occursOn(it.schedule, day) }
                    .sortedBy { it.schedule.startMinute }
            }
            val legacyByDay = weekDays.associateWith { day ->
                visibleLegacy.filter { DetectScheduleConflict.legacyOccursOn(it.interval, it.timezone, day) }
            }
            val hasClasses = byDay.values.any { it.isNotEmpty() }
            val empty = if (!hasClasses && visibleLegacy.isEmpty()) {
                "Không có ca học trong tuần ${weekDays.first()} → ${weekDays.last()}."
            } else {
                null
            }
            TimetableDisplayState(
                weekDays = weekDays,
                weekClassesByDay = byDay,
                weekLegacyByDay = legacyByDay,
                visibleLegacy = visibleLegacy,
                emptyMessage = empty,
            )
        }

        TimetableViewMode.DAY -> {
            val dayList = semesterClasses
                .filter { DetectScheduleConflict.occursOn(it.schedule, anchorDate) }
                .sortedBy { it.schedule.startMinute }
            val empty = if (dayList.isEmpty() && visibleLegacy.isEmpty()) {
                "Không có ca học trong ngày $anchorDate."
            } else {
                null
            }
            TimetableDisplayState(
                dayClasses = dayList,
                visibleLegacy = visibleLegacy,
                emptyMessage = empty,
            )
        }
    }
}

@Composable
fun TimetableScreen(viewModel: TimetableViewModel) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    AppRefresh(state is TimetableUiState.Loading, viewModel::retry, enabled = (state as? TimetableUiState.Ready)?.busy != true) {
        Column(
            modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Thời khóa biểu", style = MaterialTheme.typography.headlineMedium)
                val ready = state as? TimetableUiState.Ready
                if (ready != null) {
                    TextButton(enabled = !ready.busy, onClick = viewModel::retry) { Text("Làm mới") }
                }
            }
            when (val current = state) {
                TimetableUiState.Loading -> {
                    CircularProgressIndicator()
                    Text("Đang tải thời khóa biểu…")
                }
                is TimetableUiState.Error -> {
                    Text(current.message, color = MaterialTheme.colorScheme.error)
                    Button(onClick = viewModel::retry) { Text("Thử lại") }
                }
                is TimetableUiState.Ready -> TimetableContent(current, viewModel)
            }
        }
    }
}

@Composable
private fun TimetableContent(state: TimetableUiState.Ready, viewModel: TimetableViewModel) {
    var formOpen by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<ClassSession?>(null) }
    var deleting by remember { mutableStateOf<ClassSession?>(null) }
    var viewing by remember { mutableStateOf<ClassSession?>(null) }
    var viewingLegacy by remember { mutableStateOf<LegacyClassInterval?>(null) }
    var viewModeName by rememberSaveable { mutableStateOf(TimetableViewMode.ALL.name) }
    val viewMode = TimetableViewMode.entries.firstOrNull { it.name == viewModeName } ?: TimetableViewMode.ALL
    var anchorDate by rememberSaveable { mutableStateOf(DetectScheduleConflict.todayIso()) }
    var dateInput by rememberSaveable { mutableStateOf(anchorDate) }
    var filterWeekday by rememberSaveable { mutableIntStateOf(0) }

    Selector("Học kỳ", state.semesters.map { it.semesterId to it.label }, state.selectedSemesterId, !state.busy) {
        viewModel.selectSemester(it)
    }
    if (state.timetable.fromCache) {
        Text("Đang hiển thị dữ liệu lưu trên máy. Chưa xác nhận với máy chủ.")
    }
    if (state.timetable.unreadableCount > 0) {
        Text(
            "${state.timetable.unreadableCount} bản ghi không có khoảng giờ hợp lệ.",
            color = MaterialTheme.colorScheme.error,
        )
    }
    if (!formOpen && deleting == null && viewing == null && viewingLegacy == null) {
        MutationMessage(state, onDismiss = viewModel::clearMessage)
    }

    val term = state.selectedSemesterId
    val courses = state.courses.filter { it.semesterId == term }
    val courseNameById = courses.associate { it.courseId to it.name }
    val semesterName = state.semesters.firstOrNull { it.semesterId == term }?.label ?: term.orEmpty()

    if (term == null) {
        Text("Chưa có học kỳ. Chờ dữ liệu từ TV4.")
    } else if (courses.isEmpty()) {
        Text("Học kỳ này chưa có môn học. Chờ dữ liệu từ TV4.")
    } else {
        Button(enabled = !state.busy, onClick = {
            viewModel.clearMessage()
            editing = null
            formOpen = true
        }) { Text("Thêm ca học") }
    }

    val display = remember(state.timetable.classes, state.timetable.legacy, term, viewMode, anchorDate, filterWeekday) {
        buildTimetableDisplayState(
            classes = state.timetable.classes,
            legacy = state.timetable.legacy,
            selectedSemesterId = term,
            viewMode = viewMode,
            anchorDate = anchorDate,
            filterWeekday = filterWeekday,
        )
    }
    val trimmedDateInput = dateInput.trim()
    val dateInputValid = trimmedDateInput.isNotEmpty() && DetectScheduleConflict.weekdayOf(trimmedDateInput) != null
    val dayDateInputInvalid = viewMode == TimetableViewMode.DAY && trimmedDateInput.isNotEmpty() && !dateInputValid

    if (term != null) {
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            CompactFilterChip(
                selected = viewMode == TimetableViewMode.ALL,
                onClick = { viewModeName = TimetableViewMode.ALL.name },
                label = { Text("Tất cả") },
            )
            CompactFilterChip(
                selected = viewMode == TimetableViewMode.WEEK,
                onClick = { viewModeName = TimetableViewMode.WEEK.name },
                label = { Text("Theo tuần") },
            )
            CompactFilterChip(
                selected = viewMode == TimetableViewMode.DAY,
                onClick = {
                    dateInput = anchorDate
                    viewModeName = TimetableViewMode.DAY.name
                },
                label = { Text("Theo ngày") },
            )
        }

        when (viewMode) {
            TimetableViewMode.ALL -> {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.Bottom,
                ) {
                    OutlinedButton(onClick = { filterWeekday = 0 }) { Text("Tất cả thứ") }
                    Selector(
                        "Theo thứ",
                        weekdays.mapIndexed { i, day -> (i + 1).toString() to day },
                        filterWeekday.takeIf { it != 0 }?.toString(),
                    ) {
                        filterWeekday = it.toInt()
                    }
                }
                val emptyMessage = display.emptyMessage
                if (emptyMessage != null) {
                    Text(emptyMessage)
                }
                for (session in display.allClasses) key(session.id) {
                    ClassSessionCard(
                        session = session,
                        courseName = courseNameById[session.schedule.courseId] ?: session.schedule.courseId,
                        busy = state.busy,
                        canEdit = courses.isNotEmpty(),
                        onView = {
                            viewModel.clearMessage()
                            viewing = session
                        },
                        onEdit = {
                            viewModel.clearMessage()
                            editing = session
                            formOpen = true
                        },
                        onDelete = {
                            viewModel.clearMessage()
                            deleting = session
                        },
                    )
                }
            }

            TimetableViewMode.WEEK -> {
                val weekDays = display.weekDays
                if (weekDays.size == 7) {
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OutlinedButton(onClick = {
                            DetectScheduleConflict.shiftDays(anchorDate, -7)?.let {
                                anchorDate = it
                                dateInput = it
                            }
                        }) { Text("← Tuần trước") }
                        OutlinedButton(onClick = {
                            val today = DetectScheduleConflict.todayIso()
                            anchorDate = today
                            dateInput = today
                        }) { Text("Tuần này") }
                        OutlinedButton(onClick = {
                            DetectScheduleConflict.shiftDays(anchorDate, 7)?.let {
                                anchorDate = it
                                dateInput = it
                            }
                        }) { Text("Tuần sau →") }
                    }
                    Text(
                        "Tuần ${weekDays.first()} → ${weekDays.last()}",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        weekDays.forEachIndexed { index, day ->
                            val count = display.dayScheduleCount(day)
                            val suffix = if (count > 0) " ($count)" else ""
                            CompactFilterChip(
                                selected = day == anchorDate,
                                onClick = {
                                    anchorDate = day
                                    dateInput = day
                                    viewModeName = TimetableViewMode.DAY.name
                                },
                                label = { Text("${shortWeekdays[index]} ${day.takeLast(2)}$suffix") },
                            )
                        }
                    }
                    val emptyMessage = display.emptyMessage
                    if (emptyMessage != null) {
                        Text(emptyMessage)
                    } else if (display.hasWeekClasses) {
                        weekDays.forEachIndexed { index, day ->
                            val dayClasses = display.weekClassesByDay[day].orEmpty()
                            if (dayClasses.isNotEmpty()) {
                                Text(
                                    "${weekdays[index]} · $day",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                )
                                for (session in dayClasses) key("$day:${session.id}") {
                                    ClassSessionCard(
                                        session = session,
                                        courseName = courseNameById[session.schedule.courseId] ?: session.schedule.courseId,
                                        busy = state.busy,
                                        canEdit = courses.isNotEmpty(),
                                        onView = {
                                            viewModel.clearMessage()
                                            viewing = session
                                        },
                                        onEdit = {
                                            viewModel.clearMessage()
                                            editing = session
                                            formOpen = true
                                        },
                                        onDelete = {
                                            viewModel.clearMessage()
                                            deleting = session
                                        },
                                    )
                                }
                            }
                        }
                    }
                }
            }

            TimetableViewMode.DAY -> {
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedButton(onClick = {
                        DetectScheduleConflict.shiftDays(anchorDate, -1)?.let {
                            anchorDate = it
                            dateInput = it
                        }
                    }) { Text("← Trước") }
                    OutlinedButton(onClick = {
                        val today = DetectScheduleConflict.todayIso()
                        anchorDate = today
                        dateInput = today
                    }) { Text("Hôm nay") }
                    OutlinedButton(onClick = {
                        DetectScheduleConflict.shiftDays(anchorDate, 1)?.let {
                            anchorDate = it
                            dateInput = it
                        }
                    }) { Text("Sau →") }
                }
                val activeWeekday = DetectScheduleConflict.weekdayOf(anchorDate)
                val dayHeading = if (activeWeekday != null) "${weekdays[activeWeekday - 1]} · $anchorDate" else anchorDate
                Text(dayHeading, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                OutlinedTextField(
                    value = dateInput,
                    onValueChange = { value ->
                        dateInput = value
                        val trimmed = value.trim()
                        if (DetectScheduleConflict.weekdayOf(trimmed) != null) anchorDate = trimmed
                    },
                    label = { Text("Chuyển tới ngày (yyyy-MM-dd)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                if (dayDateInputInvalid) {
                    Text("Ngày lọc không hợp lệ", color = MaterialTheme.colorScheme.error)
                } else {
                    val emptyMessage = display.emptyMessage
                    if (emptyMessage != null) {
                        Text(emptyMessage)
                    } else {
                        for (session in display.dayClasses) key("$anchorDate:${session.id}") {
                            ClassSessionCard(
                                session = session,
                                courseName = courseNameById[session.schedule.courseId] ?: session.schedule.courseId,
                                busy = state.busy,
                                canEdit = courses.isNotEmpty(),
                                onView = {
                                    viewModel.clearMessage()
                                    viewing = session
                                },
                                onEdit = {
                                    viewModel.clearMessage()
                                    editing = session
                                    formOpen = true
                                },
                                onDelete = {
                                    viewModel.clearMessage()
                                    deleting = session
                                },
                            )
                        }
                    }
                }
            }
        }
    }

    if (display.showLegacySection && !dayDateInputInvalid) {
        HorizontalDivider()
        Text("Lịch cũ · chỉ xem", style = MaterialTheme.typography.titleMedium)
        for (row in display.visibleLegacy) key(row.id) {
            val format = remember(row.timezone) {
                SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.ROOT).apply {
                    timeZone = TimeZone.getTimeZone(row.timezone)
                }
            }
            Card(Modifier.fillMaxWidth().clickable { viewingLegacy = row }) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(row.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    Text("${format.format(Date(row.interval.startEpochMs))} → ${format.format(Date(row.interval.endEpochMs))}")
                    Text(if (row.semesterId == null) "${row.timezone} · Chưa rõ học kỳ" else row.timezone)
                }
            }
        }
    }

    if (formOpen && term != null && courses.isNotEmpty()) {
        key(editing?.id, term) {
            SessionEditor(
                state = state,
                term = term,
                courseOptions = courses.map { it.courseId to it.name },
                defaultDate = anchorDate,
                viewModel = viewModel,
                editing = editing,
            ) {
                formOpen = false
            }
        }
    }

    viewing?.let { session ->
        ClassDetailDialog(
            session = session,
            courseName = courseNameById[session.schedule.courseId] ?: session.schedule.courseId,
            semesterName = semesterName,
            busy = state.busy,
            canEdit = courses.isNotEmpty(),
            onDismiss = { viewing = null },
            onEdit = {
                viewing = null
                viewModel.clearMessage()
                editing = session
                formOpen = true
            },
            onDelete = {
                viewing = null
                viewModel.clearMessage()
                deleting = session
            },
        )
    }

    viewingLegacy?.let { row ->
        LegacyDetailDialog(row = row, onDismiss = { viewingLegacy = null })
    }

    deleting?.let { target ->
        val schedule = target.schedule
        val courseName = courseNameById[schedule.courseId] ?: schedule.courseId
        AlertDialog(
            onDismissRequest = { if (!state.busy) deleting = null },
            title = { Text("Xóa ca học?") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        "$courseName (${weekdays[schedule.weekday - 1]} ${formatMinute(schedule.startMinute)}–${formatMinute(schedule.endMinute)}, phòng ${schedule.room}) sẽ bị xóa.",
                    )
                    MutationMessage(state)
                }
            },
            confirmButton = {
                TextButton(enabled = !state.busy, onClick = {
                    viewModel.delete(target.id) { deleting = null }
                }) { Text("Xác nhận xóa") }
            },
            dismissButton = {
                TextButton(enabled = !state.busy, onClick = { deleting = null }) { Text("Hủy") }
            },
        )
    }
}

@Composable
private fun ClassSessionCard(
    session: ClassSession,
    courseName: String,
    busy: Boolean,
    canEdit: Boolean,
    onView: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    val schedule = session.schedule
    Card(Modifier.fillMaxWidth().clickable(onClick = onView)) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(courseName, style = MaterialTheme.typography.titleMedium)
            Text("${weekdays[schedule.weekday - 1]} · ${formatMinute(schedule.startMinute)}–${formatMinute(schedule.endMinute)}")
            Text("Phòng ${schedule.room} · ${schedule.timezone}")
            Text("${schedule.effectiveFrom} → ${schedule.effectiveUntil} · ${if (schedule.repeatsWeekly) "Hằng tuần" else "Một lần"}")
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                TextButton(enabled = !busy, onClick = onView) { Text("Chi tiết") }
                TextButton(enabled = !busy && canEdit, onClick = onEdit) { Text("Sửa") }
                TextButton(enabled = !busy, onClick = onDelete) { Text("Xóa") }
            }
        }
    }
}

@Composable
private fun ClassDetailDialog(
    session: ClassSession,
    courseName: String,
    semesterName: String,
    busy: Boolean,
    canEdit: Boolean,
    onDismiss: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    val schedule = session.schedule
    val durationMinutes = schedule.endMinute - schedule.startMinute
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Chi tiết ca học") },
        text = {
            Column(
                modifier = Modifier.heightIn(max = 460.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text("Môn học: $courseName (${schedule.courseId})", fontWeight = FontWeight.SemiBold)
                Text("Học kỳ: $semesterName (${schedule.semesterId})")
                Text("Thứ: ${weekdays[schedule.weekday - 1]}")
                Text("Giờ học: ${formatMinute(schedule.startMinute)}–${formatMinute(schedule.endMinute)} ($durationMinutes phút)")
                Text("Phòng học: ${schedule.room}")
                Text("Lặp lại: ${if (schedule.repeatsWeekly) "Hằng tuần" else "Một lần"}")
                Text("Hiệu lực: ${schedule.effectiveFrom} → ${schedule.effectiveUntil}")
                Text("Múi giờ: ${schedule.timezone}")
                HorizontalDivider()
                Text("Mã ca học: ${session.id}", style = MaterialTheme.typography.bodySmall)
                Text("Nguồn: TIMETABLE", style = MaterialTheme.typography.bodySmall)
            }
        },
        confirmButton = {
            TextButton(enabled = !busy && canEdit, onClick = onEdit) { Text("Sửa") }
        },
        dismissButton = {
            Row {
                TextButton(enabled = !busy, onClick = onDelete) { Text("Xóa") }
                TextButton(onClick = onDismiss) { Text("Đóng") }
            }
        },
    )
}

@Composable
private fun LegacyDetailDialog(
    row: LegacyClassInterval,
    onDismiss: () -> Unit,
) {
    val format = remember(row.timezone) {
        SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.ROOT).apply {
            timeZone = TimeZone.getTimeZone(row.timezone)
        }
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Lịch cũ (chỉ xem)") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(row.title, fontWeight = FontWeight.SemiBold)
                Text("Thời gian: ${format.format(Date(row.interval.startEpochMs))} → ${format.format(Date(row.interval.endEpochMs))}")
                Text("Múi giờ: ${row.timezone}")
                Text("Học kỳ: ${row.semesterId ?: "Chưa rõ học kỳ"}")
                Text("Mã bản ghi: ${row.id}", style = MaterialTheme.typography.bodySmall)
                HorizontalDivider()
                Text(
                    "Bản ghi lịch cũ không có đầy đủ thông tin lặp lại nên chỉ hiển thị để đối chiếu trùng lịch và không bị ghi đè tự động.",
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Đóng") } },
    )
}

@Composable
private fun SessionEditor(
    state: TimetableUiState.Ready,
    term: String,
    courseOptions: List<Pair<String, String>>,
    defaultDate: String,
    viewModel: TimetableViewModel,
    editing: ClassSession?,
    onClose: () -> Unit,
) {
    val original = editing?.schedule
    val initialDate = original?.effectiveFrom ?: defaultDate
    val initialWeekday = original?.weekday ?: DetectScheduleConflict.weekdayOf(initialDate) ?: 1
    var courseId by rememberSaveable { mutableStateOf(original?.courseId ?: courseOptions.first().first) }
    var weekday by rememberSaveable { mutableIntStateOf(initialWeekday) }
    var start by rememberSaveable { mutableStateOf(original?.let { formatMinute(it.startMinute) } ?: "08:00") }
    var end by rememberSaveable { mutableStateOf(original?.let { formatMinute(it.endMinute) } ?: "09:30") }
    var room by rememberSaveable { mutableStateOf(original?.room.orEmpty()) }
    var from by rememberSaveable { mutableStateOf(initialDate) }
    var until by rememberSaveable { mutableStateOf(original?.effectiveUntil.orEmpty()) }
    var weekly by rememberSaveable { mutableStateOf(original?.repeatsWeekly ?: true) }
    var attemptedSave by remember { mutableStateOf(false) }
    val timezone = remember { original?.timezone ?: TimeZone.getDefault().id }
    val startMinute = parseMinute(start.trim(), allowMidnight = false)
    val endMinute = parseMinute(end.trim(), allowMidnight = true)
    val effectiveFrom = from.trim()
    val effectiveUntil = if (weekly) until.trim() else effectiveFrom
    val draft = if (startMinute != null && endMinute != null) {
        ClassSessionDraft(
            semesterId = term,
            courseId = courseId,
            weekday = weekday,
            startMinute = startMinute,
            endMinute = endMinute,
            room = room.trim(),
            effectiveFrom = effectiveFrom,
            effectiveUntil = effectiveUntil,
            repeatsWeekly = weekly,
            timezone = timezone,
        )
    } else {
        null
    }
    val validationError = if (draft == null) "Nhập giờ theo dạng HH:mm" else viewModel.validate(draft, editing?.id)
    val conflictMessage = if (draft != null) viewModel.conflictWarning(draft, editing?.id) else null
    val isConflict = conflictMessage != null && validationError == conflictMessage

    AlertDialog(
        onDismissRequest = { if (!state.busy) onClose() },
        title = { Text(if (editing == null) "Thêm ca học" else "Sửa ca học") },
        text = {
            Column(
                Modifier.heightIn(max = 490.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                if (state.timetable.fromCache) {
                    Text(
                        "Đang xem cache cục bộ — cần kết nối máy chủ để kiểm tra trùng lịch và lưu.",
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
                Selector("Môn học", courseOptions, courseId, !state.busy) { courseId = it }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text("Lặp hằng tuần")
                    Switch(
                        checked = weekly,
                        onCheckedChange = { checked ->
                            weekly = checked
                            if (!checked) {
                                DetectScheduleConflict.weekdayOf(from.trim())?.let { weekday = it }
                            }
                        },
                        enabled = !state.busy,
                    )
                }
                if (weekly) {
                    Selector(
                        "Thứ",
                        weekdays.mapIndexed { i, day -> (i + 1).toString() to day },
                        weekday.toString(),
                        !state.busy,
                    ) { weekday = it.toInt() }
                } else {
                    Text("Thứ: ${weekdays[weekday - 1]} (tự khớp ngày học)")
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        start,
                        { start = it },
                        label = { Text("Bắt đầu HH:mm") },
                        enabled = !state.busy,
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        end,
                        { end = it },
                        label = { Text("Kết thúc HH:mm") },
                        enabled = !state.busy,
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                }
                OutlinedTextField(
                    room,
                    { room = it },
                    label = { Text("Phòng học") },
                    enabled = !state.busy,
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    from,
                    { value ->
                        from = value
                        if (!weekly) {
                            DetectScheduleConflict.weekdayOf(value.trim())?.let { weekday = it }
                        }
                    },
                    label = { Text(if (weekly) "Từ ngày yyyy-MM-dd" else "Ngày học yyyy-MM-dd") },
                    enabled = !state.busy,
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                if (weekly) {
                    OutlinedTextField(
                        until,
                        { until = it },
                        label = { Text("Đến ngày yyyy-MM-dd") },
                        enabled = !state.busy,
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                Text("Múi giờ: $timezone")
                if (conflictMessage != null) {
                    Text(
                        "Cảnh báo trùng lịch: $conflictMessage",
                        color = MaterialTheme.colorScheme.error,
                        fontWeight = FontWeight.SemiBold,
                    )
                } else if (validationError != null && (attemptedSave || editing != null)) {
                    Text(validationError, color = MaterialTheme.colorScheme.error)
                }
                MutationMessage(state)
            }
        },
        confirmButton = {
            Button(enabled = !state.busy && !isConflict, onClick = {
                if (validationError != null || draft == null) {
                    attemptedSave = true
                } else {
                    viewModel.save(draft, editing?.id, onClose)
                }
            }) { Text(if (editing == null) "Thêm ca" else "Lưu thay đổi") }
        },
        dismissButton = { TextButton(enabled = !state.busy, onClick = onClose) { Text("Hủy") } },
    )
}

@Composable
private fun MutationMessage(state: TimetableUiState.Ready, onDismiss: (() -> Unit)? = null) {
    if (state.busy) Text("Đang cập nhật…")
    val message = state.message
    if (message != null) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = message,
                color = if (state.mutationFailed) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                modifier = Modifier.weight(1f),
            )
            if (!state.busy && onDismiss != null) {
                TextButton(onClick = onDismiss) { Text("Đóng") }
            }
        }
    }
}

@Composable
private fun Selector(
    label: String,
    options: List<Pair<String, String>>,
    selected: String?,
    enabled: Boolean = true,
    onSelect: (String) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    Column {
        Text(label, style = MaterialTheme.typography.labelLarge)
        OutlinedButton(onClick = { expanded = true }, enabled = enabled && options.isNotEmpty()) {
            Text(options.firstOrNull { it.first == selected }?.second ?: "Chọn $label")
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            options.forEach { (id, title) ->
                DropdownMenuItem(text = { Text(title) }, onClick = { expanded = false; onSelect(id) })
            }
        }
    }
}

private val clockTime = Regex("[0-9]{2}:[0-9]{2}")

private fun parseMinute(value: String, allowMidnight: Boolean): Int? {
    if (allowMidnight && value == "24:00") return 1440
    if (!clockTime.matches(value)) return null
    val hour = value.substring(0, 2).toInt()
    val minute = value.substring(3, 5).toInt()
    return if (hour in 0..23 && minute in 0..59) hour * 60 + minute else null
}

private fun formatMinute(value: Int): String = "%02d:%02d".format(Locale.ROOT, value / 60, value % 60)
