package vn.hcmus.uniflow.feature.learning.ui.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import vn.hcmus.uniflow.feature.learning.domain.model.FlashcardSet
import vn.hcmus.uniflow.feature.learning.domain.model.FlashcardStatus
import vn.hcmus.uniflow.feature.learning.domain.model.LearningHistoryEntry
import vn.hcmus.uniflow.feature.learning.domain.model.LearningHistoryType
import vn.hcmus.uniflow.feature.learning.domain.model.QuizAttempt
import vn.hcmus.uniflow.feature.learning.ui.state.HistoryFilter
import vn.hcmus.uniflow.feature.learning.ui.state.StudyHubUiEvent

@Composable
fun HistoryTabContent(
    history: List<LearningHistoryEntry>,
    quizAttempts: List<QuizAttempt>,
    flashcardSets: List<FlashcardSet>,
    selectedFilter: HistoryFilter,
    onEvent: (StudyHubUiEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val filteredHistory = history.filter { entry ->
        when (selectedFilter) {
            HistoryFilter.ALL -> true
            HistoryFilter.QUIZ -> entry.type == LearningHistoryType.QUIZ_COMPLETED
            HistoryFilter.FLASHCARDS -> entry.type == LearningHistoryType.FLASHCARD_REVIEWED
            HistoryFilter.NOTES -> entry.type == LearningHistoryType.NOTE_CREATED ||
                entry.type == LearningHistoryType.NOTE_UPDATED
        }
    }

    val totalCards = flashcardSets.sumOf { it.cards.size }
    val knownCards = flashcardSets.sumOf { set -> set.cards.count { it.status == FlashcardStatus.KNOWN } }
    val avgQuizScore = if (quizAttempts.isNotEmpty()) {
        quizAttempts.sumOf { it.scorePercent } / quizAttempts.size
    } else {
        null
    }

    Column(
        modifier = modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                SummaryMetric(
                    label = "Lượt Quiz",
                    value = "${quizAttempts.size}",
                )
                SummaryMetric(
                    label = "Điểm TB",
                    value = avgQuizScore?.let { "$it%" } ?: "Chưa có",
                )
                SummaryMetric(
                    label = "Thẻ đã nhớ",
                    value = if (totalCards > 0) "$knownCards/$totalCards" else "0",
                )
            }
        }

        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(HistoryFilter.entries) { filter ->
                FilterChip(
                    selected = selectedFilter == filter,
                    onClick = { onEvent(StudyHubUiEvent.SelectHistoryFilter(filter)) },
                    label = {
                        Text(
                            text = when (filter) {
                                HistoryFilter.ALL -> "Tất cả"
                                HistoryFilter.QUIZ -> "Quiz"
                                HistoryFilter.FLASHCARDS -> "Flashcards"
                                HistoryFilter.NOTES -> "Ghi chú"
                            }
                        )
                    },
                )
            }
        }

        if (filteredHistory.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "Chưa có hoạt động học tập nào phù hợp bộ lọc.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(bottom = 24.dp),
            ) {
                items(items = filteredHistory, key = { it.entryId }) { entry ->
                    HistoryEntryCard(entry = entry)
                }
            }
        }
    }
}

@Composable
private fun SummaryMetric(
    label: String,
    value: String,
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun HistoryEntryCard(entry: LearningHistoryEntry) {
    ElevatedCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                StudyStatChip(
                    label = when (entry.type) {
                        LearningHistoryType.QUIZ_COMPLETED -> "Quiz"
                        LearningHistoryType.FLASHCARD_REVIEWED -> "Flashcards"
                        LearningHistoryType.NOTE_CREATED -> "Tạo ghi chú"
                        LearningHistoryType.NOTE_UPDATED -> "Sửa ghi chú"
                    }
                )
                Text(
                    text = formatHistoryTimestamp(entry.createdAt),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Text(
                text = entry.title,
                style = MaterialTheme.typography.titleSmall,
            )
            Text(
                text = entry.summary,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

private fun formatHistoryTimestamp(timestampMs: Long): String {
    if (timestampMs <= 0L) return ""
    val formatter = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault())
    return formatter.format(Date(timestampMs))
}
