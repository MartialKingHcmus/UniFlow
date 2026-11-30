package vn.hcmus.uniflow.feature.learning.ui.component

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import java.util.Locale
import kotlinx.coroutines.delay
import vn.hcmus.uniflow.feature.learning.domain.model.QuizAttempt
import vn.hcmus.uniflow.feature.learning.domain.model.QuizQuestionType
import vn.hcmus.uniflow.feature.learning.domain.model.QuizSet
import vn.hcmus.uniflow.feature.learning.ui.state.QuizTakingSession
import vn.hcmus.uniflow.feature.learning.ui.state.StudyHubUiEvent

@Composable
fun QuizTabContent(
    quizSets: List<QuizSet>,
    attempts: List<QuizAttempt>,
    activeSession: QuizTakingSession?,
    onEvent: (StudyHubUiEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (activeSession != null) {
        if (activeSession.submittedAttempt != null) {
            QuizResultReviewView(
                session = activeSession,
                attempt = activeSession.submittedAttempt,
                onExit = { onEvent(StudyHubUiEvent.ExitQuiz) },
                onRetake = { onEvent(StudyHubUiEvent.StartQuiz(activeSession.quizSet)) },
                modifier = modifier,
            )
        } else {
            QuizTakingView(
                session = activeSession,
                onEvent = onEvent,
                modifier = modifier,
            )
        }
        return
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
                text = "Bộ câu hỏi Quiz (${quizSets.size})",
                style = MaterialTheme.typography.titleMedium,
            )
            Button(onClick = { onEvent(StudyHubUiEvent.OpenCreateQuizSet) }) {
                Text(text = "+ Tạo quiz")
            }
        }

        if (quizSets.isEmpty()) {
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
                        text = "Chưa có bộ quiz nào cho môn học này.",
                        style = MaterialTheme.typography.bodyLarge,
                        textAlign = TextAlign.Center,
                    )
                    Text(
                        text = "Tạo bộ câu hỏi trắc nghiệm hoặc Đúng/Sai thủ công để tự kiểm tra kiến thức.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                    OutlinedButton(onClick = { onEvent(StudyHubUiEvent.OpenCreateQuizSet) }) {
                        Text(text = "Tạo bộ quiz đầu tiên")
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 24.dp),
            ) {
                items(items = quizSets, key = { it.quizId }) { quiz ->
                    val latestAttempt = attempts.firstOrNull { it.quizId == quiz.quizId }
                    QuizSetCard(
                        quizSet = quiz,
                        latestAttempt = latestAttempt,
                        onEvent = onEvent,
                    )
                }
            }
        }
    }
}

@Composable
private fun QuizSetCard(
    quizSet: QuizSet,
    latestAttempt: QuizAttempt?,
    onEvent: (StudyHubUiEvent) -> Unit,
) {
    ElevatedCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = quizSet.title,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StudyStatChip(label = "${quizSet.questions.size} câu hỏi")
                if (latestAttempt != null) {
                    StudyStatChip(label = "Gần nhất: ${latestAttempt.scorePercent}%")
                } else {
                    StudyStatChip(label = "Chưa làm")
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Button(
                    onClick = { onEvent(StudyHubUiEvent.StartQuiz(quizSet)) },
                    enabled = quizSet.questions.isNotEmpty(),
                ) {
                    Text(text = "Làm bài")
                }
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    TextButton(onClick = { onEvent(StudyHubUiEvent.OpenEditQuizSet(quizSet)) }) {
                        Text(text = "Sửa")
                    }
                    TextButton(onClick = { onEvent(StudyHubUiEvent.RequestDeleteQuizSet(quizSet)) }) {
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
private fun QuizTakingView(
    session: QuizTakingSession,
    onEvent: (StudyHubUiEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val questions = session.quizSet.questions
    if (questions.isEmpty()) return

    val safeIndex = session.currentIndex.coerceIn(0, questions.lastIndex)
    val question = questions[safeIndex]
    val selectedAnswer = session.selectedAnswers[question.questionId]

    LaunchedEffect(session.submitRequestId) {
        while (true) {
            delay(1_000L)
            onEvent(StudyHubUiEvent.TickQuizTimer)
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
            TextButton(onClick = { onEvent(StudyHubUiEvent.ExitQuiz) }) {
                Text(text = "← Thoát")
            }
            Text(
                text = "Câu ${safeIndex + 1}/${questions.size} • ${formatTimer(session.elapsedSeconds)}",
                style = MaterialTheme.typography.labelLarge,
            )
        }

        LinearProgressIndicator(
            progress = { (safeIndex + 1).toFloat() / questions.size.toFloat() },
            modifier = Modifier.fillMaxWidth(),
        )

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StudyStatChip(
                        label = if (question.type == QuizQuestionType.MCQ) "Trắc nghiệm" else "Đúng / Sai"
                    )
                    StudyStatChip(label = question.topic)
                }
                Text(
                    text = question.question,
                    style = MaterialTheme.typography.titleMedium,
                )
            }
        }

        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(items = question.options) { option ->
                val isSelected = selectedAnswer == option
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            onEvent(StudyHubUiEvent.SelectQuizAnswer(question.questionId, option))
                        },
                    colors = CardDefaults.cardColors(
                        containerColor = if (isSelected) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            MaterialTheme.colorScheme.surface
                        },
                    ),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        RadioButton(
                            selected = isSelected,
                            onClick = {
                                onEvent(StudyHubUiEvent.SelectQuizAnswer(question.questionId, option))
                            },
                        )
                        Text(
                            text = option,
                            style = MaterialTheme.typography.bodyLarge,
                        )
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            OutlinedButton(
                onClick = { onEvent(StudyHubUiEvent.PrevQuizQuestion) },
                enabled = safeIndex > 0,
            ) {
                Text(text = "← Trước")
            }

            if (safeIndex < questions.lastIndex) {
                Button(onClick = { onEvent(StudyHubUiEvent.NextQuizQuestion) }) {
                    Text(text = "Tiếp theo →")
                }
            } else {
                Button(
                    onClick = { onEvent(StudyHubUiEvent.SubmitQuiz) },
                    enabled = !session.isSubmitting,
                ) {
                    Text(text = if (session.isSubmitting) "Đang nộp..." else "Nộp bài")
                }
            }
        }
    }
}

@Composable
private fun QuizResultReviewView(
    session: QuizTakingSession,
    attempt: QuizAttempt,
    onExit: () -> Unit,
    onRetake: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = "Kết quả: ${attempt.scorePercent}%",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                )
                Text(
                    text = "Đúng: ${attempt.correctCount} • Sai: ${attempt.wrongCount} • Bỏ trống: ${attempt.unansweredCount} • Thời gian: ${formatTimer(attempt.durationSeconds)}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                )
            }
        }

        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(bottom = 16.dp),
        ) {
            itemsIndexed(items = session.quizSet.questions, key = { _, q -> q.questionId }) { idx, q ->
                val userAns = attempt.answers[q.questionId]
                val isCorrect = userAns == q.correctAnswer
                ElevatedCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = "Câu ${idx + 1}: ${q.question}",
                            style = MaterialTheme.typography.titleSmall,
                        )
                        Text(
                            text = "Bạn chọn: ${userAns ?: "(Bỏ trống)"}",
                            style = MaterialTheme.typography.bodySmall,
                            color = if (isCorrect) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.error
                            },
                        )
                        if (!isCorrect) {
                            Text(
                                text = "Đáp án đúng: ${q.correctAnswer}",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                        if (q.explanation.isNotBlank()) {
                            Text(
                                text = "Giải thích: ${q.explanation}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            OutlinedButton(
                onClick = onExit,
                modifier = Modifier.weight(1f),
            ) {
                Text(text = "Về danh sách")
            }
            Button(
                onClick = onRetake,
                modifier = Modifier.weight(1f),
            ) {
                Text(text = "Làm lại")
            }
        }
    }
}

private fun formatTimer(seconds: Long): String {
    val safe = seconds.coerceAtLeast(0L)
    return String.format(Locale.ROOT, "%02d:%02d", safe / 60L, safe % 60L)
}
