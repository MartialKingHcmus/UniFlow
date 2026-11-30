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
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import java.util.UUID
import vn.hcmus.uniflow.feature.learning.domain.model.FlashcardItem
import vn.hcmus.uniflow.feature.learning.domain.model.FlashcardSet

@Composable
fun FlashcardSetEditorDialog(
    initialSet: FlashcardSet?,
    errorMessage: String?,
    onSaveManual: (title: String, cards: List<FlashcardItem>) -> Unit,
    onImportCsv: (title: String, csvText: String) -> Unit,
    onDismiss: () -> Unit,
) {
    var title by remember(initialSet) { mutableStateOf(initialSet?.title.orEmpty()) }
    var useCsvMode by remember(initialSet) { mutableStateOf(false) }
    var csvText by remember(initialSet) { mutableStateOf("") }

    val cards = remember(initialSet) {
        mutableStateListOf<FlashcardItem>().apply {
            if (initialSet != null && initialSet.cards.isNotEmpty()) {
                addAll(initialSet.cards)
            } else {
                add(
                    FlashcardItem(
                        cardId = "card_${UUID.randomUUID()}",
                        front = "",
                        back = "",
                    )
                )
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(text = if (initialSet == null) "Tạo bộ Flashcards" else "Sửa bộ Flashcards")
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 420.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    label = { Text(text = "Tiêu đề bộ thẻ") },
                )

                if (initialSet == null) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = !useCsvMode,
                            onClick = { useCsvMode = false },
                            label = { Text(text = "Nhập thủ công") },
                        )
                        FilterChip(
                            selected = useCsvMode,
                            onClick = { useCsvMode = true },
                            label = { Text(text = "Nhập CSV") },
                        )
                    }
                }

                if (errorMessage != null) {
                    Text(
                        text = errorMessage,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }

                if (useCsvMode) {
                    Text(
                        text = "Mỗi dòng dạng: Mặt trước, Mặt sau",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    OutlinedTextField(
                        value = csvText,
                        onValueChange = { csvText = it },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 140.dp),
                        placeholder = {
                            Text(text = "UDF là gì?,Luồng dữ liệu một chiều\nStateFlow là gì?,Hot flow giữ trạng thái mới nhất")
                        },
                    )
                } else {
                    cards.forEachIndexed { index, card ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = "Thẻ #${index + 1}",
                                    style = MaterialTheme.typography.labelLarge,
                                )
                                if (cards.size > 1) {
                                    TextButton(onClick = { cards.removeAt(index) }) {
                                        Text(
                                            text = "Xóa thẻ",
                                            color = MaterialTheme.colorScheme.error,
                                        )
                                    }
                                }
                            }
                            OutlinedTextField(
                                value = card.front,
                                onValueChange = { newFront ->
                                    cards[index] = card.copy(front = newFront)
                                },
                                modifier = Modifier.fillMaxWidth(),
                                label = { Text(text = "Mặt trước") },
                            )
                            OutlinedTextField(
                                value = card.back,
                                onValueChange = { newBack ->
                                    cards[index] = card.copy(back = newBack)
                                },
                                modifier = Modifier.fillMaxWidth(),
                                label = { Text(text = "Mặt sau") },
                            )
                            HorizontalDivider()
                        }
                    }

                    OutlinedButton(
                        onClick = {
                            cards.add(
                                FlashcardItem(
                                    cardId = "card_${UUID.randomUUID()}",
                                    front = "",
                                    back = "",
                                )
                            )
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(text = "+ Thêm thẻ")
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (useCsvMode) {
                        onImportCsv(title, csvText)
                    } else {
                        onSaveManual(title, cards.toList())
                    }
                },
            ) {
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
