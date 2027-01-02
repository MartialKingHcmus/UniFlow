package vn.hcmus.uniflow.feature.learning.domain.model

import java.util.Locale
import kotlin.math.pow
import kotlin.math.roundToInt

private const val DAY_MS = 86_400_000L

/** Local-only Feature 09 session. Deliberately not a Firestore DTO or a second persistent store. */
data class PracticeQuestionInput(
    val topic: String,
    val prompt: String,
    val options: List<String>,
    val correctIndex: Int,
    val explanation: String,
)

@ConsistentCopyVisibility
data class PracticeQuestion internal constructor(
    val id: Int,
    val topic: String,
    val prompt: String,
    val options: List<String>,
    val correctIndex: Int,
    val explanation: String,
) {
    val topicKey get() = topic.trim().lowercase(Locale.ROOT)
}

object PracticeLimits {
    const val MAX_QUESTIONS = 30
    const val MAX_ATTEMPTS = 30
    const val TITLE = 120
    const val TOPIC = 80
    const val PROMPT = 500
    const val OPTION = 200
    const val EXPLANATION = 500
}

internal fun validatePracticeQuestion(id: Int, input: PracticeQuestionInput): PracticeQuestion {
    val topic = input.topic.trim().replace(Regex("\\s+"), " ")
    val prompt = input.prompt.trim()
    val explanation = input.explanation.trim()
    require(topic.isNotEmpty() && topic.length <= PracticeLimits.TOPIC) { "Nhập chủ đề hợp lệ (tối đa 80 ký tự)." }
    require(prompt.isNotEmpty() && prompt.length <= PracticeLimits.PROMPT) { "Nhập câu hỏi hợp lệ (tối đa 500 ký tự)." }
    require(explanation.isNotEmpty() && explanation.length <= PracticeLimits.EXPLANATION) { "Nhập lời giải (tối đa 500 ký tự)." }
    require(input.options.size in 2..4 && input.correctIndex in input.options.indices) { "Chọn một đáp án đúng." }
    val options = input.options.map(String::trim)
    val nonEmpty = options.withIndex().filter { it.value.isNotEmpty() }
    require(nonEmpty.size >= 2 && nonEmpty.all { it.value.length <= PracticeLimits.OPTION }) {
        "Cần từ 2 đến 4 lựa chọn, mỗi lựa chọn tối đa 200 ký tự."
    }
    require(nonEmpty.map { it.value.lowercase(Locale.ROOT) }.distinct().size == nonEmpty.size) {
        "Các lựa chọn phải khác nhau."
    }
    val correct = nonEmpty.indexOfFirst { it.index == input.correctIndex }
    require(correct >= 0) { "Đáp án đúng không được để trống." }
    return PracticeQuestion(id, topic, prompt, nonEmpty.map { it.value }, correct, explanation)
}

data class QuestionOutcome(val question: PracticeQuestion, val selectedIndex: Int?) {
    val isCorrect get() = selectedIndex == question.correctIndex
}

data class PracticeAttempt(
    val number: Int,
    val answeredAt: Long,
    val outcomes: List<QuestionOutcome>,
) {
    val correctCount get() = outcomes.count { it.isCorrect }
    val skippedCount get() = outcomes.count { it.selectedIndex == null }
    val scorePercent get() = if (outcomes.isEmpty()) 0 else (correctCount * 100.0 / outcomes.size).roundToInt()
}

enum class GapStatus { INSUFFICIENT_DATA, WEAK, DEVELOPING, SOLID }

data class TopicGap(
    val key: String,
    val title: String,
    val sampleCount: Int,
    val weightedAccuracy: Int?,
    val status: GapStatus,
)

/** SCHEMA_V2 §09: count actual answers, not skipped questions; no data is not a weak result. */
fun analyzePracticeGap(
    questions: List<PracticeQuestion>,
    attempts: List<PracticeAttempt>,
    now: Long,
    minSamples: Int = 3,
    halfLifeDays: Double = 14.0,
): List<TopicGap> {
    return questions.distinctBy { it.topicKey }.map { question ->
        val samples = attempts.flatMap { attempt ->
            attempt.outcomes.filter { it.question.topicKey == question.topicKey && it.selectedIndex != null }
                .map { attempt.answeredAt to it.isCorrect }
        }
        val insufficient = TopicGap(question.topicKey, question.topic, samples.size, null, GapStatus.INSUFFICIENT_DATA)
        if (minSamples < 1 || !halfLifeDays.isFinite() || halfLifeDays <= 0 || samples.size < minSamples) {
            return@map insufficient
        }
        var weightSum = 0.0
        var correctWeight = 0.0
        for ((answeredAt, correct) in samples) {
            val daysAgo = ((now.toDouble() - answeredAt.toDouble()) / DAY_MS).coerceAtLeast(0.0)
            val weight = 0.5.pow(daysAgo / halfLifeDays)
            weightSum += weight
            if (correct) correctWeight += weight
        }
        if (!weightSum.isFinite() || weightSum <= 0.0) return@map insufficient
        val accuracy = (correctWeight / weightSum).coerceIn(0.0, 1.0)
        val status = when {
            accuracy < 0.55 -> GapStatus.WEAK
            accuracy < 0.80 -> GapStatus.DEVELOPING
            else -> GapStatus.SOLID
        }
        TopicGap(question.topicKey, question.topic, samples.size, (accuracy * 100).roundToInt(), status)
    }
}

/** Next-review suggestion only; not an alarm, persistent SRS queue or TV1 work item. */
data class PracticeCard(val question: PracticeQuestion, val intervalDays: Int, val nextReviewAt: Long) {
    fun isDue(now: Long) = nextReviewAt <= now

    fun review(remembered: Boolean, now: Long): PracticeCard {
        require(isDue(now)) { "Chưa đến thời điểm ôn lại." }
        val interval = when {
            !remembered -> 1
            intervalDays <= 1 -> 3
            else -> (intervalDays.coerceAtMost(30) * 2).coerceAtMost(30)
        }
        val duration = interval * DAY_MS
        return copy(intervalDays = interval, nextReviewAt = now.coerceAtMost(Long.MAX_VALUE - duration) + duration)
    }
}

data class PracticePlayer(
    val questions: List<PracticeQuestion>,
    val index: Int = 0,
    val answers: Map<Int, Int> = emptyMap(),
    val marked: Set<Int> = emptySet(),
) {
    val current get() = questions[index]
}

data class PracticeState(
    val questions: List<PracticeQuestion> = emptyList(),
    val quizTitle: String? = null,
    val player: PracticePlayer? = null,
    val attempts: List<PracticeAttempt> = emptyList(),
    val cards: List<PracticeCard> = emptyList(),
    val accessEnded: Boolean = false,
)

/**
 * One bounded private study session for a canonical course. No SavedStateHandle, account data
 * cache, Firebase writes, fake persistence or cross-feature mutations. Every mutation and
 * snapshot checks the live UID; disposing invalidates the instance even if the UID later matches.
 */
class ManualPracticeSession(
    val ownerUid: String,
    val courseId: String,
    private val currentUid: () -> String?,
    private val now: () -> Long = System::currentTimeMillis,
) {
    init {
        require(ownerUid.isNotBlank() && courseId.isNotBlank())
    }

    private var state = PracticeState()
    private var nextId = 1
    private var closed = false

    fun clear() {
        closed = true
        state = PracticeState(accessEnded = true)
    }

    fun snapshot(): PracticeState {
        if (closed || currentUid() != ownerUid) clear()
        return state
    }

    private fun change(block: (PracticeState) -> PracticeState): Result<Unit> {
        val before = snapshot()
        if (before.accessEnded) return Result.failure(IllegalStateException("Phiên đăng nhập đã thay đổi."))
        return runCatching {
            state = block(before)
            check(!snapshot().accessEnded) { "Phiên đăng nhập đã thay đổi." }
        }
    }

    fun saveQuestion(input: PracticeQuestionInput, questionId: Int? = null): Result<Unit> = change { before ->
        check(before.quizTitle == null) { "Bộ câu hỏi đã được duyệt." }
        val id = questionId ?: nextId
        check(questionId == null || before.questions.any { it.id == id }) { "Câu hỏi không tồn tại." }
        check(questionId != null || before.questions.size < PracticeLimits.MAX_QUESTIONS) { "Tối đa 30 câu mỗi phiên." }
        val question = validatePracticeQuestion(id, input)
        val list = if (questionId == null) before.questions + question else
            before.questions.map { if (it.id == id) question else it }
        if (questionId == null) nextId++
        before.copy(questions = list)
    }

    fun deleteQuestion(id: Int): Result<Unit> = change { before ->
        check(before.quizTitle == null) { "Bộ câu hỏi đã được duyệt." }
        before.copy(questions = before.questions.filterNot { it.id == id })
    }

    fun publishAndStart(title: String): Result<Unit> = change { before ->
        check(before.quizTitle == null) { "Bộ câu hỏi đã được duyệt." }
        val cleanTitle = title.trim()
        require(cleanTitle.isNotEmpty() && cleanTitle.length <= PracticeLimits.TITLE) { "Nhập tên bộ câu hỏi (tối đa 120 ký tự)." }
        require(before.questions.isNotEmpty()) { "Hãy thêm và duyệt ít nhất một câu hỏi." }
        before.copy(quizTitle = cleanTitle, player = PracticePlayer(before.questions))
    }

    fun answer(index: Int): Result<Unit> = change { before ->
        val player = checkNotNull(before.player) { "Không có lượt làm đang diễn ra." }
        require(index in player.current.options.indices) { "Lựa chọn không hợp lệ." }
        before.copy(player = player.copy(answers = player.answers + (player.current.id to index)))
    }

    fun visit(index: Int): Result<Unit> = change { before ->
        val player = checkNotNull(before.player) { "Không có lượt làm đang diễn ra." }
        require(index in player.questions.indices) { "Câu hỏi không tồn tại." }
        before.copy(player = player.copy(index = index))
    }

    fun toggleReviewMark(): Result<Unit> = change { before ->
        val player = checkNotNull(before.player) { "Không có lượt làm đang diễn ra." }
        val id = player.current.id
        val marks = if (id in player.marked) player.marked - id else player.marked + id
        before.copy(player = player.copy(marked = marks))
    }

    fun submit(): Result<Unit> = change { before ->
        val player = checkNotNull(before.player) { "Không có lượt làm đang diễn ra." }
        check(before.attempts.size < PracticeLimits.MAX_ATTEMPTS) { "Đã đạt giới hạn 30 lượt làm trong phiên." }
        val at = now()
        val attempt = PracticeAttempt(before.attempts.size + 1, at, player.questions.map {
            QuestionOutcome(it, player.answers[it.id])
        })
        val existing = before.cards.map { it.question.id }.toSet()
        val cards = attempt.outcomes.filter { !it.isCorrect && it.question.id !in existing }
            .map { PracticeCard(it.question, 0, at) }
        before.copy(player = null, attempts = before.attempts + attempt, cards = before.cards + cards)
    }

    fun retry(topicKey: String? = null): Result<Unit> = change { before ->
        check(before.player == null && before.attempts.isNotEmpty()) { "Hãy hoàn thành lượt làm trước." }
        check(before.attempts.size < PracticeLimits.MAX_ATTEMPTS) { "Đã đạt giới hạn 30 lượt làm trong phiên." }
        if (topicKey != null) {
            require(analyzePracticeGap(before.questions, before.attempts, now()).any {
                it.key == topicKey && it.status == GapStatus.WEAK
            }) { "Chủ đề chưa đủ căn cứ để luyện lại riêng." }
        }
        val selected = before.questions.filter { topicKey == null || it.topicKey == topicKey }
        check(selected.isNotEmpty()) { "Không có câu hỏi." }
        before.copy(player = PracticePlayer(selected))
    }

    fun reviewCard(questionId: Int, remembered: Boolean): Result<Unit> = change { before ->
        check(before.player == null && before.attempts.isNotEmpty()) { "Hãy hoàn thành lượt làm trước." }
        val card = before.cards.firstOrNull { it.question.id == questionId }
            ?: error("Thẻ ôn không tồn tại.")
        val updated = card.review(remembered, now())
        before.copy(cards = before.cards.map { if (it.question.id == questionId) updated else it })
    }
}
