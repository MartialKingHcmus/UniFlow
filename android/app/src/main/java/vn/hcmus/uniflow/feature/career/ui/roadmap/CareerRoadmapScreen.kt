package vn.hcmus.uniflow.feature.career.ui.roadmap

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
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LinearProgressIndicator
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
import vn.hcmus.uniflow.feature.career.domain.model.AcademicStage
import vn.hcmus.uniflow.feature.career.domain.model.RoadmapItem
import vn.hcmus.uniflow.feature.career.ui.component.CareerErrorView
import vn.hcmus.uniflow.feature.career.ui.component.CareerInfoBanner
import vn.hcmus.uniflow.feature.career.ui.component.CareerLoadingView
import vn.hcmus.uniflow.feature.career.ui.component.CareerTagChip

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CareerRoadmapScreen(
    viewModel: CareerRoadmapViewModel,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsState()
    var showAddItemDialog by remember { mutableStateOf(false) }

    val dateFormatter = remember {
        SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.ROOT).apply {
            timeZone = TimeZone.getTimeZone("Asia/Ho_Chi_Minh")
        }
    }

    when (val current = state) {
        CareerRoadmapUiState.Loading -> CareerLoadingView("Đang tải lộ trình nghề nghiệp...")
        is CareerRoadmapUiState.Error -> CareerErrorView(
            message = current.message,
            onRetry = { viewModel.load() }
        )
        is CareerRoadmapUiState.Empty -> {
            LazyColumn(
                modifier = modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "5.2. Lộ trình nghề nghiệp (P1)",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Button(onClick = { showAddItemDialog = true }) {
                            Text("+ Tự tạo bước")
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    CareerInfoBanner(
                        title = "Chọn lộ trình mẫu (F5.06)",
                        message = "Chọn một roadmap mẫu bên dưới hoặc tự thêm mục tiêu kỹ năng cá nhân (không phụ thuộc AI)."
                    )
                }

                current.feedbackMessage?.let { msg ->
                    item { CareerInfoBanner(title = "Thông báo", message = msg) }
                }

                items(current.templates, key = { it.id }) { tpl ->
                    ElevatedCard(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            CareerTagChip(tpl.targetRoleTitle)
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = tpl.title,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "${tpl.items.size} cột mốc theo giai đoạn năm học",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Button(onClick = { viewModel.applyTemplate(tpl) }) {
                                Text("Sử dụng lộ trình này")
                            }
                        }
                    }
                }
            }
        }
        is CareerRoadmapUiState.Success -> {
            val roadmap = current.roadmap
            val itemsById = roadmap.items.associateBy { it.id }

            LazyColumn(
                modifier = modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = roadmap.title,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Mục tiêu: ${roadmap.targetRoleTitle} · Tiến độ ${roadmap.progressPercent}%",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Button(onClick = { showAddItemDialog = true }) {
                            Text("+ Thêm bước")
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    LinearProgressIndicator(
                        progress = { roadmap.progressPercent / 100f },
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                current.feedbackMessage?.let { msg ->
                    item { CareerInfoBanner(title = "Thông báo", message = msg) }
                }

                items(roadmap.items, key = { it.id }) { item ->
                    val prereqTitle = item.prerequisiteItemId?.let { itemsById[it]?.title }
                    ElevatedCard(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                CareerTagChip(item.stage.label)
                                item.deadlineDate?.let { CareerTagChip("Hạn: $it") }
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = item.completed,
                                    onCheckedChange = { viewModel.toggleItemCompleted(item.id) }
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = item.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    if (prereqTitle != null) {
                                        Text(
                                            text = "Tiên quyết: $prereqTitle",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Đồng bộ hạn sang Lịch TV1", style = MaterialTheme.typography.bodySmall)
                                Switch(
                                    checked = item.syncToCalendar,
                                    onCheckedChange = { viewModel.toggleItemCalendarSync(item.id) }
                                )
                            }

                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(onClick = { viewModel.moveItem(item.id, -1) }) {
                                    Text("Lên")
                                }
                                OutlinedButton(onClick = { viewModel.moveItem(item.id, 1) }) {
                                    Text("Xuống")
                                }
                                TextButton(onClick = { viewModel.deleteItem(item.id) }) {
                                    Text("Xóa")
                                }
                            }
                        }
                    }
                }

                item {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Sự kiện đang đồng bộ sang Lịch TV1 (${current.syncedEvents.size})",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                if (current.syncedEvents.isEmpty()) {
                    item {
                        CareerInfoBanner(
                            title = "Chưa có sự kiện đồng bộ TV1",
                            message = "Bật công tắc đồng bộ trên mục có hạn YYYY-MM-DD ở màn 5.2 hoặc 5.4."
                        )
                    }
                } else {
                    items(current.syncedEvents, key = { "${it.sourceType}_${it.sourceId}" }) { ev ->
                        ElevatedCard(modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                CareerTagChip(ev.sourceType)
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "Mã: ${ev.sourceId} · ${dateFormatter.format(Date(ev.atEpochMs))}",
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        }
                    }
                }

                item {
                    TextButton(onClick = viewModel::deleteRoadmap) {
                        Text("Đặt lại / Chọn lộ trình mẫu khác")
                    }
                }
            }
        }
    }

    if (showAddItemDialog) {
        val existingItems: List<RoadmapItem> = (state as? CareerRoadmapUiState.Success)?.roadmap?.items.orEmpty()
        AddRoadmapItemDialog(
            existingItems = existingItems,
            onDismiss = { showAddItemDialog = false },
            onSave = { title, stage, prereqId, deadline, sync ->
                viewModel.addItem(title, stage, prereqId, deadline, sync)
                showAddItemDialog = false
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AddRoadmapItemDialog(
    existingItems: List<RoadmapItem>,
    onDismiss: () -> Unit,
    onSave: (String, AcademicStage, String?, String?, Boolean) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var stage by remember { mutableStateOf(AcademicStage.YEAR_3) }
    var selectedPrereqId by remember { mutableStateOf<String?>(null) }
    var deadlineDate by remember { mutableStateOf("") }
    var syncToCalendar by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Thêm bước lộ trình (F5.07)") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Tên kỹ năng / cột mốc *") })
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    AcademicStage.entries.forEach { st ->
                        FilterChip(selected = stage == st, onClick = { stage = st }, label = { Text(st.label) })
                    }
                }
                if (existingItems.isNotEmpty()) {
                    Text("Bước tiên quyết (tùy chọn):", style = MaterialTheme.typography.labelSmall)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        existingItems.take(4).forEach { item ->
                            FilterChip(
                                selected = selectedPrereqId == item.id,
                                onClick = {
                                    selectedPrereqId = if (selectedPrereqId == item.id) null else item.id
                                },
                                label = { Text(item.title.take(22)) }
                            )
                        }
                    }
                }
                OutlinedTextField(value = deadlineDate, onValueChange = { deadlineDate = it }, label = { Text("Hạn (YYYY-MM-DD, tùy chọn)") })
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = syncToCalendar, onCheckedChange = { syncToCalendar = it })
                    Text("Đồng bộ hạn sang Lịch TV1", style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            Button(onClick = { onSave(title, stage, selectedPrereqId, deadlineDate, syncToCalendar) }) {
                Text("Lưu")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Hủy") } }
    )
}
