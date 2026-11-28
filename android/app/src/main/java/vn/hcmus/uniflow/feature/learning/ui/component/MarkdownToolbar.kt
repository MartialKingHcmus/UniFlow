package vn.hcmus.uniflow.feature.learning.ui.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import vn.hcmus.uniflow.feature.learning.domain.model.MarkdownFormat

@Composable
fun MarkdownToolbar(
    onFormatClick: (MarkdownFormat) -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        contentPadding = PaddingValues(vertical = 2.dp),
    ) {
        item {
            OutlinedButton(onClick = { onFormatClick(MarkdownFormat.BOLD) }) {
                Text(text = "**B** In đậm")
            }
        }
        item {
            OutlinedButton(onClick = { onFormatClick(MarkdownFormat.BULLET_LIST) }) {
                Text(text = "- Danh sách")
            }
        }
        item {
            OutlinedButton(onClick = { onFormatClick(MarkdownFormat.HEADING) }) {
                Text(text = "## Tiêu đề")
            }
        }
        item {
            OutlinedButton(onClick = { onFormatClick(MarkdownFormat.CODE_BLOCK) }) {
                Text(text = "</> Code")
            }
        }
    }
}
