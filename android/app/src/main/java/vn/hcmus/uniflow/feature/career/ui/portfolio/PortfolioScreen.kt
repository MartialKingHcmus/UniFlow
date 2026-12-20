package vn.hcmus.uniflow.feature.career.ui.portfolio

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
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import vn.hcmus.uniflow.feature.career.domain.model.AchievementType
import vn.hcmus.uniflow.feature.career.ui.component.CareerEmptyView
import vn.hcmus.uniflow.feature.career.ui.component.CareerErrorView
import vn.hcmus.uniflow.feature.career.ui.component.CareerInfoBanner
import vn.hcmus.uniflow.feature.career.ui.component.CareerLoadingView
import vn.hcmus.uniflow.feature.career.ui.component.CareerTagChip

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PortfolioScreen(
    viewModel: PortfolioViewModel,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsState()
    val selectedTab by viewModel.selectedTab.collectAsState()
    val uriHandler = LocalUriHandler.current

    var showAddProjectDialog by remember { mutableStateOf(false) }
    var showAddCertDialog by remember { mutableStateOf(false) }

    AppRefresh(state is PortfolioUiState.Loading, viewModel::load, modifier) {
        Column(modifier = Modifier.fillMaxSize()) {
            LazyRow(
                contentPadding = PaddingValues(horizontal = AppSpacing.content, vertical = AppSpacing.small),
                horizontalArrangement = Arrangement.spacedBy(AppSpacing.small)
            ) {
                items(PortfolioTab.entries) { tab ->
                    AppTabItem(tab.label, selectedTab == tab, { viewModel.selectTab(tab) })
                }
            }

            when (val current = state) {
                PortfolioUiState.Loading -> CareerLoadingView("Đang tải Portfolio & Thành tích...")
                PortfolioUiState.Empty -> CareerEmptyView(
                    title = "Chưa có dự án hay chứng chỉ",
                    description = "Thêm dự án cá nhân, nhập từ dự án nhóm TV3 hoặc lưu các chứng chỉ & giải thưởng của bạn.",
                    actionLabel = "+ Thêm dự án",
                    onAction = { showAddProjectDialog = true },
                    secondaryActionLabel = "+ Thêm chứng chỉ",
                    onSecondaryAction = { showAddCertDialog = true }
                )
                is PortfolioUiState.Error -> CareerErrorView(
                    message = current.message,
                    onRetry = { viewModel.load() }
                )
                is PortfolioUiState.Success -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(AppSpacing.content),
                        verticalArrangement = Arrangement.spacedBy(AppSpacing.medium)
                    ) {
                        current.feedbackMessage?.let { msg ->
                            item { CareerInfoBanner(title = "Thông báo", message = msg) }
                        }

                        when (selectedTab) {
                            PortfolioTab.PROJECTS -> {
                                item {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(AppSpacing.small)
                                    ) {
                                        Text(
                                            text = "Dự án Portfolio (F5.15)",
                                            modifier = Modifier.weight(1f),
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Button(onClick = { showAddProjectDialog = true }) {
                                            Text("+ Thêm dự án")
                                        }
                                    }
                                }

                                if (current.availableTeamProjects.isNotEmpty()) {
                                    item {
                                        AppCard(modifier = Modifier.fillMaxWidth()) {
                                            Column(modifier = Modifier.padding(12.dp)) {
                                                Text(
                                                    text = "Dự án nhóm từ TV3 (ProjectSummaryRepository)",
                                                    style = MaterialTheme.typography.labelLarge,
                                                    fontWeight = FontWeight.SemiBold,
                                                    maxLines = 2,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Spacer(modifier = Modifier.height(6.dp))
                                                current.availableTeamProjects.forEach { proj ->
                                                    Row(
                                                        modifier = Modifier.fillMaxWidth(),
                                                        horizontalArrangement = Arrangement.SpaceBetween,
                                                        verticalAlignment = Alignment.CenterVertically
                                                    ) {
                                                        Text(
                                                            text = proj.title,
                                                            style = MaterialTheme.typography.bodySmall,
                                                            modifier = Modifier.weight(1f)
                                                        )
                                                        OutlinedButton(onClick = { viewModel.importProjectFromTv3(proj) }) {
                                                            Text("Đưa vào")
                                                        }
                                                    }
                                                    Spacer(modifier = Modifier.height(4.dp))
                                                }
                                            }
                                        }
                                    }
                                }

                                if (current.portfolioItems.isEmpty()) {
                                    item {
                                        CareerInfoBanner(
                                            title = "Chưa có mục Portfolio nào",
                                            message = "Bấm + Thêm dự án hoặc đưa dự án nhóm từ TV3 vào showcase cá nhân."
                                        )
                                    }
                                } else {
                                    items(current.portfolioItems, key = { it.id }) { item ->
                                        AppCard(modifier = Modifier.fillMaxWidth()) {
                                            Column(modifier = Modifier.padding(14.dp)) {
                                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                    CareerTagChip(if (item.isPublic) "Công khai" else "Riêng tư")
                                                    if (item.linkedProjectId != null) {
                                                        CareerTagChip("Liên kết TV3")
                                                    }
                                                }
                                                Spacer(modifier = Modifier.height(6.dp))
                                                Text(
                                                    text = item.title,
                                                    style = MaterialTheme.typography.titleSmall,
                                                    fontWeight = FontWeight.Bold
                                                )
                                                Text(
                                                    text = "Vai trò: ${item.role}",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                                Spacer(modifier = Modifier.height(4.dp))
                                                Text(text = item.summary, style = MaterialTheme.typography.bodySmall)
                                                if (item.skillTags.isNotEmpty()) {
                                                    Spacer(modifier = Modifier.height(6.dp))
                                                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                        item.skillTags.forEach { CareerTagChip(it) }
                                                    }
                                                }
                                                item.evidenceDocumentId?.let { docId ->
                                                    val doc = current.resolvedDocuments[docId]
                                                    Text(
                                                        text = if (doc != null) "Minh chứng TV2: ${doc.documentId}" else "Mã minh chứng: $docId",
                                                        style = MaterialTheme.typography.bodySmall
                                                    )
                                                }
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.SpaceBetween
                                                ) {
                                                    Text("Cho phép công khai", style = MaterialTheme.typography.bodySmall)
                                                    Switch(
                                                        checked = item.isPublic,
                                                        onCheckedChange = { viewModel.togglePortfolioVisibility(item) }
                                                    )
                                                }
                                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                    item.githubUrl?.let { url ->
                                                        TextButton(onClick = { runCatching { uriHandler.openUri(url) } }) {
                                                            Text("Mở GitHub")
                                                        }
                                                    }
                                                    TextButton(onClick = { viewModel.deletePortfolioItem(item.id) }) {
                                                        Text("Xóa")
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            PortfolioTab.CERTIFICATES -> {
                                item {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = "Chứng chỉ & Thành tích (F5.16)",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Button(onClick = { showAddCertDialog = true }) {
                                            Text("+ Thêm mới")
                                        }
                                    }
                                }
                                if (current.certificates.isEmpty()) {
                                    item {
                                        CareerInfoBanner(
                                            title = "Chưa có chứng chỉ / giải thưởng",
                                            message = "Lưu chứng chỉ ngoại ngữ, giải thưởng cuộc thi hoặc minh chứng hoạt động sinh viên."
                                        )
                                    }
                                } else {
                                    items(current.certificates, key = { it.id }) { cert ->
                                        AppCard(modifier = Modifier.fillMaxWidth()) {
                                            Column(modifier = Modifier.padding(14.dp)) {
                                                CareerTagChip(cert.type.name)
                                                Spacer(modifier = Modifier.height(6.dp))
                                                Text(
                                                    text = cert.title,
                                                    style = MaterialTheme.typography.titleSmall,
                                                    fontWeight = FontWeight.Bold
                                                )
                                                Text(
                                                    text = "Đơn vị cấp: ${cert.issuer}",
                                                    style = MaterialTheme.typography.bodySmall
                                                )
                                                Text(
                                                    text = "Ngày cấp: ${cert.issuedDate}" +
                                                        (cert.expiresDate?.let { " · Hết hạn: $it" } ?: ""),
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                    cert.credentialUrl?.let { url ->
                                                        TextButton(onClick = { runCatching { uriHandler.openUri(url) } }) {
                                                            Text("Xác thực")
                                                        }
                                                    }
                                                    TextButton(onClick = { viewModel.deleteCertificate(cert.id) }) {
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

    if (showAddProjectDialog) {
        AddPortfolioProjectDialog(
            onDismiss = { showAddProjectDialog = false },
            onSave = { title, role, summary, github, docId, tags ->
                viewModel.addPortfolioItem(title, role, summary, github, docId, tags, isPublic = false)
                showAddProjectDialog = false
            }
        )
    }

    if (showAddCertDialog) {
        AddCertificateDialog(
            onDismiss = { showAddCertDialog = false },
            onSave = { title, issuer, type, issued, expires, url, docId ->
                viewModel.addCertificate(title, issuer, type, issued, expires, url, docId)
                showAddCertDialog = false
            }
        )
    }
}

@Composable
private fun AddPortfolioProjectDialog(
    onDismiss: () -> Unit,
    onSave: (String, String, String, String?, String?, String) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var role by remember { mutableStateOf("") }
    var summary by remember { mutableStateOf("") }
    var github by remember { mutableStateOf("") }
    var docId by remember { mutableStateOf("") }
    var tags by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Thêm dự án Portfolio") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Tên dự án *") })
                OutlinedTextField(value = role, onValueChange = { role = it }, label = { Text("Vai trò") })
                OutlinedTextField(value = summary, onValueChange = { summary = it }, label = { Text("Mô tả kết quả") })
                OutlinedTextField(value = github, onValueChange = { github = it }, label = { Text("Link GitHub (tùy chọn)") })
                OutlinedTextField(value = docId, onValueChange = { docId = it }, label = { Text("Mã tài liệu TV2 (tùy chọn)") })
                OutlinedTextField(value = tags, onValueChange = { tags = it }, label = { Text("Kỹ năng sử dụng (dấu phẩy)") })
            }
        },
        confirmButton = { Button(onClick = { onSave(title, role, summary, github, docId, tags) }) { Text("Lưu (Riêng tư)") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Hủy") } }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AddCertificateDialog(
    onDismiss: () -> Unit,
    onSave: (String, String, AchievementType, String, String?, String?, String?) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var issuer by remember { mutableStateOf("") }
    var type by remember { mutableStateOf(AchievementType.CERTIFICATE) }
    var issuedDate by remember { mutableStateOf("") }
    var expiresDate by remember { mutableStateOf("") }
    var credentialUrl by remember { mutableStateOf("") }
    var docId by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Thêm chứng chỉ / thành tích") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Tên chứng chỉ / giải thưởng *") })
                OutlinedTextField(value = issuer, onValueChange = { issuer = it }, label = { Text("Đơn vị cấp *") })
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    AchievementType.entries.forEach { t ->
                        CompactFilterChip(selected = type == t, onClick = { type = t }, label = { Text(t.name) })
                    }
                }
                OutlinedTextField(value = issuedDate, onValueChange = { issuedDate = it }, label = { Text("Ngày cấp * (YYYY-MM-DD)") })
                OutlinedTextField(value = expiresDate, onValueChange = { expiresDate = it }, label = { Text("Hết hạn (YYYY-MM-DD, tùy chọn)") })
                OutlinedTextField(value = credentialUrl, onValueChange = { credentialUrl = it }, label = { Text("Link xác thực (tùy chọn)") })
                OutlinedTextField(value = docId, onValueChange = { docId = it }, label = { Text("Mã tài liệu TV2 (tùy chọn)") })
            }
        },
        confirmButton = { Button(onClick = { onSave(title, issuer, type, issuedDate, expiresDate, credentialUrl, docId) }) { Text("Lưu") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Hủy") } }
    )
}
