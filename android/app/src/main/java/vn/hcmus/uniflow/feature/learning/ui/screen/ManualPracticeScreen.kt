package vn.hcmus.uniflow.feature.learning.ui.screen

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import vn.hcmus.uniflow.core.designsystem.AppPageTitle
import vn.hcmus.uniflow.core.designsystem.AppTopBar
import vn.hcmus.uniflow.core.designsystem.pageContainerColor
import vn.hcmus.uniflow.core.model.CourseRef
import vn.hcmus.uniflow.core.model.CourseRepository
import vn.hcmus.uniflow.feature.learning.domain.model.GapStatus
import vn.hcmus.uniflow.feature.learning.domain.model.ManualPracticeSession
import vn.hcmus.uniflow.feature.learning.domain.model.PracticeLimits
import vn.hcmus.uniflow.feature.learning.domain.model.PracticePlayer
import vn.hcmus.uniflow.feature.learning.domain.model.PracticeQuestion
import vn.hcmus.uniflow.feature.learning.domain.model.PracticeQuestionInput
import vn.hcmus.uniflow.feature.learning.domain.model.analyzePracticeGap
import java.text.DateFormat
import java.util.Date

/**
 * Resolve the canonical course from the authenticated user's existing TV4 read contract.
 * Only the local emulator graph exposes this route while Feature 09 Rules are pending.
 */
@Composable
fun ManualPracticeRoute(
    ownerUid: String,
    courseId: String,
    currentUid: () -> String?,
    courseRepository: CourseRepository,
    onBack: () -> Unit,
) {
    var retry by remember(ownerUid, courseId) { mutableIntStateOf(0) }
    val flow = remember(ownerUid, courseId, retry, courseRepository) {
        courseRepository.observeCourses(ownerUid)
            .map { refs -> Result.success(refs.firstOrNull { it.courseId == courseId }) }
            .catch { emit(Result.failure(it)) }
    }
    val result by flow.collectAsStateWithLifecycle(initialValue = null)
    val course = result?.getOrNull()
    if (currentUid() == ownerUid && course != null) {
        ManualPracticeScreen(ownerUid, course, currentUid, onBack)
    } else {
        Scaffold(containerColor = pageContainerColor, topBar = { PracticeTopBar(onBack) }) { padding ->
            Column(
                Modifier.fillMaxSize().padding(padding).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                when {
                    currentUid() != ownerUid -> Text("Phiên đăng nhập đã thay đổi.")
                    result == null -> {
                        CircularProgressIndicator()
                        Text("Đang kiểm tra môn học…")
                    }
                    result?.isFailure == true -> {
                        Text("Chưa đọc được môn học. Kiểm tra kết nối hoặc quyền truy cập.")
                        OutlinedButton(onClick = { retry++ }) { Text("Thử lại") }
                    }
                    else -> Text("Không tìm thấy môn học trong tài khoản này.")
                }
            }
        }
    }
}

@Composable
private fun PracticeTopBar(onBack: () -> Unit) {
    AppTopBar(
        title = { AppPageTitle("Luyện kiến thức") },
        navigationIcon = { TextButton(onClick = onBack, modifier = Modifier.testTag("practice-back")) { Text("←") } },
    )
}

private data class QuestionDraft(
    val topic: String = "",
    val prompt: String = "",
    val options: List<String> = List(4) { "" },
    val correctIndex: Int = 0,
    val explanation: String = "",
    val editingId: Int? = null,
) {
    val isEditing get() = editingId != null || prompt.isNotBlank() || options.any(String::isNotBlank) || explanation.isNotBlank()
    fun input() = PracticeQuestionInput(topic, prompt, options, correctIndex, explanation)
}

private fun PracticeQuestion.toDraft() = QuestionDraft(
    topic, prompt, options + List(4 - options.size) { "" }, correctIndex, explanation, id,
)

@Composable
private fun ManualPracticeScreen(
    ownerUid: String,
    course: CourseRef,
    currentUid: () -> String?,
    onBack: () -> Unit,
) {
    val session = remember(ownerUid, course.courseId) { ManualPracticeSession(ownerUid, course.courseId, currentUid) }
    DisposableEffect(session) { onDispose { session.clear() } }
    var state by remember(session) { mutableStateOf(session.snapshot()) }
    var title by remember(session) { mutableStateOf("") }
    var draft by remember(session) { mutableStateOf(QuestionDraft()) }
    var error by remember(session) { mutableStateOf<String?>(null) }
    var showExit by remember(session) { mutableStateOf(false) }
    var showSubmit by remember(session) { mutableStateOf(false) }
    var selectedAttempt by remember(session) { mutableIntStateOf(0) }
    var revealed by remember(session) { mutableStateOf(setOf<Int>()) }

    fun runAction(action: () -> Result<Unit>, after: () -> Unit = {}) {
        val result = action()
        state = session.snapshot()
        error = result.exceptionOrNull()?.message
        if (result.isSuccess) after()
        if (state.accessEnded) {
            // Do not keep form drafts when a stale callback crosses a session boundary.
            title = ""
            draft = QuestionDraft()
            revealed = emptySet()
        }
    }

    val hasInput = state.questions.isNotEmpty() || title.isNotBlank() || draft.isEditing || draft.topic.isNotBlank()
    val requestBack = { if (hasInput && !state.accessEnded) showExit = true else onBack() }
    BackHandler(onBack = requestBack)

    if (showExit) {
        AlertDialog(
            onDismissRequest = { showExit = false },
            title = { Text("Kết thúc phiên luyện tập?") },
            text = { Text("Câu hỏi, lượt làm và gợi ý ôn tập của phiên này sẽ bị xoá. Chưa có lưu lịch sử hoặc đồng bộ.") },
            confirmButton = {
                TextButton(onClick = { session.clear(); onBack() }, modifier = Modifier.testTag("practice-confirm-exit")) {
                    Text("Kết thúc phiên")
                }
            },
            dismissButton = { TextButton(onClick = { showExit = false }) { Text("Ở lại") } },
        )
    }
    if (showSubmit) {
        AlertDialog(
            onDismissRequest = { showSubmit = false },
            title = { Text("Nộp lượt làm?") },
            text = { Text("Câu bỏ trống không được điểm và không dùng làm mẫu phân tích chủ đề.") },
            confirmButton = {
                TextButton(onClick = {
                    showSubmit = false
                    runAction(session::submit) { selectedAttempt = state.attempts.last().number }
                }, modifier = Modifier.testTag("practice-confirm-submit")) { Text("Nộp bài") }
            },
            dismissButton = { TextButton(onClick = { showSubmit = false }) { Text("Tiếp tục làm") } },
        )
    }

    val player = state.player
    val phase = if (state.accessEnded) "ended" else if (player != null) "player" else if (state.quizTitle == null) "builder" else "results"
    val listState = rememberLazyListState()
    val snackbar = remember { SnackbarHostState() }
    LaunchedEffect(phase) { listState.scrollToItem(0) }
    LaunchedEffect(error) { error?.let { snackbar.showSnackbar(it) } }
    LaunchedEffect(draft.editingId) {
        if (draft.editingId != null && phase == "builder") {
            listState.animateScrollToItem(2 + state.questions.size)
        }
    }

    Scaffold(
        containerColor = pageContainerColor,
        topBar = { PracticeTopBar(requestBack) },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize().padding(padding).testTag("practice-list"),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Text(course.name, style = MaterialTheme.typography.titleMedium)
                Text(
                    "Phiên cục bộ · Không lưu hoặc đồng bộ. Dữ liệu mất khi rời màn hình, đổi tài khoản hoặc khởi động lại.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            when (phase) {
                "ended" -> item { Text("Phiên đăng nhập đã thay đổi. Quay lại để bắt đầu phiên mới.") }
                "builder" -> {
                    item {
                        Text("Tự tạo và duyệt câu hỏi", style = MaterialTheme.typography.headlineSmall)
                        Text("Thêm câu hỏi thủ công. Kiểm tra lựa chọn và lời giải trước khi bắt đầu.")
                        PracticeField(title, { title = it }, "Tên bộ câu hỏi", "practice-title", PracticeLimits.TITLE)
                    }
                    if (state.questions.isEmpty()) item { Text("Chưa có câu hỏi nào.") }
                    items(state.questions, key = { "draft-${it.id}" }) { q ->
                        Card {
                            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(q.topic, style = MaterialTheme.typography.labelMedium)
                                Text(q.prompt, style = MaterialTheme.typography.titleMedium)
                                q.options.forEachIndexed { index, option ->
                                    Text("${'A' + index}. $option" + if (index == q.correctIndex) " · Đúng" else "")
                                }
                                Text("Lời giải: ${q.explanation}")
                                Row {
                                    TextButton(onClick = { draft = q.toDraft() }, modifier = Modifier.testTag("practice-edit-${q.id}")) { Text("Sửa") }
                                    TextButton(onClick = {
                                        runAction({ session.deleteQuestion(q.id) }) {
                                            if (draft.editingId == q.id) draft = QuestionDraft()
                                        }
                                    }) { Text("Xóa") }
                                }
                            }
                        }
                    }
                    questionForm(
                        draft = draft,
                        onChange = { draft = it; error = null },
                        onSave = {
                            val topic = draft.topic
                            runAction({ session.saveQuestion(draft.input(), draft.editingId) }) {
                                draft = QuestionDraft(topic = topic)
                            }
                        },
                        onCancel = { draft = QuestionDraft(); error = null },
                        error = error,
                    )
                    item {
                        Text("Đã thêm ${state.questions.size} câu hỏi. Không cần AI để làm bài.")
                        if (draft.isEditing) Text("Hãy thêm hoặc bỏ bản nháp đang nhập trước khi bắt đầu.")
                        Button(
                            onClick = { runAction({ session.publishAndStart(title) }) },
                            enabled = state.questions.isNotEmpty() && title.isNotBlank() && !draft.isEditing,
                            modifier = Modifier.fillMaxWidth().testTag("practice-start"),
                        ) { Text("Duyệt và bắt đầu") }
                    }
                }
                "player" -> {
                    checkNotNull(player)
                    item {
                        Text(checkNotNull(state.quizTitle), style = MaterialTheme.typography.headlineSmall)
                        PlayerContent(
                            player, onAnswer = { index -> runAction({ session.answer(index) }) },
                            onVisit = { index -> runAction({ session.visit(index) }) },
                            onMark = { runAction(session::toggleReviewMark) },
                        )
                    }
                    item {
                        Button(
                            onClick = {
                                if (player.answers.size < player.questions.size) showSubmit = true
                                else runAction(session::submit) { selectedAttempt = state.attempts.last().number }
                            },
                            modifier = Modifier.fillMaxWidth().testTag("practice-submit"),
                        ) { Text("Nộp bài") }
                    }
                }
                "results" -> {
                    val attempt = state.attempts.firstOrNull { it.number == selectedAttempt } ?: state.attempts.last()
                    val now = System.currentTimeMillis()
                    val gaps = analyzePracticeGap(state.questions, state.attempts, now)
                    item {
                        Text("Kết quả lượt ${attempt.number}", style = MaterialTheme.typography.headlineSmall)
                        Text(
                            "${attempt.correctCount}/${attempt.outcomes.size} đúng · ${attempt.scorePercent}% · ${attempt.skippedCount} bỏ trống",
                            modifier = Modifier.testTag("practice-score"),
                        )
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(state.attempts, key = { it.number }) { entry ->
                                FilterChip(
                                    selected = entry.number == attempt.number,
                                    onClick = { selectedAttempt = entry.number },
                                    label = { Text("Lượt ${entry.number}") },
                                )
                            }
                        }
                        Text("Lịch sử trong phiên", style = MaterialTheme.typography.labelMedium)
                    }
                    itemsIndexed(attempt.outcomes, key = { _, outcome -> "result-${attempt.number}-${outcome.question.id}" }) { index, outcome ->
                        val q = outcome.question
                        Card {
                            Column(Modifier.padding(12.dp).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text("${index + 1}. ${q.prompt}", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    when {
                                        outcome.isCorrect -> "Đúng"
                                        outcome.selectedIndex == null -> "Bỏ trống"
                                        else -> "Chưa đúng"
                                    },
                                    color = if (outcome.isCorrect) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                                )
                                Text("Bạn chọn: ${outcome.selectedIndex?.let { q.options[it] } ?: "Chưa trả lời"}")
                                Text("Đáp án: ${q.options[q.correctIndex]}")
                                Text("Giải thích: ${q.explanation}")
                            }
                        }
                    }
                    item {
                        HorizontalDivider()
                        Text("Kiến thức theo chủ đề", style = MaterialTheme.typography.headlineSmall)
                        Text("Tính từ các lượt trả lời trong phiên; chưa phải lịch sử trên tài khoản.")
                    }
                    items(gaps, key = { "gap-${it.key}" }) { gap ->
                        Card(Modifier.testTag("practice-gap-${gap.key}")) {
                            Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(gap.title, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    when (gap.status) {
                                        GapStatus.INSUFFICIENT_DATA -> "Thiếu dữ liệu"
                                        GapStatus.WEAK -> "Yếu"
                                        GapStatus.DEVELOPING -> "Đang tiến bộ"
                                        GapStatus.SOLID -> "Vững"
                                    },
                                    style = MaterialTheme.typography.labelLarge,
                                )
                                Text("${gap.sampleCount} lượt trả lời" + (gap.weightedAccuracy?.let { " · $it% có trọng số" } ?: ""))
                                if (gap.status == GapStatus.INSUFFICIENT_DATA) {
                                    Text("Cần thêm tối thiểu ${(3 - gap.sampleCount).coerceAtLeast(0)} lượt trả lời.")
                                }
                                if (gap.status == GapStatus.WEAK) {
                                    Button(
                                        onClick = { runAction({ session.retry(gap.key) }) },
                                        enabled = state.attempts.size < PracticeLimits.MAX_ATTEMPTS,
                                        modifier = Modifier.testTag("practice-retry-${gap.key}"),
                                    ) { Text("Luyện lại chủ đề") }
                                    Text("Gợi ý dành 60 phút ôn lại. Chưa gửi sang Kế hoạch.")
                                }
                            }
                        }
                    }
                    item {
                        OutlinedButton(
                            onClick = { runAction({ session.retry() }) },
                            enabled = state.attempts.size < PracticeLimits.MAX_ATTEMPTS,
                            modifier = Modifier.fillMaxWidth().testTag("practice-retry-all"),
                        ) { Text("Làm lại bộ câu hỏi") }
                        if (state.attempts.size >= PracticeLimits.MAX_ATTEMPTS) Text("Đã đạt giới hạn 30 lượt trong phiên.")
                    }
                    item {
                        HorizontalDivider()
                        Text("Thẻ ôn tập", style = MaterialTheme.typography.headlineSmall)
                        Text("Tạo từ câu chưa đúng hoặc bỏ trống. Thời điểm ôn chỉ là gợi ý trong phiên, không tạo thông báo.")
                        if (state.cards.isEmpty()) Text("Không có câu cần ôn lại.")
                    }
                    items(state.cards, key = { "card-${it.question.id}" }) { card ->
                        Card(Modifier.testTag("practice-card-${card.question.id}")) {
                            Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(card.question.topic, style = MaterialTheme.typography.labelMedium)
                                Text(card.question.prompt, style = MaterialTheme.typography.titleMedium)
                                if (!card.isDue(now)) {
                                    Text("Gợi ý ôn sau ${card.intervalDays} ngày · ${DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT).format(Date(card.nextReviewAt))}")
                                } else if (card.question.id !in revealed) {
                                    OutlinedButton(
                                        onClick = { revealed = revealed + card.question.id },
                                        modifier = Modifier.testTag("practice-reveal-${card.question.id}"),
                                    ) { Text("Lật thẻ") }
                                } else {
                                    Text(card.question.options[card.question.correctIndex], style = MaterialTheme.typography.titleMedium)
                                    Text(card.question.explanation)
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        OutlinedButton(
                                            onClick = { runAction({ session.reviewCard(card.question.id, false) }) { revealed = revealed - card.question.id } },
                                            modifier = Modifier.testTag("practice-review-again-${card.question.id}"),
                                        ) { Text("Cần ôn") }
                                        Button(
                                            onClick = { runAction({ session.reviewCard(card.question.id, true) }) { revealed = revealed - card.question.id } },
                                            modifier = Modifier.testTag("practice-review-known-${card.question.id}"),
                                        ) { Text("Đã nhớ") }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PracticeField(
    value: String,
    onChange: (String) -> Unit,
    label: String,
    tag: String,
    limit: Int,
    singleLine: Boolean = true,
) {
    OutlinedTextField(
        value = value,
        onValueChange = { if (it.length <= limit) onChange(it) },
        label = { Text(label) },
        singleLine = singleLine,
        modifier = Modifier.fillMaxWidth().testTag(tag),
    )
}

private fun LazyListScope.questionForm(
    draft: QuestionDraft,
    onChange: (QuestionDraft) -> Unit,
    onSave: () -> Unit,
    onCancel: () -> Unit,
    error: String?,
) {
    item("form-heading") {
        Text(if (draft.editingId == null) "Câu hỏi mới" else "Chỉnh câu hỏi", style = MaterialTheme.typography.titleMedium)
    }
    item("form-topic") {
        PracticeField(draft.topic, { onChange(draft.copy(topic = it)) }, "Chủ đề", "practice-topic", PracticeLimits.TOPIC)
    }
    item("form-prompt") {
        PracticeField(draft.prompt, { onChange(draft.copy(prompt = it)) }, "Câu hỏi", "practice-prompt", PracticeLimits.PROMPT, false)
    }
    item("form-option-label") { Text("Lựa chọn (ít nhất 2). Chọn nút tròn ở đáp án đúng.") }
    itemsIndexed(draft.options, key = { index, _ -> "form-option-$index" }) { index, option ->
        val choiceLabel = "Đáp án ${'A' + index}"
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            RadioButton(
                selected = draft.correctIndex == index,
                onClick = { onChange(draft.copy(correctIndex = index)) },
                modifier = Modifier.testTag("practice-correct-$index").semantics {
                    contentDescription = "Chọn $choiceLabel là đúng"
                },
            )
            OutlinedTextField(
                value = option,
                onValueChange = { value ->
                    if (value.length <= PracticeLimits.OPTION) onChange(draft.copy(options = draft.options.mapIndexed { i, old -> if (i == index) value else old }))
                },
                label = { Text(choiceLabel + if (index >= 2) " (tùy chọn)" else "") },
                singleLine = true,
                modifier = Modifier.weight(1f).testTag("practice-option-$index"),
            )
        }
    }
    item("form-explanation") {
        PracticeField(draft.explanation, { onChange(draft.copy(explanation = it)) }, "Lời giải", "practice-explanation", PracticeLimits.EXPLANATION, false)
    }
    item("form-actions") {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            error?.let { Text(it, color = MaterialTheme.colorScheme.error, modifier = Modifier.testTag("practice-error")) }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = onSave, modifier = Modifier.testTag("practice-add-question")) {
                    Text(if (draft.editingId == null) "Thêm câu hỏi" else "Cập nhật câu hỏi")
                }
                TextButton(onClick = onCancel) { Text("Bỏ nháp") }
            }
        }
    }
}

@Composable
private fun PlayerContent(player: PracticePlayer, onAnswer: (Int) -> Unit, onVisit: (Int) -> Unit, onMark: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("Câu ${player.index + 1}/${player.questions.size} · ${player.answers.size} đã trả lời", modifier = Modifier.testTag("practice-progress"))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            itemsIndexed(player.questions, key = { _, q -> q.id }) { index, q ->
                FilterChip(
                    selected = index == player.index,
                    onClick = { onVisit(index) },
                    label = { Text("${index + 1}" + (if (q.id in player.marked) " ★" else if (q.id in player.answers) " ✓" else "")) },
                    modifier = Modifier.testTag("practice-visit-$index"),
                )
            }
        }
        Text(player.current.topic, style = MaterialTheme.typography.labelMedium)
        Text(player.current.prompt, style = MaterialTheme.typography.titleLarge)
        player.current.options.forEachIndexed { index, option ->
            Row(
                Modifier.fillMaxWidth()
                    .selectable(
                        selected = player.answers[player.current.id] == index,
                        onClick = { onAnswer(index) }, role = Role.RadioButton,
                    )
                    .testTag("practice-answer-$index"),
            ) {
                RadioButton(selected = player.answers[player.current.id] == index, onClick = null)
                Text(option, modifier = Modifier.padding(12.dp))
            }
        }
        TextButton(onClick = onMark, modifier = Modifier.testTag("practice-mark")) {
            Text(if (player.current.id in player.marked) "Bỏ đánh dấu xem lại" else "Đánh dấu xem lại")
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = { onVisit(player.index - 1) }, enabled = player.index > 0) { Text("Câu trước") }
            Button(onClick = { onVisit(player.index + 1) }, enabled = player.index + 1 < player.questions.size, modifier = Modifier.testTag("practice-next")) {
                Text("Câu tiếp")
            }
        }
    }
}
