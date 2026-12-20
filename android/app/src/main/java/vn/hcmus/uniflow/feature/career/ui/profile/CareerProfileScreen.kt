package vn.hcmus.uniflow.feature.career.ui.profile

import vn.hcmus.uniflow.core.designsystem.AppRefresh
import vn.hcmus.uniflow.core.designsystem.CompactFilterChip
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
import vn.hcmus.uniflow.core.designsystem.AppCard
import vn.hcmus.uniflow.core.designsystem.AppSpacing
import vn.hcmus.uniflow.core.designsystem.AppTabItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import vn.hcmus.uniflow.feature.career.domain.model.GoalStatus
import vn.hcmus.uniflow.feature.career.domain.model.SkillCategory
import vn.hcmus.uniflow.feature.career.domain.model.SkillProficiency
import vn.hcmus.uniflow.feature.career.ui.component.CareerEmptyView
import vn.hcmus.uniflow.feature.career.ui.component.CareerErrorView
import vn.hcmus.uniflow.feature.career.ui.component.CareerInfoBanner
import vn.hcmus.uniflow.feature.career.ui.component.CareerLoadingView
import vn.hcmus.uniflow.feature.career.ui.component.CareerTagChip

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CareerProfileScreen(
    viewModel: CareerProfileViewModel,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsState()
    val selectedTab by viewModel.selectedTab.collectAsState()
    val uriHandler = LocalUriHandler.current

    var showAddPositionDialog by remember { mutableStateOf(false) }
    var showAddGoalDialog by remember { mutableStateOf(false) }
    var prefilledGoalTitle by remember { mutableStateOf("") }
    var prefilledPositionId by remember { mutableStateOf<String?>(null) }
    var showAddSkillDialog by remember { mutableStateOf(false) }
    var showAddJdDialog by remember { mutableStateOf(false) }

    AppRefresh(state is CareerProfileUiState.Loading, viewModel::load, modifier) {
        Column(modifier = Modifier.fillMaxSize()) {
            LazyRow(
                contentPadding = PaddingValues(horizontal = AppSpacing.content, vertical = AppSpacing.small),
                horizontalArrangement = Arrangement.spacedBy(AppSpacing.small)
            ) {
                items(ProfileSectionTab.entries) { tab ->
                    AppTabItem(tab.label, selectedTab == tab, { viewModel.selectTab(tab) })
                }
            }

            when (val current = state) {
                CareerProfileUiState.Loading -> CareerLoadingView("Đang tải hồ sơ nghề nghiệp...")
                CareerProfileUiState.Empty -> CareerEmptyView(
                    title = "Chưa có dữ liệu nghề nghiệp",
                    description = "Hãy thêm vị trí nghề nghiệp, mục tiêu hoặc kỹ năng cá nhân để bắt đầu.",
                    actionLabel = "Thêm mục tiêu đầu tiên",
                    onAction = { showAddGoalDialog = true }
                )
                is CareerProfileUiState.Error -> CareerErrorView(
                    message = current.message,
                    onRetry = { viewModel.load() }
                )
                is CareerProfileUiState.Success -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(AppSpacing.content),
                        verticalArrangement = Arrangement.spacedBy(AppSpacing.medium)
                    ) {
                        current.feedbackMessage?.let { msg ->
                            item {
                                CareerInfoBanner(
                                    title = "Thông báo",
                                    message = msg
                                )
                            }
                        }

                        when (selectedTab) {
                            ProfileSectionTab.POSITIONS -> {
                                item {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(AppSpacing.small)
                                    ) {
                                        Text(
                                            text = "Danh mục nghề nghiệp (F5.01)",
                                            modifier = Modifier.weight(1f),
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Button(onClick = { showAddPositionDialog = true }) {
                                            Text("+ Thêm vị trí")
                                        }
                                    }
                                }
                                items(current.positions, key = { it.id }) { pos ->
                                    AppCard(modifier = Modifier.fillMaxWidth()) {
                                        Column(modifier = Modifier.padding(14.dp)) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                CareerTagChip(pos.category)
                                                if (pos.isCustom) {
                                                    CareerTagChip("Tự thêm", isWarning = true)
                                                }
                                            }
                                            Spacer(modifier = Modifier.height(6.dp))
                                            Text(
                                                text = pos.title,
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Spacer(modifier = Modifier.height(4.dp))
                                            Text(
                                                text = pos.summary,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            if (pos.suggestedSkills.isNotEmpty()) {
                                                Spacer(modifier = Modifier.height(8.dp))
                                                FlowRow(
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                                ) {
                                                    pos.suggestedSkills.forEach { skill ->
                                                        CareerTagChip(skill)
                                                    }
                                                }
                                            }
                                            Spacer(modifier = Modifier.height(10.dp))
                                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                OutlinedButton(onClick = {
                                                    prefilledGoalTitle = pos.title
                                                    prefilledPositionId = pos.id
                                                    showAddGoalDialog = true
                                                }) {
                                                    Text("Đặt làm mục tiêu")
                                                }
                                                pos.resourceUrl?.let { url ->
                                                    TextButton(onClick = { runCatching { uriHandler.openUri(url) } }) {
                                                        Text("Tham khảo")
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            ProfileSectionTab.GOALS -> {
                                item {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = "Mục tiêu nghề nghiệp (F5.02)",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Button(onClick = {
                                            prefilledGoalTitle = ""
                                            prefilledPositionId = null
                                            showAddGoalDialog = true
                                        }) {
                                            Text("+ Tạo mục tiêu")
                                        }
                                    }
                                }
                                if (current.goals.isEmpty()) {
                                    item {
                                        CareerInfoBanner(
                                            title = "Chưa có mục tiêu",
                                            message = "Chọn từ danh mục vị trí ở F5.01 hoặc bấm + Tạo mục tiêu."
                                        )
                                    }
                                } else {
                                    items(current.goals, key = { it.id }) { goal ->
                                        AppCard(modifier = Modifier.fillMaxWidth()) {
                                            Column(modifier = Modifier.padding(14.dp)) {
                                                Text(
                                                    text = goal.targetTitle,
                                                    style = MaterialTheme.typography.titleSmall,
                                                    fontWeight = FontWeight.Bold
                                                )
                                                Spacer(modifier = Modifier.height(4.dp))
                                                Text(
                                                    text = "Hạn mục tiêu: ${goal.targetDate ?: "Chưa đặt"}",
                                                    style = MaterialTheme.typography.bodySmall
                                                )
                                                if (goal.notes.isNotBlank()) {
                                                    Text(
                                                        text = goal.notes,
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                                Spacer(modifier = Modifier.height(8.dp))
                                                FlowRow(
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                                ) {
                                                    GoalStatus.entries.forEach { status ->
                                                        CompactFilterChip(
                                                            selected = goal.status == status,
                                                            onClick = { viewModel.updateGoalStatus(goal, status) },
                                                            label = { Text(status.name) }
                                                        )
                                                    }
                                                }
                                                TextButton(onClick = { viewModel.deleteGoal(goal.id) }) {
                                                    Text("Xóa mục tiêu")
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            ProfileSectionTab.SKILLS -> {
                                item {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = "Hồ sơ kỹ năng (F5.03)",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Button(onClick = { showAddSkillDialog = true }) {
                                            Text("+ Thêm kỹ năng")
                                        }
                                    }
                                }
                                if (current.skills.isEmpty()) {
                                    item {
                                        CareerInfoBanner(
                                            title = "Chưa khai báo kỹ năng",
                                            message = "Tự khai báo kỹ năng, mức độ và gắn link/tài liệu minh chứng (không mặc định theo điểm môn học)."
                                        )
                                    }
                                } else {
                                    items(current.skills, key = { it.id }) { skill ->
                                        AppCard(modifier = Modifier.fillMaxWidth()) {
                                            Column(modifier = Modifier.padding(14.dp)) {
                                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                    CareerTagChip(skill.category.name)
                                                    CareerTagChip(skill.proficiency.name)
                                                }
                                                Spacer(modifier = Modifier.height(6.dp))
                                                Text(
                                                    text = skill.name,
                                                    style = MaterialTheme.typography.titleSmall,
                                                    fontWeight = FontWeight.Bold
                                                )
                                                skill.linkedDocumentId?.let { docId ->
                                                    val doc = current.resolvedDocuments[docId]
                                                    Text(
                                                        text = if (doc != null) {
                                                            "Tài liệu TV2: ${doc.documentId} (${doc.scope.name})"
                                                        } else {
                                                            "Mã tài liệu TV2: $docId"
                                                        },
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                    skill.evidenceUrl?.let { url ->
                                                        TextButton(onClick = { runCatching { uriHandler.openUri(url) } }) {
                                                            Text("Mở minh chứng")
                                                        }
                                                    }
                                                    TextButton(onClick = { viewModel.deleteSkill(skill.id) }) {
                                                        Text("Xóa")
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            ProfileSectionTab.JDS -> {
                                item {
                                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(
                                                text = "JD đã lưu (F5.04 – Thủ công)",
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                            Button(onClick = { showAddJdDialog = true }) {
                                                Text("+ Lưu JD")
                                            }
                                        }
                                        CareerInfoBanner(
                                            title = "Lưu ý lộ trình P1",
                                            message = "Đợt P0 hỗ trợ lưu JD và danh sách kỹ năng thủ công. Thuật toán đối chiếu Skill Gap tự động (F5.05) thuộc đợt P1 tiếp theo."
                                        )
                                    }
                                }
                                if (current.jobDescriptions.isEmpty()) {
                                    item {
                                        CareerInfoBanner(
                                            title = "Chưa có JD nào được lưu",
                                            message = "Bấm + Lưu JD để ghi lại mô tả công việc và các kỹ năng yêu cầu."
                                        )
                                    }
                                } else {
                                    items(current.jobDescriptions, key = { it.id }) { jd ->
                                        AppCard(modifier = Modifier.fillMaxWidth()) {
                                            Column(modifier = Modifier.padding(14.dp)) {
                                                Text(
                                                    text = "${jd.positionTitle} — ${jd.company}",
                                                    style = MaterialTheme.typography.titleSmall,
                                                    fontWeight = FontWeight.Bold
                                                )
                                                if (jd.rawContent.isNotBlank()) {
                                                    Spacer(modifier = Modifier.height(4.dp))
                                                    Text(
                                                        text = jd.rawContent,
                                                        style = MaterialTheme.typography.bodySmall,
                                                        maxLines = 3,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                                Spacer(modifier = Modifier.height(6.dp))
                                                Text("Yêu cầu:", style = MaterialTheme.typography.labelSmall)
                                                FlowRow(
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                                ) {
                                                    jd.requiredSkills.forEach { CareerTagChip(it) }
                                                }
                                                if (jd.preferredSkills.isNotEmpty()) {
                                                    Spacer(modifier = Modifier.height(4.dp))
                                                    Text("Ưu tiên:", style = MaterialTheme.typography.labelSmall)
                                                    FlowRow(
                                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                                    ) {
                                                        jd.preferredSkills.forEach { CareerTagChip(it, isWarning = true) }
                                                    }
                                                }
                                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                    jd.sourceUrl?.let { url ->
                                                        TextButton(onClick = { runCatching { uriHandler.openUri(url) } }) {
                                                            Text("Mở link JD")
                                                        }
                                                    }
                                                    TextButton(onClick = { viewModel.deleteJobDescription(jd.id) }) {
                                                        Text("Xóa")
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddPositionDialog) {
        AddCustomPositionDialog(
            onDismiss = { showAddPositionDialog = false },
            onSave = { title, category, summary, skills, url ->
                viewModel.addCustomPosition(title, category, summary, skills, url)
                showAddPositionDialog = false
            }
        )
    }

    if (showAddGoalDialog) {
        AddGoalDialog(
            initialTitle = prefilledGoalTitle,
            onDismiss = { showAddGoalDialog = false },
            onSave = { title, date, status, notes ->
                viewModel.addGoal(title, date, status, notes, prefilledPositionId)
                showAddGoalDialog = false
            }
        )
    }

    if (showAddSkillDialog) {
        AddSkillDialog(
            onDismiss = { showAddSkillDialog = false },
            onSave = { name, cat, prof, url, docId ->
                viewModel.addSkill(name, cat, prof, url, docId)
                showAddSkillDialog = false
            }
        )
    }

    if (showAddJdDialog) {
        AddJobDescriptionDialog(
            onDismiss = { showAddJdDialog = false },
            onSave = { company, position, url, content, reqSkills, prefSkills ->
                viewModel.addJobDescription(company, position, url, content, reqSkills, prefSkills)
                showAddJdDialog = false
            }
        )
    }
}

@Composable
private fun AddCustomPositionDialog(
    onDismiss: () -> Unit,
    onSave: (String, String, String, String, String) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("") }
    var summary by remember { mutableStateOf("") }
    var skills by remember { mutableStateOf("") }
    var url by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Thêm vị trí nghề nghiệp") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Tên vị trí *") })
                OutlinedTextField(value = category, onValueChange = { category = it }, label = { Text("Nhóm ngành") })
                OutlinedTextField(value = summary, onValueChange = { summary = it }, label = { Text("Mô tả ngắn") })
                OutlinedTextField(value = skills, onValueChange = { skills = it }, label = { Text("Kỹ năng gợi ý (cách nhau dấu phẩy)") })
                OutlinedTextField(value = url, onValueChange = { url = it }, label = { Text("Link tham khảo (tùy chọn)") })
            }
        },
        confirmButton = { Button(onClick = { onSave(title, category, summary, skills, url) }) { Text("Lưu") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Hủy") } }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AddGoalDialog(
    initialTitle: String,
    onDismiss: () -> Unit,
    onSave: (String, String?, GoalStatus, String) -> Unit
) {
    var title by remember(initialTitle) { mutableStateOf(initialTitle) }
    var targetDate by remember { mutableStateOf("") }
    var status by remember { mutableStateOf(GoalStatus.ACTIVE) }
    var notes by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Tạo mục tiêu nghề nghiệp") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Mục tiêu *") })
                OutlinedTextField(value = targetDate, onValueChange = { targetDate = it }, label = { Text("Hạn (YYYY-MM-DD, tùy chọn)") })
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    GoalStatus.entries.forEach { item ->
                        CompactFilterChip(selected = status == item, onClick = { status = item }, label = { Text(item.name) })
                    }
                }
                OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("Ghi chú") })
            }
        },
        confirmButton = { Button(onClick = { onSave(title, targetDate, status, notes) }) { Text("Lưu") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Hủy") } }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AddSkillDialog(
    onDismiss: () -> Unit,
    onSave: (String, SkillCategory, SkillProficiency, String?, String?) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var category by remember { mutableStateOf(SkillCategory.TECHNICAL) }
    var proficiency by remember { mutableStateOf(SkillProficiency.INTERMEDIATE) }
    var evidenceUrl by remember { mutableStateOf("") }
    var docId by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Thêm kỹ năng cá nhân") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Tên kỹ năng *") })
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    SkillCategory.entries.forEach { cat ->
                        CompactFilterChip(selected = category == cat, onClick = { category = cat }, label = { Text(cat.name) })
                    }
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    SkillProficiency.entries.forEach { prof ->
                        CompactFilterChip(selected = proficiency == prof, onClick = { proficiency = prof }, label = { Text(prof.name) })
                    }
                }
                OutlinedTextField(value = evidenceUrl, onValueChange = { evidenceUrl = it }, label = { Text("Link minh chứng (tùy chọn)") })
                OutlinedTextField(value = docId, onValueChange = { docId = it }, label = { Text("Mã tài liệu TV2 (vd: doc_cv_dat)") })
            }
        },
        confirmButton = { Button(onClick = { onSave(name, category, proficiency, evidenceUrl, docId) }) { Text("Lưu") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Hủy") } }
    )
}

@Composable
private fun AddJobDescriptionDialog(
    onDismiss: () -> Unit,
    onSave: (String, String, String?, String, String, String) -> Unit
) {
    var company by remember { mutableStateOf("") }
    var position by remember { mutableStateOf("") }
    var url by remember { mutableStateOf("") }
    var content by remember { mutableStateOf("") }
    var reqSkills by remember { mutableStateOf("") }
    var prefSkills by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Lưu JD tuyển dụng (Thủ công)") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = company, onValueChange = { company = it }, label = { Text("Công ty *") })
                OutlinedTextField(value = position, onValueChange = { position = it }, label = { Text("Vị trí *") })
                OutlinedTextField(value = url, onValueChange = { url = it }, label = { Text("Link JD (tùy chọn)") })
                OutlinedTextField(value = reqSkills, onValueChange = { reqSkills = it }, label = { Text("Kỹ năng bắt buộc * (dấu phẩy)") })
                OutlinedTextField(value = prefSkills, onValueChange = { prefSkills = it }, label = { Text("Kỹ năng ưu tiên (tùy chọn)") })
                OutlinedTextField(value = content, onValueChange = { content = it }, label = { Text("Nội dung JD") })
            }
        },
        confirmButton = { Button(onClick = { onSave(company, position, url, content, reqSkills, prefSkills) }) { Text("Lưu") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Hủy") } }
    )
}
