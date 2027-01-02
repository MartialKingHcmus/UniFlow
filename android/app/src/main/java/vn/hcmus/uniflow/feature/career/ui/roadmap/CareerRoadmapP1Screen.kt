package vn.hcmus.uniflow.feature.career.ui.roadmap

import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.catch
import androidx.compose.runtime.setValue
import vn.hcmus.uniflow.core.designsystem.AppRefresh
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import vn.hcmus.uniflow.core.designsystem.AppCard
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import vn.hcmus.uniflow.core.model.LinkedEventRepository
import vn.hcmus.uniflow.feature.career.data.repository.DevCareerFixtures
import vn.hcmus.uniflow.feature.career.ui.component.CareerInfoBanner
import vn.hcmus.uniflow.feature.career.ui.component.CareerTagChip

@Composable
fun CareerRoadmapP1Screen(
    linkedEventRepository: LinkedEventRepository,
    ownerUid: String = DevCareerFixtures.DEV_USER_UID,
    modifier: Modifier = Modifier
) {
    var reload by androidx.compose.runtime.remember { androidx.compose.runtime.mutableIntStateOf(0) }
    var loading by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(true) }
    val stream = androidx.compose.runtime.remember(linkedEventRepository, ownerUid, reload) {
        linkedEventRepository.observeEvents(ownerUid).onEach { loading = false }.catch { loading = false }
    }
    val events by stream.collectAsState(initial = emptyList())
    val formatter = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.ROOT).apply {
        timeZone = TimeZone.getTimeZone("Asia/Ho_Chi_Minh")
    }

    AppRefresh(loading, { loading = true; reload++ }, modifier) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Text(
                    text = "5.2. Lộ trình nghề nghiệp (Đợt P1)",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(8.dp))
                CareerInfoBanner(
                    title = "Chờ triển khai ở đợt P1",
                    message = "Màn hình 5.2 – Personalized Career Roadmap (F5.06, F5.07) thuộc nhóm P1 và sẽ được triển khai ở đợt tiếp theo sau khi hoàn tất ổn định các chức năng P0."
                )
            }

            item {
                Text(
                    text = "Sự kiện đang đồng bộ sang Lịch TV1 (LinkedEventRepository)",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
            }

            if (events.isEmpty()) {
                item {
                    CareerInfoBanner(
                        title = "Chưa có sự kiện nào được bật đồng bộ",
                        message = "Khi bạn bật công tắc 'Đồng bộ sang Lịch TV1' trong một hồ sơ ở màn 5.4, hạn nộp và lịch phỏng vấn sẽ xuất hiện tại đây."
                    )
                }
            } else {
                items(events, key = { "${it.sourceType}_${it.sourceId}" }) { event ->
                    AppCard(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            CareerTagChip(event.sourceType)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Mã hồ sơ: ${event.sourceId}",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                text = "Thời điểm (Asia/Ho_Chi_Minh): ${formatter.format(Date(event.atEpochMs))}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}
