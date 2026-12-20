package vn.hcmus.uniflow.feature.career.ui.opportunity

import vn.hcmus.uniflow.core.designsystem.AppRefresh
import vn.hcmus.uniflow.core.designsystem.CompactFilterChip
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import vn.hcmus.uniflow.core.designsystem.frostedAppearance
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import vn.hcmus.uniflow.core.designsystem.AppCard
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
import androidx.compose.ui.unit.dp
import vn.hcmus.uniflow.feature.career.domain.model.Opportunity
import vn.hcmus.uniflow.feature.career.domain.model.OpportunityCategory
import vn.hcmus.uniflow.feature.career.domain.model.OpportunityVisibility
import vn.hcmus.uniflow.feature.career.ui.component.CareerEmptyView
import vn.hcmus.uniflow.feature.career.ui.component.CareerErrorView
import vn.hcmus.uniflow.feature.career.ui.component.CareerInfoBanner
import vn.hcmus.uniflow.feature.career.ui.component.CareerLoadingView
import vn.hcmus.uniflow.feature.career.ui.component.CareerTagChip

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OpportunityHubScreen(
    viewModel: OpportunityHubViewModel,
    onPrepareApplication: (Opportunity) -> Unit,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsState()
    val uriHandler = LocalUriHandler.current
    var showImportDialog by remember { mutableStateOf(false) }

    AppRefresh(state is OpportunityHubUiState.Loading, viewModel::load, modifier) {
        Column(modifier = Modifier.fillMaxSize()) {
            when (val current = state) {
                OpportunityHubUiState.Loading -> CareerLoadingView("Đang tải cổng cơ hội...")
                OpportunityHubUiState.Empty -> CareerEmptyView(
                    title = "Chưa có cơ hội nào",
                    description = "Nhập thủ công thông báo học bổng, cuộc thi hoặc thực tập từ trường/doanh nghiệp.",
                    actionLabel = "+ Nhập cơ hội",
                    onAction = { showImportDialog = true }
                )
                is OpportunityHubUiState.Error -> CareerErrorView(
                    message = current.message,
                    onRetry = { viewModel.load() }
                )
                is OpportunityHubUiState.Success -> {
                    Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            if (!frostedAppearance) Text(
                                text = "Cổng cơ hội sinh viên (5.3)",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Button(onClick = { showImportDialog = true }) {
                                Text("+ Nhập cơ hội")
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedTextField(
                            value = current.searchQuery,
                            onValueChange = viewModel::updateSearchQuery,
                            modifier = Modifier.fillMaxWidth(),
                            label = { Text("Tìm học bổng, cuộc thi, nguồn...") },
                            singleLine = true
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            item {
                                CompactFilterChip(
                                    selected = current.savedOnly,
                                    onClick = viewModel::toggleSavedOnly,
                                    label = { Text("Đã lưu (${current.savedIds.size})") }
                                )
                            }
                            items(OpportunityCategory.entries) { cat ->
                                CompactFilterChip(
                                    selected = current.selectedCategory == cat,
                                    onClick = { viewModel.selectCategory(cat) },
                                    label = { Text(cat.name) }
                                )
                            }
                        }
                    }

                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if (current.items.isEmpty()) {
                            item {
                                CareerInfoBanner(
                                    title = "Không có kết quả khớp bộ lọc",
                                    message = "Thử thay đổi từ khóa hoặc xóa bộ lọc danh mục."
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                OutlinedButton(onClick = viewModel::clearFilters) {
                                    Text("Xóa bộ lọc")
                                }
                            }
                        } else {
                            items(current.items, key = { it.id }) { opp ->
                                val isSaved = opp.id in current.savedIds
                                AppCard(modifier = Modifier.fillMaxWidth()) {
                                    Column(modifier = Modifier.padding(14.dp)) {
                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            CareerTagChip(opp.category.name)
                                            if (opp.isSampleFixture) {
                                                CareerTagChip("Mẫu thử", isWarning = true)
                                            }
                                            if (opp.visibility == OpportunityVisibility.PRIVATE) {
                                                CareerTagChip("Cá nhân")
                                            }
                                        }
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Text(
                                            text = opp.title,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = "Nguồn: ${opp.organizer}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            text = "Hạn nộp: ${opp.deadlineDate ?: "Chưa xác định"}",
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = FontWeight.Medium
                                        )
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = opp.summary,
                                            style = MaterialTheme.typography.bodySmall
                                        )
                                        Spacer(modifier = Modifier.height(10.dp))
                                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Button(onClick = { onPrepareApplication(opp) }) {
                                                Text("Chuẩn bị hồ sơ")
                                            }
                                            OutlinedButton(onClick = { viewModel.toggleBookmark(opp.id) }) {
                                                Text(if (isSaved) "Đã lưu" else "Lưu")
                                            }
                                            TextButton(onClick = { runCatching { uriHandler.openUri(opp.sourceUrl) } }) {
                                                Text("Mở nguồn")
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

    if (showImportDialog) {
        OpportunityImportDialog(
            onDismiss = { showImportDialog = false },
            onSubmit = { title, organizer, cat, url, summary, deadline, callback ->
                viewModel.importManualOpportunity(title, organizer, cat, url, summary, deadline) { res ->
                    callback(res)
                }
            }
        )
    }
}
