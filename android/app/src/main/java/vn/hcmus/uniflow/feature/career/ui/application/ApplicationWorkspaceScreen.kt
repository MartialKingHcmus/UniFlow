package vn.hcmus.uniflow.feature.career.ui.application

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import vn.hcmus.uniflow.feature.career.domain.model.ApplicationRecord
import vn.hcmus.uniflow.feature.career.domain.model.ApplicationStage
import vn.hcmus.uniflow.feature.career.domain.model.ApplicationStatus
import vn.hcmus.uniflow.feature.career.domain.model.CriterionStatus
import vn.hcmus.uniflow.feature.career.domain.model.EligibilityStatus
import vn.hcmus.uniflow.feature.career.ui.component.CareerEmptyView
import vn.hcmus.uniflow.feature.career.ui.component.CareerErrorView
import vn.hcmus.uniflow.feature.career.ui.component.CareerInfoBanner
import vn.hcmus.uniflow.feature.career.ui.component.CareerLoadingView
import vn.hcmus.uniflow.feature.career.ui.component.CareerTagChip

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ApplicationWorkspaceScreen(
    viewModel: ApplicationWorkspaceViewModel,
    onOpenOpportunityHub: () -> Unit,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsState()
    var checklistTarget by remember { mutableStateOf<ApplicationRecord?>(null) }
    var scheduleTarget by remember { mutableStateOf<ApplicationRecord?>(null) }
    var docTarget by remember { mutableStateOf<ApplicationRecord?>(null) }

    val interviewFormatter = remember {
        SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.ROOT).apply {
            timeZone = TimeZone.getTimeZone("Asia/Ho_Chi_Minh")
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        when (val current = state) {
            ApplicationWorkspaceUiState.Loading -> CareerLoadingView("Đang tải hồ sơ ứng tuyển...")
            ApplicationWorkspaceUiState.Empty -> CareerEmptyView(
                title = "Chưa có hồ sơ chuẩn bị nào",
                description = "Chọn một cơ hội ở màn 5.3 và bấm 'Chuẩn bị hồ sơ' để kiểm tra điều kiện (F5.12), checklist giấy tờ và trạng thái nộp đơn.",
                actionLabel = "Mở Cổng cơ hội (5.3)",
                onAction = onOpenOpportunityHub
            )
            is ApplicationWorkspaceUiState.Error -> CareerErrorView(
                message = current.message,
                onRetry = { viewModel.load() }
            )
            is ApplicationWorkspaceUiState.Success -> {
                Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                    Text(
                        text = "Đối chiếu & Hồ sơ ứng tuyển (5.4)",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        item {
                            FilterChip(
                                selected = current.selectedStatusFilter == null,
                                onClick = { viewModel.selectStatusFilter(null) },
                                label = { Text("Tất cả (${current.allCount})") }
                            )
                        }
                        items(ApplicationStatus.entries) { status ->
                            FilterChip(
                                selected = current.selectedStatusFilter == status,
                                onClick = { viewModel.selectStatusFilter(status) },
                                label = { Text(status.name) }
                            )
                        }
                    }
                }

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        ElevatedCard(modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "Cho phép đối chiếu hồ sơ học vụ TV4 (GPA, ĐRL, Tín chỉ)",
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Switch(
                                        checked = current.academicConsent,
                                        onCheckedChange = { viewModel.toggleAcademicConsent() }
                                    )
                                }
                                Text(
                                    text = "CCCD/thẻ sinh viên chỉ giữ cục bộ, không tải mặc định lên server.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    current.feedbackMessage?.let { msg ->
                        item {
                            CareerInfoBanner(title = "Thông báo", message = msg)
                        }
                    }

                    items(current.items, key = { it.id }) { app ->
                        val doneCount = app.checklist.count { it.completed }
                        val eligibility = current.eligibilityByAppId[app.id]

                        ElevatedCard(modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    CareerTagChip(app.status.name)
                                    if (app.stage != ApplicationStage.NONE) {
                                        CareerTagChip(app.stage.name, isWarning = true)
                                    }
                                    eligibility?.let { ev ->
                                        CareerTagChip(
                                            text = "ĐK: ${ev.overallStatus.name}",
                                            isWarning = ev.overallStatus != EligibilityStatus.ELIGIBLE
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = app.opportunityTitle,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Hạn nộp: ${app.deadlineDate ?: "Chưa đặt"} · Checklist: $doneCount/${app.checklist.size}",
                                    style = MaterialTheme.typography.bodySmall
                                )
                                app.interviewAtEpochMs?.let { ts ->
                                    Text(
                                        text = "Phỏng vấn: ${interviewFormatter.format(Date(ts))}",
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                }
                                if (app.interviewNotes.isNotBlank()) {
                                    Text(
                                        text = "Ghi chú: ${app.interviewNotes}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }

                                eligibility?.let { ev ->
                                    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                                    Text(
                                        text = "Đối chiếu điều kiện (F5.12): ${ev.summaryNote}",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    ev.criteria.forEach { c ->
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = "${c.criterionName} (${c.requiredText})",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    fontWeight = FontWeight.Medium
                                                )
                                                Text(
                                                    text = "Hiện có: ${c.actualText}",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            CareerTagChip(
                                                text = c.status.name,
                                                isWarning = c.status != CriterionStatus.MET
                                            )
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.height(8.dp))
                                Text("Trạng thái chính (Schema):", style = MaterialTheme.typography.labelSmall)
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    ApplicationStatus.entries.forEach { st ->
                                        FilterChip(
                                            selected = app.status == st,
                                            onClick = { viewModel.changeStatus(app, st) },
                                            label = { Text(st.name) }
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(6.dp))
                                Text("Giai đoạn chi tiết (F5.14):", style = MaterialTheme.typography.labelSmall)
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    ApplicationStage.entries.forEach { stage ->
                                        FilterChip(
                                            selected = app.stage == stage,
                                            onClick = { viewModel.changeStage(app, stage) },
                                            label = { Text(stage.name) }
                                        )
                                    }
                                }

                                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                                Text("Checklist giấy tờ:", style = MaterialTheme.typography.labelMedium)
                                app.checklist.forEach { item ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Checkbox(
                                                checked = item.completed,
                                                onCheckedChange = { viewModel.toggleChecklistItem(app, item.id) }
                                            )
                                            Text(
                                                text = item.label,
                                                style = MaterialTheme.typography.bodySmall
                                            )
                                        }
                                        TextButton(onClick = { viewModel.removeChecklistItem(app, item.id) }) {
                                            Text("Xóa")
                                        }
                                    }
                                }

                                if (app.linkedDocumentIds.isNotEmpty()) {
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = "Tài liệu gắn (TV2): " + app.linkedDocumentIds.joinToString(", ") { id ->
                                            val ref = current.resolvedDocuments[id]
                                            if (ref != null) "$id (${ref.scope.name})" else id
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "Đồng bộ hạn/PV sang Lịch TV1",
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                    Switch(
                                        checked = app.syncToCalendar,
                                        onCheckedChange = { viewModel.toggleSyncToCalendar(app) }
                                    )
                                }

                                Spacer(modifier = Modifier.height(6.dp))
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    OutlinedButton(onClick = { checklistTarget = app }) {
                                        Text("+ Checklist")
                                    }
                                    OutlinedButton(onClick = { scheduleTarget = app }) {
                                        Text("Đặt lịch/Ghi chú")
                                    }
                                    OutlinedButton(onClick = { docTarget = app }) {
                                        Text("Gắn file TV2")
                                    }
                                    TextButton(onClick = { viewModel.deleteApplication(app.id) }) {
                                        Text("Xóa hồ sơ")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    checklistTarget?.let { target ->
        AddChecklistDialog(
            onDismiss = { checklistTarget = null },
            onSave = { label, sensitive ->
                viewModel.addChecklistItem(target, label, sensitive)
                checklistTarget = null
            }
        )
    }

    scheduleTarget?.let { target ->
        EditScheduleDialog(
            initialDeadline = target.deadlineDate.orEmpty(),
            initialInterview = target.interviewAtEpochMs?.let { interviewFormatter.format(Date(it)) }.orEmpty(),
            initialNotes = target.interviewNotes,
            onDismiss = { scheduleTarget = null },
            onSave = { deadline, interview, notes ->
                viewModel.updateScheduleAndNotes(target, deadline, interview, notes)
                scheduleTarget = null
            }
        )
    }

    docTarget?.let { target ->
        AttachDocumentDialog(
            onDismiss = { docTarget = null },
            onSave = { docId ->
                viewModel.attachDocumentId(target, docId)
                docTarget = null
            }
        )
    }
}

@Composable
private fun AddChecklistDialog(
    onDismiss: () -> Unit,
    onSave: (String, Boolean) -> Unit
) {
    var label by remember { mutableStateOf("") }
    var isSensitive by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Thêm mục checklist") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = label, onValueChange = { label = it }, label = { Text("Tên giấy tờ / việc cần làm *") })
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = isSensitive, onCheckedChange = { isSensitive = it })
                    Text("Giấy tờ định danh nhạy cảm (giữ cục bộ)", style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = { Button(onClick = { onSave(label, isSensitive) }) { Text("Thêm") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Hủy") } }
    )
}

@Composable
private fun EditScheduleDialog(
    initialDeadline: String,
    initialInterview: String,
    initialNotes: String,
    onDismiss: () -> Unit,
    onSave: (String, String, String) -> Unit
) {
    var deadline by remember(initialDeadline) { mutableStateOf(initialDeadline) }
    var interview by remember(initialInterview) { mutableStateOf(initialInterview) }
    var notes by remember(initialNotes) { mutableStateOf(initialNotes) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Cập nhật lịch & ghi chú") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = deadline, onValueChange = { deadline = it }, label = { Text("Hạn nộp (YYYY-MM-DD)") })
                OutlinedTextField(value = interview, onValueChange = { interview = it }, label = { Text("Lịch PV (YYYY-MM-DD HH:mm)") })
                OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("Ghi chú chuẩn bị") })
            }
        },
        confirmButton = { Button(onClick = { onSave(deadline, interview, notes) }) { Text("Lưu") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Hủy") } }
    )
}

@Composable
private fun AttachDocumentDialog(
    onDismiss: () -> Unit,
    onSave: (String) -> Unit
) {
    var docId by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Gắn tài liệu từ TV2 (FileRepository)") },
        text = {
            OutlinedTextField(
                value = docId,
                onValueChange = { docId = it },
                label = { Text("Mã tài liệu (vd: doc_cv_dat, doc_transcript)") }
            )
        },
        confirmButton = { Button(onClick = { onSave(docId) }) { Text("Gắn") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Hủy") } }
    )
}
