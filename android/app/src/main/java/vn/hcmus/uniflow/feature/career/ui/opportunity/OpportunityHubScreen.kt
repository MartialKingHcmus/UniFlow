package vn.hcmus.uniflow.feature.career.ui.opportunity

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
import androidx.compose.material3.Button
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilterChip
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
import vn.hcmus.uniflow.feature.career.domain.model.EligibilityStatus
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

    Column(modifier = modifier.fillMaxSize()) {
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
                        Text(
                            text = "Cổng cơ hội sinh viên (5.3)",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Button(onClick = { showImportDialog = true }) {
                            Text("+ Nhập cơ hội")
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = current.searchQuery,
                            onValueChange = viewModel::updateSearchQuery,
                            modifier = Modifier.weight(1f),
                            label = { Text("Tìm từ khóa...") },
                            singleLine = true
                        )
                        OutlinedTextField(
                            value = current.majorQuery,
                            onValueChange = viewModel::updateMajorQuery,
                            modifier = Modifier.weight(0.8f),
                            label = { Text("Ngành (vd: CNTT)") },
                            singleLine = true
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        item {
                            FilterChip(
                                selected = current.sortByNearestDeadline,
                                onClick = viewModel::toggleSortByNearestDeadline,
                                label = { Text("Hạn gần nhất (F5.11)") }
                            )
                        }
                        item {
                            FilterChip(
                                selected = current.academicConsent,
                                onClick = viewModel::toggleAcademicConsent,
                                label = { Text("Đối chiếu TV4") }
                            )
                        }
                        item {
                            FilterChip(
                                selected = current.hideKnownIneligible,
                                onClick = viewModel::toggleHideKnownIneligible,
                                label = { Text("Ẩn không đủ ĐK") }
                            )
                        }
                        item {
                            FilterChip(
                                selected = current.savedOnly,
                                onClick = viewModel::toggleSavedOnly,
                                label = { Text("Đã lưu (${current.savedIds.size})") }
                            )
                        }
                        items(listOf(1, 2, 3, 4)) { yr ->
                            FilterChip(
                                selected = current.selectedYearLevel == yr,
                                onClick = { viewModel.selectYearLevel(yr) },
                                label = { Text("Năm $yr") }
                            )
                        }
                        items(OpportunityCategory.entries) { cat ->
                            FilterChip(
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
                    val entries = current.recommendations.ifEmpty {
                        current.items.map {
                            vn.hcmus.uniflow.feature.career.domain.usecase.OpportunityRecommendationItem(
                                opportunity = it,
                                eligibility = vn.hcmus.uniflow.feature.career.domain.usecase.EligibilityEvaluation(
                                    EligibilityStatus.UNKNOWN,
                                    emptyList(),
                                    ""
                                ),
                                recommendationReasons = emptyList()
                            )
                        }
                    }

                    if (entries.isEmpty()) {
                        item {
                            CareerInfoBanner(
                                title = "Không có kết quả khớp bộ lọc",
                                message = "Thử thay đổi từ khóa hoặc xóa bộ lọc đang chọn."
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            OutlinedButton(onClick = viewModel::clearFilters) {
                                Text("Xóa bộ lọc")
                            }
                        }
                    } else {
                        items(entries, key = { it.opportunity.id }) { rec ->
                            val opp = rec.opportunity
                            val isSaved = opp.id in current.savedIds
                            ElevatedCard(modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        CareerTagChip(opp.category.name)
                                        CareerTagChip(
                                            text = rec.eligibility.overallStatus.name,
                                            isWarning = rec.eligibility.overallStatus != EligibilityStatus.ELIGIBLE
                                        )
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
                                    if (rec.recommendationReasons.isNotEmpty()) {
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Text(
                                            text = "Gợi ý: ${rec.recommendationReasons.joinToString(" · ")}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(10.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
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

    if (showImportDialog) {
        OpportunityImportDialog(
            onDismiss = { showImportDialog = false },
            onSubmit = { title, organizer, cat, url, summary, deadline, minGpa, minConduct, reqSkills, callback ->
                viewModel.importManualOpportunityWithConditions(
                    title = title,
                    organizer = organizer,
                    category = cat,
                    sourceUrl = url,
                    summary = summary,
                    deadlineDate = deadline,
                    minGpa = minGpa,
                    minConductScore = minConduct,
                    requiredSkillsRaw = reqSkills
                ) { res ->
                    callback(res)
                }
            }
        )
    }
}
