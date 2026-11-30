package vn.hcmus.uniflow.feature.learning.ui.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import java.util.UUID
import vn.hcmus.uniflow.feature.learning.domain.model.QuizQuestion
import vn.hcmus.uniflow.feature.learning.domain.model.QuizQuestionType
import vn.hcmus.uniflow.feature.learning.domain.model.QuizSet

@Composable
fun QuizSetEditorDialog(
    initialSet: QuizSet?,
    errorMessage: String?,
    onSave: (title: String, questions: List<QuizQuestion>) -> Unit,
    onDismiss: () -> Unit,
) {
    var title by remember(initialSet) { mutableStateOf(initialSet?.title.orEmpty()) }
    val questions = remember(initialSet) {
        mutableStateListOf<QuizQuestion>().apply {
            if (initialSet != null && initialSet.questions.isNotEmpty()) {
                addAll(initialSet.questions)
            } else {
                add(defaultNewQuestion())
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(text = if (initialSet == null) "Tạo bộ Quiz thủ công" else "Sửa bộ Quiz")
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 440.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    label = { Text(text = "Tiêu đề bộ quiz") },
                )

                if (errorMessage != null) {
                    Text(
                        text = errorMessage,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }

                questions.forEachIndexed { qIndex, q ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "Câu #${qIndex + 1}",
                                style = MaterialTheme.typography.labelLarge,
                            )
                            if (questions.size > 1) {
                                TextButton(onClick = { questions.removeAt(qIndex) }) {
                                    Text(
                                        text = "Xóa câu",
                                        color = MaterialTheme.colorScheme.error,
                                    )
                                }
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(
                                selected = q.type == QuizQuestionType.MCQ,
                                onClick = {
                                    val opts = if (q.options.size >= 3) q.options else listOf("Lựa chọn A", "Lựa chọn B", "Lựa chọn C")
                                    questions[qIndex] = q.copy(
                                        type = QuizQuestionType.MCQ,
                                        options = opts,
                                        correctAnswer = opts.first(),
                                    )
                                },
                                label = { Text(text = "Trắc nghiệm") },
                            )
                            FilterChip(
                                selected = q.type == QuizQuestionType.TRUE_FALSE,
                                onClick = {
                                    val opts = listOf("Đúng", "Sai")
                                    questions[qIndex] = q.copy(
                                        type = QuizQuestionType.TRUE_FALSE,
                                        options = opts,
                                        correctAnswer = "Đúng",
                                    )
                                },
                                label = { Text(text = "Đúng / Sai") },
                            )
                        }

                        OutlinedTextField(
                            value = q.question,
                            onValueChange = { questions[qIndex] = q.copy(question = it) },
                            modifier = Modifier.fillMaxWidth(),
                            label = { Text(text = "Nội dung câu hỏi") },
                        )

                        OutlinedTextField(
                            value = q.topic,
                            onValueChange = { questions[qIndex] = q.copy(topic = it) },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            label = { Text(text = "Chủ đề (topic)") },
                        )

                        Text(
                            text = "Chọn đáp án đúng:",
                            style = MaterialTheme.typography.labelMedium,
                        )

                        q.options.forEachIndexed { optIdx, optVal ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                RadioButton(
                                    selected = q.correctAnswer == optVal && optVal.isNotBlank(),
                                    onClick = {
                                        questions[qIndex] = q.copy(correctAnswer = optVal)
                                    },
                                )
                                OutlinedTextField(
                                    value = optVal,
                                    onValueChange = { updatedText ->
                                        val wasCorrect = q.correctAnswer == optVal
                                        val updatedOptions = q.options.toMutableList().apply {
                                            this[optIdx] = updatedText
                                        }
                                        questions[qIndex] = q.copy(
                                            options = updatedOptions,
                                            correctAnswer = if (wasCorrect) updatedText else q.correctAnswer,
                                        )
                                    },
                                    modifier = Modifier.weight(1f),
                                    enabled = q.type == QuizQuestionType.MCQ,
                                    singleLine = true,
                                    label = { Text(text = "Lựa chọn ${optIdx + 1}") },
                                )
                            }
                        }

                        OutlinedTextField(
                            value = q.explanation,
                            onValueChange = { questions[qIndex] = q.copy(explanation = it) },
                            modifier = Modifier.fillMaxWidth(),
                            label = { Text(text = "Giải thích (tùy chọn)") },
                        )

                        HorizontalDivider()
                    }
                }

                OutlinedButton(
                    onClick = { questions.add(defaultNewQuestion()) },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(text = "+ Thêm câu hỏi")
                }
            }
        },
        confirmButton = {
            Button(onClick = { onSave(title, questions.toList()) }) {
                Text(text = "Lưu")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(text = "Hủy")
            }
        },
    )
}

private fun defaultNewQuestion(): QuizQuestion = QuizQuestion(
    questionId = "q_${UUID.randomUUID()}",
    type = QuizQuestionType.MCQ,
    question = "",
    options = listOf("", "", ""),
    correctAnswer = "",
    explanation = "",
    topic = "Tổng quan",
)
