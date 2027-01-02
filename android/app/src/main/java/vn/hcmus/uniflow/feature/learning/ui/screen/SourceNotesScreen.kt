package vn.hcmus.uniflow.feature.learning.ui.screen

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.launch
import vn.hcmus.uniflow.feature.learning.data.repository.FirestoreSourceNotesRepository
import vn.hcmus.uniflow.feature.learning.domain.model.NoteSource
import vn.hcmus.uniflow.feature.learning.domain.model.NoteSourceStatus
import vn.hcmus.uniflow.feature.learning.domain.model.SourceNote

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SourceNotesScreen(
    repository: FirestoreSourceNotesRepository,
    courseId: String,
    source: NoteSource?,
    onBack: () -> Unit,
    onOpenSource: (NoteSource) -> Unit,
) {
    val stream = remember(repository, courseId) { repository.observe(courseId) }
    val notes by stream.collectAsStateWithLifecycle<Result<List<SourceNote>>?>(initialValue = null)
    var title by rememberSaveable { mutableStateOf("") }
    var body by rememberSaveable { mutableStateOf("") }
    var composing by rememberSaveable { mutableStateOf(source != null) }
    var saving by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    Scaffold(topBar = {
        TopAppBar(
            title = { Text("Ghi chú") },
            navigationIcon = { TextButton(onClick = onBack) { Text("←") } },
        )
    }) { padding ->
        LazyColumn(
            modifier = Modifier.padding(padding).padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (source != null && composing) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Phiên bản ${source.versionId} · Trang ${source.pageNumber}")
                        OutlinedTextField(
                            value = title, onValueChange = { title = it.take(120) },
                            label = { Text("Tiêu đề") }, singleLine = true, modifier = Modifier.fillMaxWidth(),
                        )
                        OutlinedTextField(
                            value = body, onValueChange = { body = it.take(20000) },
                            label = { Text("Nội dung") }, minLines = 3, modifier = Modifier.fillMaxWidth(),
                        )
                        Button(
                            enabled = title.isNotBlank() && body.isNotBlank() && !saving,
                            onClick = {
                                saving = true
                                message = null
                                scope.launch {
                                    try {
                                        repository.create(courseId, source, title, body).fold(
                                            onSuccess = { composing = false },
                                            onFailure = { message = "Không thể lưu ghi chú. Hãy kiểm tra kết nối và nguồn tài liệu." },
                                        )
                                    } finally {
                                        saving = false
                                    }
                                }
                            },
                        ) { Text(if (saving) "Đang lưu…" else "Lưu ghi chú") }
                        message?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                    }
                }
            }
            val result = notes
            val saved = result?.getOrNull().orEmpty()
            when {
                result == null -> item { Text("Đang tải ghi chú…") }
                result.isFailure -> item { Text("Không thể tải ghi chú.", color = MaterialTheme.colorScheme.error) }
                saved.isEmpty() && !composing -> item { Text("Chưa có ghi chú. Mở một trang PDF để thêm ghi chú.") }
            }
            items(saved, key = { it.id }) { note ->
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(note.title, style = MaterialTheme.typography.titleMedium)
                    Text(note.body)
                    val sourceMessage = when (note.sourceStatus) {
                        NoteSourceStatus.CHECKING -> "Đang kiểm tra nguồn tài liệu…"
                        NoteSourceStatus.CURRENT -> null
                        NoteSourceStatus.NEWER_VERSION -> "Có phiên bản mới. Ghi chú vẫn mở ${note.source.versionId}."
                        NoteSourceStatus.DELETING -> "Nguồn tài liệu đang được xóa. Ghi chú vẫn được lưu."
                        NoteSourceStatus.DELETED -> "Nguồn tài liệu đã bị xóa. Ghi chú vẫn được lưu."
                        NoteSourceStatus.UNKNOWN -> "Chưa xác minh được nguồn tài liệu."
                    }
                    val sourceRemoved = note.sourceStatus == NoteSourceStatus.DELETING || note.sourceStatus == NoteSourceStatus.DELETED
                    sourceMessage?.let {
                        Text(it,
                            color = if (sourceRemoved) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                            style = MaterialTheme.typography.bodySmall)
                    }
                    TextButton(enabled = !sourceRemoved, onClick = { onOpenSource(note.source) }) {
                        Text("Mở nguồn · ${note.source.versionId} · Trang ${note.source.pageNumber}")
                    }
                }
            }
        }
    }
}
