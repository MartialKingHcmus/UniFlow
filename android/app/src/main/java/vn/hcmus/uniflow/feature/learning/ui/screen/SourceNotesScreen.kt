package vn.hcmus.uniflow.feature.learning.ui.screen

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.google.firebase.firestore.FirebaseFirestoreException
import java.util.UUID
import kotlinx.coroutines.launch
import vn.hcmus.uniflow.feature.learning.data.repository.FirestoreSourceNotesRepository
import vn.hcmus.uniflow.feature.learning.domain.model.LearningErrorCode
import vn.hcmus.uniflow.feature.learning.domain.model.LearningException
import vn.hcmus.uniflow.feature.learning.domain.model.NoteSource
import vn.hcmus.uniflow.feature.learning.domain.model.NoteSourceStatus
import vn.hcmus.uniflow.feature.learning.domain.model.NoteUnderstanding
import vn.hcmus.uniflow.feature.learning.domain.model.SourceNote
import vn.hcmus.uniflow.feature.learning.domain.model.SourceNoteConflictException
import vn.hcmus.uniflow.feature.learning.domain.model.SourceNoteDraft
import vn.hcmus.uniflow.feature.learning.domain.model.SourceNoteLimits
import vn.hcmus.uniflow.feature.learning.domain.model.visibleSourceNotes

private fun NoteUnderstanding.label() = when (this) {
    NoteUnderstanding.UNRESOLVED -> "Chưa hiểu"
    NoteUnderstanding.REVIEW_NEEDED -> "Cần xem lại"
    NoteUnderstanding.CLARIFIED -> "Đã làm rõ"
}

private fun noteFailure(error: Throwable): String {
    val causes = generateSequence(error) { it.cause }.take(8).toList()
    if (causes.any { it is SourceNoteConflictException }) return "Ghi chú đã thay đổi. Kiểm tra bản mới trước khi lưu lại."
    val learning = causes.filterIsInstance<LearningException>().firstOrNull()
    val firebase = causes.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
    return when {
        learning?.code == LearningErrorCode.UNAUTHENTICATED || firebase?.code == FirebaseFirestoreException.Code.UNAUTHENTICATED -> "Phiên đăng nhập đã thay đổi."
        learning?.code == LearningErrorCode.NOT_FOUND || firebase?.code == FirebaseFirestoreException.Code.NOT_FOUND ->
            "Không còn ghi chú này."
        learning?.code == LearningErrorCode.PERMISSION_DENIED || firebase?.code == FirebaseFirestoreException.Code.PERMISSION_DENIED ->
            "Không có quyền thực hiện thao tác với ghi chú hoặc nguồn."
        error is IllegalArgumentException -> "Thông tin ghi chú không hợp lệ."
        else -> "Không thể đồng bộ ghi chú. Kiểm tra kết nối rồi thử lại."
    }
}

@Composable
fun SourceNotesScreen(
    repository: FirestoreSourceNotesRepository,
    courseId: String,
    source: NoteSource?,
    onBack: () -> Unit,
    onOpenSource: (NoteSource) -> Unit,
) {
    // Do not carry a draft across account/course/anchor changes if a destination is reused.
    key(repository.ownerSessionKey, courseId, source) {
        SourceNotesContent(repository, courseId, source, onBack, onOpenSource)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SourceNotesContent(
    repository: FirestoreSourceNotesRepository,
    courseId: String,
    source: NoteSource?,
    onBack: () -> Unit,
    onOpenSource: (NoteSource) -> Unit,
) {
    var reload by remember { mutableIntStateOf(0) }
    val stream = remember(repository, courseId, reload) { repository.observeState(courseId) }
    val result by stream.collectAsStateWithLifecycle(initialValue = null)
    val snapshot = result?.getOrNull()
    val saved = snapshot?.notes.orEmpty()
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()

    var title by rememberSaveable { mutableStateOf("") }
    var body by rememberSaveable { mutableStateOf("") }
    var topic by rememberSaveable { mutableStateOf("") }
    var understanding by rememberSaveable { mutableStateOf(NoteUnderstanding.UNRESOLVED.name) }
    var composing by rememberSaveable { mutableStateOf(source != null) }
    var editingId by rememberSaveable { mutableStateOf<String?>(null) }
    var expectedVersion by rememberSaveable { mutableStateOf(1L) }
    var anchorVersion by rememberSaveable { mutableStateOf(source?.versionId.orEmpty()) }
    var anchorPage by rememberSaveable { mutableIntStateOf(source?.pageNumber ?: 1) }
    var draftId by rememberSaveable { mutableStateOf(UUID.randomUUID().toString()) }
    var saving by remember { mutableStateOf(false) }
    var message by rememberSaveable { mutableStateOf<String?>(null) }
    var messageError by rememberSaveable { mutableStateOf(false) }
    var clarificationOnly by rememberSaveable { mutableStateOf(false) }
    var selectedTopic by rememberSaveable { mutableStateOf<String?>(null) }
    var deleteTarget by remember { mutableStateOf<SourceNote?>(null) }
    var deleting by remember { mutableStateOf(false) }
    var discardAction by remember { mutableStateOf<String?>(null) }

    val activeEdit = saved.firstOrNull { it.id == editingId }
    val draftPending = saved.any { it.id == (editingId ?: draftId) && it.pendingSync }
    val editorLocked = saving || draftPending
    val draft = SourceNoteDraft(title, body, topic, NoteUnderstanding.valueOf(understanding))
    val validDraft = runCatching { draft.validated() }.isSuccess
    val topics = saved.map { it.topic }.distinct().sorted()
    val visible = visibleSourceNotes(saved, clarificationOnly, selectedTopic)
    val editConflict = editingId != null && activeEdit != null &&
        activeEdit.version != expectedVersion && !activeEdit.pendingSync
    val editorDirty = title.isNotBlank() || body.isNotBlank() || topic.isNotBlank()

    fun clearEditor() {
        composing = false
        editingId = null
        title = ""
        body = ""
        topic = ""
        understanding = NoteUnderstanding.UNRESOLVED.name
        draftId = UUID.randomUUID().toString()
    }

    fun startEdit(note: SourceNote) {
        editingId = note.id
        expectedVersion = note.version
        anchorVersion = note.source.versionId
        anchorPage = note.source.pageNumber
        title = note.title
        body = note.body
        topic = note.topic
        understanding = note.understanding.name
        composing = true
        message = null
        scope.launch { listState.scrollToItem(0) }
    }

    fun startCreate() {
        val anchor = source ?: return
        clearEditor()
        anchorVersion = anchor.versionId
        anchorPage = anchor.pageNumber
        composing = true
        message = null
        scope.launch { listState.scrollToItem(0) }
    }

    fun leaveScreen() {
        if (composing && editorDirty && !editorLocked) discardAction = "back" else onBack()
    }
    BackHandler(enabled = composing && editorDirty && !editorLocked) { leaveScreen() }

    Scaffold(topBar = {
        TopAppBar(
            title = { Text("Ghi chú") },
            navigationIcon = { TextButton(onClick = ::leaveScreen) { Text("←") } },
        )
    }) { padding ->
        LazyColumn(
            state = listState,
            modifier = Modifier.padding(padding).padding(horizontal = 16.dp).testTag("source-note-list"),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (snapshot?.fromCache == true) {
                        Text("Đang dùng dữ liệu lưu trên máy. Thao tác lưu sẽ chờ kết nối; xóa cần mạng.",
                            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    if (snapshot?.pendingSync == true || saving) {
                        Text("Đang chờ đồng bộ ghi chú với máy chủ…", style = MaterialTheme.typography.bodySmall)
                    }
                    if (deleting) Text("Đang xóa ghi chú…", style = MaterialTheme.typography.bodySmall)
                    message?.takeUnless { composing && messageError }?.let {
                        Text(it, color = if (messageError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary)
                    }
                    if (source != null && !composing) {
                        Button(onClick = ::startCreate) { Text("Thêm ghi chú trang này") }
                    }
                }
            }
            if (composing) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(if (editingId == null) "Thêm ghi chú" else "Sửa ghi chú",
                            style = MaterialTheme.typography.titleMedium)
                        Text("Phiên bản $anchorVersion · Trang $anchorPage")
                        OutlinedTextField(
                            value = title, onValueChange = { title = it.take(SourceNoteLimits.TITLE) },
                            label = { Text("Tiêu đề") }, singleLine = true, enabled = !editorLocked,
                            modifier = Modifier.fillMaxWidth().testTag("source-note-title"),
                        )
                        OutlinedTextField(
                            value = topic, onValueChange = { topic = it.take(SourceNoteLimits.TOPIC) },
                            label = { Text("Chủ đề") }, singleLine = true, enabled = !editorLocked,
                            modifier = Modifier.fillMaxWidth().testTag("source-note-topic"),
                        )
                        OutlinedTextField(
                            value = body, onValueChange = { body = it.take(SourceNoteLimits.BODY) },
                            label = { Text("Nội dung") }, minLines = 3, enabled = !editorLocked,
                            modifier = Modifier.fillMaxWidth().testTag("source-note-body"),
                        )
                        Text("Trạng thái hiểu", style = MaterialTheme.typography.labelLarge)
                        LazyRow(modifier = Modifier.testTag("source-note-status-options"), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(NoteUnderstanding.entries, key = { it.name }) { option ->
                                FilterChip(
                                    selected = understanding == option.name,
                                    modifier = Modifier.testTag("source-note-status-${option.name}"),
                                    enabled = !editorLocked,
                                    onClick = { understanding = option.name },
                                    label = { Text(option.label()) },
                                )
                            }
                        }
                        if (editConflict) {
                            Text("Có bản ghi mới hơn. Nội dung đang chỉnh vẫn được giữ.",
                                color = MaterialTheme.colorScheme.error)
                            TextButton(modifier = Modifier.testTag("source-note-reload"), onClick = { discardAction = "reload" }) { Text("Nạp bản mới") }
                        }
                        if (editingId != null && snapshot?.fromCache == false && activeEdit == null) {
                            Text("Ghi chú này không còn tồn tại. Bản nháp vẫn được giữ.",
                                color = MaterialTheme.colorScheme.error)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                modifier = Modifier.testTag("source-note-save"),
                                enabled = validDraft && !editorLocked && !editConflict &&
                                    (editingId == null && source != null || editingId != null &&
                                        (activeEdit != null || snapshot?.fromCache == true)),
                                onClick = {
                                    val id = editingId
                                    val writeVersion = expectedVersion
                                    val createId = draftId
                                    saving = true
                                    message = null
                                    scope.launch {
                                        try {
                                            val outcome = if (id != null) {
                                                repository.update(id, writeVersion, draft)
                                            } else {
                                                repository.create(courseId, checkNotNull(source), draft, createId)
                                            }
                                            outcome.fold(
                                                onSuccess = {
                                                    clearEditor()
                                                    messageError = false
                                                    message = "Đã lưu ghi chú."
                                                },
                                                onFailure = {
                                                    messageError = true
                                                    message = noteFailure(it) + " Nội dung nháp vẫn được giữ."
                                                },
                                            )
                                        } finally {
                                            saving = false
                                        }
                                    }
                                },
                            ) { Text(if (editorLocked) "Đang đồng bộ…" else "Lưu ghi chú") }
                            TextButton(enabled = !editorLocked, onClick = {
                                if (editorDirty) discardAction = "close" else clearEditor()
                            }) { Text("Đóng form") }
                        }
                        message?.takeIf { messageError }?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                    }
                }
            }
            if (snapshot != null) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        HorizontalDivider()
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            item {
                                FilterChip(modifier = Modifier.testTag("source-note-filter-all"), selected = !clarificationOnly, onClick = { clarificationOnly = false },
                                    label = { Text("Tất cả ghi chú") })
                            }
                            item {
                                FilterChip(modifier = Modifier.testTag("source-note-filter-queue"), selected = clarificationOnly, onClick = { clarificationOnly = true },
                                    label = { Text("Cần làm rõ") })
                            }
                        }
                        Text("Duyệt theo chủ đề", style = MaterialTheme.typography.labelLarge)
                        LazyRow(modifier = Modifier.testTag("source-note-topic-filters"), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            item {
                                FilterChip(modifier = Modifier.testTag("source-note-filter-topic-all"), selected = selectedTopic == null, onClick = { selectedTopic = null },
                                    label = { Text("Tất cả chủ đề") })
                            }
                            items(topics, key = { it }) { name ->
                                FilterChip(modifier = Modifier.testTag("source-note-filter-topic-$name"), selected = selectedTopic == name, onClick = { selectedTopic = name },
                                    label = { Text(name.ifBlank { "Chưa phân loại" }, maxLines = 1, overflow = TextOverflow.Ellipsis) })
                            }
                        }
                    }
                }
            }
            when {
                result == null -> item { Text("Đang tải ghi chú…") }
                result?.isFailure == true -> item {
                    Text(noteFailure(result!!.exceptionOrNull()!!), color = MaterialTheme.colorScheme.error)
                    TextButton(onClick = { reload += 1 }) { Text("Thử lại") }
                }
                saved.isEmpty() && !composing && snapshot?.fromCache == true ->
                    item { Text("Chưa có ghi chú trong bộ nhớ đệm. Kết nối lại để đồng bộ.") }
                saved.isEmpty() && !composing ->
                    item { Text("Chưa có ghi chú. Mở một trang PDF để thêm ghi chú.") }
                saved.isNotEmpty() && visible.isEmpty() -> item {
                    Text("Không có ghi chú phù hợp.")
                    TextButton(onClick = { clarificationOnly = false; selectedTopic = null }) { Text("Xóa bộ lọc") }
                }
            }
            items(visible, key = { it.id }) { note ->
                Column(modifier = Modifier.testTag("source-note-${note.id}"), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    HorizontalDivider()
                    Text(note.title, style = MaterialTheme.typography.titleMedium)
                    Text(note.body)
                    Text("${note.understanding.label()} · ${note.topic.ifBlank { "Chưa phân loại" }}",
                        style = MaterialTheme.typography.labelMedium)
                    if (note.pendingSync) Text("Chờ đồng bộ", style = MaterialTheme.typography.bodySmall)
                    val sourceMessage = when (note.sourceStatus) {
                        NoteSourceStatus.CHECKING -> "Đang kiểm tra nguồn tài liệu…"
                        NoteSourceStatus.CURRENT -> null
                        NoteSourceStatus.NEWER_VERSION -> "Có phiên bản mới (${note.currentSourceVersionId}). Ghi chú vẫn mở ${note.source.versionId}."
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
                    TextButton(modifier = Modifier.testTag("source-note-open-${note.id}"), enabled = !sourceRemoved, onClick = { onOpenSource(note.source) }) {
                        Text("Mở nguồn · ${note.source.versionId} · Trang ${note.source.pageNumber}")
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextButton(modifier = Modifier.testTag("source-note-edit-${note.id}"), enabled = !composing && !deleting && !note.pendingSync,
                            onClick = { startEdit(note) }) { Text("Sửa") }
                        TextButton(modifier = Modifier.testTag("source-note-delete-${note.id}"), enabled = !composing && !deleting && !note.pendingSync && snapshot?.fromCache == false,
                            onClick = { deleteTarget = note }) { Text("Xóa") }
                    }
                }
            }
        }
    }

    deleteTarget?.let { note ->
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            title = { Text("Xóa ghi chú?") },
            text = { Text("Xóa \"${note.title}\"? Tài liệu nguồn không bị xóa.") },
            confirmButton = {
                TextButton(enabled = snapshot?.fromCache == false, onClick = {
                    deleteTarget = null
                    deleting = true
                    message = null
                    scope.launch {
                        try {
                            repository.delete(note.id, note.version).fold(
                                onSuccess = { messageError = false; message = "Đã xóa ghi chú." },
                                onFailure = { messageError = true; message = noteFailure(it) },
                            )
                        } finally {
                            deleting = false
                        }
                    }
                }) { Text("Xóa ghi chú") }
            },
            dismissButton = { TextButton(onClick = { deleteTarget = null }) { Text("Hủy") } },
        )
    }

    discardAction?.let { action ->
        AlertDialog(
            onDismissRequest = { discardAction = null },
            title = { Text("Bỏ nội dung đang chỉnh?") },
            text = { Text(if (action == "reload") "Nạp bản mới sẽ thay thế bản nháp hiện tại." else "Nội dung chưa lưu sẽ bị bỏ.") },
            confirmButton = {
                TextButton(modifier = Modifier.testTag("source-note-discard-confirm"), onClick = {
                    discardAction = null
                    if (action == "reload") activeEdit?.let(::startEdit)
                    else {
                        clearEditor()
                        message = null
                        if (action == "back") onBack()
                    }
                }) { Text(if (action == "reload") "Nạp bản mới" else "Bỏ nháp") }
            },
            dismissButton = { TextButton(onClick = { discardAction = null }) { Text("Giữ nháp") } },
        )
    }
}
