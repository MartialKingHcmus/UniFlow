package vn.hcmus.uniflow.feature.learning.ui.component

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import vn.hcmus.uniflow.feature.learning.domain.model.FlashcardSet
import vn.hcmus.uniflow.feature.learning.domain.model.FlashcardStatus
import vn.hcmus.uniflow.feature.learning.ui.state.FlashcardStudySession
import vn.hcmus.uniflow.feature.learning.ui.state.StudyHubUiEvent

@Composable
fun FlashcardTabContent(
    sets: List<FlashcardSet>,
    activeSession: FlashcardStudySession?,
    onEvent: (StudyHubUiEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (activeSession != null) {
        val activeSet = sets.firstOrNull { it.setId == activeSession.setId }
        if (activeSet != null && activeSet.cards.isNotEmpty()) {
            FlashcardStudyView(
                set = activeSet,
                session = activeSession,
                onEvent = onEvent,
                modifier = modifier,
            )
            return
        }
    }

    Column(
        modifier = modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "Bộ thẻ Flashcards (${sets.size})",
                style = MaterialTheme.typography.titleMedium,
            )
            Button(onClick = { onEvent(StudyHubUiEvent.OpenCreateFlashcardSet) }) {
                Text(text = "+ Tạo bộ thẻ")
            }
        }

        if (sets.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center,
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = "Chưa có bộ flashcard nào cho môn học này.",
                        style = MaterialTheme.typography.bodyLarge,
                        textAlign = TextAlign.Center,
                    )
                    Text(
                        text = "Tạo bộ thẻ thủ công hoặc nhập nhanh từ CSV để bắt đầu ôn tập.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                    OutlinedButton(onClick = { onEvent(StudyHubUiEvent.OpenCreateFlashcardSet) }) {
                        Text(text = "Tạo bộ thẻ đầu tiên")
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 24.dp),
            ) {
                items(items = sets, key = { it.setId }) { set ->
                    FlashcardSetCard(set = set, onEvent = onEvent)
                }
            }
        }
    }
}

@Composable
private fun FlashcardSetCard(
    set: FlashcardSet,
    onEvent: (StudyHubUiEvent) -> Unit,
) {
    val total = set.cards.size
    val known = set.cards.count { it.status == FlashcardStatus.KNOWN }
    val review = set.cards.count { it.status == FlashcardStatus.REVIEW }
    val progress = if (total > 0) known.toFloat() / total.toFloat() else 0f

    ElevatedCard(
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = set.title,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                StudyStatChip(label = "$total thẻ")
                StudyStatChip(label = "Đã nhớ: $known")
                if (review > 0) {
                    StudyStatChip(label = "Cần ôn: $review")
                }
            }
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier.fillMaxWidth(),
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Button(
                    onClick = { onEvent(StudyHubUiEvent.StartFlashcardStudy(set.setId)) },
                    enabled = set.cards.isNotEmpty(),
                ) {
                    Text(text = "Học ngay")
                }
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    TextButton(onClick = { onEvent(StudyHubUiEvent.OpenEditFlashcardSet(set)) }) {
                        Text(text = "Sửa")
                    }
                    TextButton(onClick = { onEvent(StudyHubUiEvent.RequestDeleteFlashcardSet(set)) }) {
                        Text(
                            text = "Xóa",
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FlashcardStudyView(
    set: FlashcardSet,
    session: FlashcardStudySession,
    onEvent: (StudyHubUiEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val safeIndex = session.currentIndex.coerceIn(0, set.cards.lastIndex)
    val card = set.cards[safeIndex]
    val knownCount = set.cards.count { it.status == FlashcardStatus.KNOWN }

    Column(
        modifier = modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TextButton(onClick = { onEvent(StudyHubUiEvent.ExitFlashcardStudy) }) {
                Text(text = "← Danh sách")
            }
            Text(
                text = "Thẻ ${safeIndex + 1}/${set.cards.size} • Đã nhớ $knownCount",
                style = MaterialTheme.typography.labelLarge,
            )
        }

        LinearProgressIndicator(
            progress = { (safeIndex + 1).toFloat() / set.cards.size.toFloat() },
            modifier = Modifier.fillMaxWidth(),
        )

        Card(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .semantics {
                    contentDescription = if (session.isFlipped) {
                        "Mặt sau thẻ ghi nhớ, chạm để lật lại mặt trước"
                    } else {
                        "Mặt trước thẻ ghi nhớ, chạm để lật xem đáp án"
                    }
                }
                .clickable { onEvent(StudyHubUiEvent.FlipFlashcard) },
            colors = CardDefaults.cardColors(
                containerColor = if (session.isFlipped) {
                    MaterialTheme.colorScheme.secondaryContainer
                } else {
                    MaterialTheme.colorScheme.surfaceVariant
                },
            ),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(20.dp),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = if (session.isFlipped) "MẶT SAU (ĐÁP ÁN)" else "MẶT TRƯỚC (CÂU HỎI)",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = when (card.status) {
                            FlashcardStatus.KNOWN -> "Đã nhớ"
                            FlashcardStatus.REVIEW -> "Cần ôn lại"
                            FlashcardStatus.NEW -> "Mới"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                }

                Text(
                    text = if (session.isFlipped) card.back else card.front,
                    style = MaterialTheme.typography.titleLarge,
                    textAlign = TextAlign.Center,
                )

                Text(
                    text = "Chạm vào thẻ để lật",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            OutlinedButton(
                onClick = { onEvent(StudyHubUiEvent.MarkFlashcardStatus(FlashcardStatus.REVIEW)) },
                modifier = Modifier.weight(1f),
            ) {
                Text(text = "Cần ôn lại")
            }
            Button(
                onClick = { onEvent(StudyHubUiEvent.MarkFlashcardStatus(FlashcardStatus.KNOWN)) },
                modifier = Modifier.weight(1f),
            ) {
                Text(text = "Đã nhớ")
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            TextButton(
                onClick = { onEvent(StudyHubUiEvent.PrevFlashcard) },
                enabled = safeIndex > 0,
            ) {
                Text(text = "← Thẻ trước")
            }
            TextButton(
                onClick = { onEvent(StudyHubUiEvent.NextFlashcard) },
                enabled = safeIndex < set.cards.lastIndex,
            ) {
                Text(text = "Thẻ sau →")
            }
        }
        Spacer(modifier = Modifier.height(4.dp))
    }
}

@Composable
internal fun StudyStatChip(
    label: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        color = MaterialTheme.colorScheme.secondaryContainer,
        shape = MaterialTheme.shapes.small,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSecondaryContainer,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
        )
    }
}
