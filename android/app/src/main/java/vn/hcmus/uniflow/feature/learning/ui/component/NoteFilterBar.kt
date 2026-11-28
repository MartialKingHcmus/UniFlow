package vn.hcmus.uniflow.feature.learning.ui.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import vn.hcmus.uniflow.feature.learning.domain.model.DocumentItem
import vn.hcmus.uniflow.feature.learning.domain.model.NoteFilter

@Composable
fun NoteFilterBar(
    selectedFilter: NoteFilter,
    readyDocuments: List<DocumentItem>,
    onSelectFilter: (NoteFilter) -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        contentPadding = PaddingValues(vertical = 2.dp),
    ) {
        item(key = "all") {
            FilterChip(
                selected = selectedFilter == NoteFilter.All,
                onClick = { onSelectFilter(NoteFilter.All) },
                label = { Text(text = "Tất cả") },
            )
        }
        item(key = "unlinked") {
            FilterChip(
                selected = selectedFilter == NoteFilter.Unlinked,
                onClick = { onSelectFilter(NoteFilter.Unlinked) },
                label = { Text(text = "Không gắn tài liệu") },
            )
        }
        items(
            items = readyDocuments,
            key = { it.documentId },
        ) { doc ->
            FilterChip(
                selected = selectedFilter == NoteFilter.ByDocument(doc.documentId),
                onClick = { onSelectFilter(NoteFilter.ByDocument(doc.documentId)) },
                label = {
                    Text(
                        text = doc.fileName,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
            )
        }
    }
}
