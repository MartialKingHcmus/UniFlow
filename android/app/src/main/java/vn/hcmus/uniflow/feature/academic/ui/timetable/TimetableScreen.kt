package vn.hcmus.uniflow.feature.academic.ui.timetable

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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import vn.hcmus.uniflow.feature.academic.domain.model.ClassSession
import vn.hcmus.uniflow.feature.academic.domain.model.ClassSessionDraft
import vn.hcmus.uniflow.feature.academic.domain.usecase.DetectScheduleConflict

private val weekdays = listOf("Thứ Hai", "Thứ Ba", "Thứ Tư", "Thứ Năm", "Thứ Sáu", "Thứ Bảy", "Chủ nhật")

@Composable
fun TimetableScreen(viewModel: TimetableViewModel) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("Thời khóa biểu", style = MaterialTheme.typography.headlineMedium)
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

@Composable
private fun TimetableContent(state: TimetableUiState.Ready, viewModel: TimetableViewModel) {
    var formOpen by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<ClassSession?>(null) }
    var deleting by remember { mutableStateOf<ClassSession?>(null) }
    var filterDate by rememberSaveable { mutableStateOf("") }
    var filterWeekday by rememberSaveable { mutableStateOf(0) }

    Selector("Học kỳ", state.semesters.map { it.semesterId to it.label }, state.selectedSemesterId, !state.busy) {
        viewModel.selectSemester(it)
    }
    if (state.timetable.fromCache) Text("Đang hiển thị dữ liệu lưu trên máy. Chưa xác nhận với máy chủ.")
    if (state.timetable.unreadableCount > 0) {
        Text("${state.timetable.unreadableCount} bản ghi không có khoảng giờ hợp lệ.",
            color = MaterialTheme.colorScheme.error)
    }
    if (!formOpen && deleting == null) MutationMessage(state)
    val term = state.selectedSemesterId
    val courses = state.courses.filter { it.semesterId == term }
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
    if (term != null) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = { filterDate = ""; filterWeekday = 0 }) { Text("Tất cả") }
            Selector("Theo thứ", weekdays.mapIndexed { i, day -> (i + 1).toString() to day },
                filterWeekday.takeIf { it != 0 }?.toString()) {
                filterWeekday = it.toInt()
                filterDate = ""
            }
        }
        OutlinedTextField(filterDate, { filterDate = it; filterWeekday = 0 },
            label = { Text("Theo ngày (yyyy-MM-dd)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        if (filterDate.isNotBlank() && DetectScheduleConflict.weekdayOf(filterDate) == null) {
            Text("Ngày lọc không hợp lệ", color = MaterialTheme.colorScheme.error)
        }
        val classes = state.timetable.classes.filter {
            val schedule = it.schedule
            schedule.semesterId == term && when {
                filterDate.isNotBlank() -> DetectScheduleConflict.occursOn(schedule, filterDate)
                filterWeekday != 0 -> schedule.weekday == filterWeekday
                else -> true
            }
        }
        if (classes.isEmpty()) Text("Không có ca học trong lựa chọn này.")
        for (session in classes) key(session.id) {
            val schedule = session.schedule
            val name = courses.firstOrNull { it.courseId == schedule.courseId }?.name ?: schedule.courseId
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp)) {
                    Text(name, style = MaterialTheme.typography.titleMedium)
                    Text("${weekdays[schedule.weekday - 1]} · ${formatMinute(schedule.startMinute)}–${formatMinute(schedule.endMinute)}")
                    Text("Phòng ${schedule.room} · ${schedule.timezone}")
                    Text("${schedule.effectiveFrom} → ${schedule.effectiveUntil} · ${if (schedule.repeatsWeekly) "Hằng tuần" else "Một lần"}")
                    Row {
                        TextButton(enabled = !state.busy && courses.isNotEmpty(), onClick = {
                            viewModel.clearMessage()
                            editing = session
                            formOpen = true
                        }) { Text("Sửa") }
                        TextButton(enabled = !state.busy, onClick = {
                            viewModel.clearMessage()
                            deleting = session
                        }) { Text("Xóa") }
                    }
                }
            }
        }
    }
    if (state.timetable.legacy.isNotEmpty()) {
        Text("Lịch cũ · chỉ xem", style = MaterialTheme.typography.titleMedium)
        for (row in state.timetable.legacy) key(row.id) {
            val format = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.ROOT).apply {
                timeZone = TimeZone.getTimeZone(row.timezone)
            }
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp)) {
                    Text(row.title)
                    Text("${format.format(Date(row.interval.startEpochMs))} → ${format.format(Date(row.interval.endEpochMs))}")
                    Text(row.timezone)
                }
            }
        }
    }
    if (formOpen && term != null && courses.isNotEmpty()) {
        key(editing?.id, term) {
            SessionEditor(state, term, courses.map { it.courseId to it.name }, viewModel, editing) {
                formOpen = false
            }
        }
    }
    deleting?.let { target ->
        AlertDialog(
            onDismissRequest = { if (!state.busy) deleting = null },
            title = { Text("Xóa ca học?") },
            text = {
                Column {
                    Text("Ca học tại phòng ${target.schedule.room} sẽ bị xóa.")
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
private fun SessionEditor(
    state: TimetableUiState.Ready,
    term: String,
    courseOptions: List<Pair<String, String>>,
    viewModel: TimetableViewModel,
    editing: ClassSession?,
    onClose: () -> Unit,
) {
    val original = editing?.schedule
    var courseId by rememberSaveable { mutableStateOf(original?.courseId ?: courseOptions.first().first) }
    var weekday by rememberSaveable { mutableStateOf(original?.weekday ?: 1) }
    var start by rememberSaveable { mutableStateOf(original?.let { formatMinute(it.startMinute) } ?: "08:00") }
    var end by rememberSaveable { mutableStateOf(original?.let { formatMinute(it.endMinute) } ?: "09:30") }
    var room by rememberSaveable { mutableStateOf(original?.room.orEmpty()) }
    var from by rememberSaveable { mutableStateOf(original?.effectiveFrom.orEmpty()) }
    var until by rememberSaveable { mutableStateOf(original?.effectiveUntil.orEmpty()) }
    var weekly by rememberSaveable { mutableStateOf(original?.repeatsWeekly ?: true) }
    val timezone = remember { original?.timezone ?: TimeZone.getDefault().id }
    val startMinute = parseMinute(start, allowMidnight = false)
    val endMinute = parseMinute(end, allowMidnight = true)
    val draft = if (startMinute != null && endMinute != null) {
        ClassSessionDraft(term, courseId, weekday, startMinute, endMinute, room,
            from, if (weekly) until else from, weekly, timezone)
    } else null
    val warning = if (draft == null) "Nhập giờ theo dạng HH:mm" else viewModel.validate(draft, editing?.id)

    AlertDialog(
        onDismissRequest = { if (!state.busy) onClose() },
        title = { Text(if (editing == null) "Thêm ca học" else "Sửa ca học") },
        text = {
            Column(
                Modifier.heightIn(max = 490.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Selector("Môn học", courseOptions, courseId, !state.busy) { courseId = it }
                Selector("Thứ", weekdays.mapIndexed { i, day -> (i + 1).toString() to day },
                    weekday.toString(), !state.busy) { weekday = it.toInt() }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(start, { start = it }, label = { Text("Bắt đầu HH:mm") },
                        enabled = !state.busy, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(end, { end = it }, label = { Text("Kết thúc HH:mm") },
                        enabled = !state.busy, singleLine = true, modifier = Modifier.weight(1f))
                }
                OutlinedTextField(room, { room = it }, label = { Text("Phòng học") },
                    enabled = !state.busy, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row {
                    Text("Lặp hằng tuần")
                    Switch(checked = weekly, onCheckedChange = { weekly = it }, enabled = !state.busy)
                }
                OutlinedTextField(from, { from = it }, label = { Text("Từ ngày yyyy-MM-dd") },
                    enabled = !state.busy, singleLine = true, modifier = Modifier.fillMaxWidth())
                if (weekly) OutlinedTextField(until, { until = it }, label = { Text("Đến ngày yyyy-MM-dd") },
                    enabled = !state.busy, singleLine = true, modifier = Modifier.fillMaxWidth())
                Text(timezone)
                warning?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                MutationMessage(state)
            }
        },
        confirmButton = {
            Button(enabled = warning == null && !state.busy, onClick = {
                draft?.let { viewModel.save(it, editing?.id, onClose) }
            }) { Text(if (editing == null) "Thêm ca" else "Lưu thay đổi") }
        },
        dismissButton = { TextButton(enabled = !state.busy, onClick = onClose) { Text("Hủy") } },
    )
}

@Composable
private fun MutationMessage(state: TimetableUiState.Ready) {
    if (state.busy) Text("Đang cập nhật…")
    state.message?.let {
        Text(it, color = if (state.mutationFailed) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary)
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
