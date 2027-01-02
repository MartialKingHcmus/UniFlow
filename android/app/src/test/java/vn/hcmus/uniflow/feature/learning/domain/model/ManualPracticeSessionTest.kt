package vn.hcmus.uniflow.feature.learning.domain.model

import org.junit.Assert.*
import org.junit.Test

class ManualPracticeSessionTest {
    private val day = 86_400_000L
    private val time = 100 * day
    private fun input(topic: String = "Đồ thị", prompt: String = "Câu hỏi", correctIndex: Int = 0) =
        PracticeQuestionInput(topic, prompt, listOf("Đúng", "Sai", "", ""), correctIndex, "Lời giải")

    private fun question(id: Int, topic: String = "Đồ thị") = validatePracticeQuestion(id, input(topic, "Câu $id"))
    private fun attempt(number: Int, time: Long, vararg outcomes: QuestionOutcome) =
        PracticeAttempt(number, time, outcomes.toList())

    @Test
    fun validatesManualDraftBeforePublishAndKeepsDataOnInvalidEdits() {
        val session = ManualPracticeSession("a", "course", { "a" })
        assertTrue(session.publishAndStart("Bộ đề").isFailure)
        assertTrue(session.saveQuestion(input(topic = " ")).isFailure)
        assertTrue(session.saveQuestion(input().copy(explanation = "")).isFailure)
        assertTrue(session.saveQuestion(input().copy(options = listOf("A", "a"))).isFailure)
        assertTrue(session.saveQuestion(input(correctIndex = 2)).isFailure)
        assertTrue(session.saveQuestion(input().copy(prompt = "x".repeat(PracticeLimits.PROMPT + 1))).isFailure)
        assertTrue(session.saveQuestion(input().copy(options = listOf("A", "", "B", ""), correctIndex = 2)).isSuccess)
        val saved = session.snapshot().questions.single()
        assertEquals(listOf("A", "B"), saved.options)
        assertEquals(1, saved.correctIndex)
        assertTrue(session.saveQuestion(input(topic = ""), saved.id).isFailure)
        assertEquals(saved, session.snapshot().questions.single())
        assertTrue(session.saveQuestion(input(prompt = "Đã sửa"), saved.id).isSuccess)
        assertEquals("Đã sửa", session.snapshot().questions.single().prompt)
        assertTrue(session.publishAndStart("").isFailure)
        assertTrue(session.publishAndStart("Bộ đề").isSuccess)
        assertTrue(session.saveQuestion(input()).isFailure)
        assertTrue(session.deleteQuestion(saved.id).isFailure)
    }

    @Test
    fun scoresExactChoicesSkippedAndMarksAndPreventsDuplicateSubmit() {
        val session = ManualPracticeSession("a", "course", { "a" }, { time })
        repeat(3) { session.saveQuestion(input("A", "Câu $it")).getOrThrow() }
        session.publishAndStart("Bộ đề").getOrThrow()
        assertTrue(session.answer(99).isFailure)
        session.answer(0).getOrThrow()
        session.toggleReviewMark().getOrThrow()
        session.visit(1).getOrThrow()
        session.answer(1).getOrThrow()
        session.visit(0).getOrThrow()
        assertEquals(setOf(1), session.snapshot().player?.marked)
        assertEquals(0, session.snapshot().player?.answers?.get(1))
        session.submit().getOrThrow()
        assertTrue(session.submit().isFailure)
        val result = session.snapshot().attempts.single()
        assertEquals(1, result.correctCount)
        assertEquals(1, result.skippedCount)
        assertEquals(33, result.scorePercent)
        assertEquals(listOf(0, 1, null), result.outcomes.map { it.selectedIndex })
        assertEquals(listOf(2, 3), session.snapshot().cards.map { it.question.id })
        assertEquals(time, result.answeredAt)
        assertEquals(GapStatus.INSUFFICIENT_DATA, analyzePracticeGap(session.snapshot().questions, listOf(result), time).single().status)
    }

    @Test
    fun reportsUnknownForNoOrTooFewSamplesAndRetriesOnlyWeakTopic() {
        val session = ManualPracticeSession("a", "course", { "a" }, { time })
        session.saveQuestion(input("A", "A1")).getOrThrow()
        repeat(5) { session.saveQuestion(input(if (it % 2 == 0) "B" else " b ", "B$it")).getOrThrow() }
        session.saveQuestion(input("C", "C1")).getOrThrow()
        session.publishAndStart("Bộ đề").getOrThrow()
        repeat(6) { index ->
            session.visit(index).getOrThrow()
            session.answer(if (index == 1 || index == 2) 0 else 1).getOrThrow()
        }
        session.submit().getOrThrow()
        val s = session.snapshot()
        val gaps = analyzePracticeGap(s.questions, s.attempts, time).associateBy { it.key }
        assertEquals(TopicGap("a", "A", 1, null, GapStatus.INSUFFICIENT_DATA), gaps.getValue("a"))
        assertEquals(TopicGap("b", "B", 5, 40, GapStatus.WEAK), gaps.getValue("b"))
        assertEquals(TopicGap("c", "C", 0, null, GapStatus.INSUFFICIENT_DATA), gaps.getValue("c"))
        assertTrue(session.retry("a").isFailure)
        session.retry("b").getOrThrow()
        assertEquals(5, session.snapshot().player?.questions?.size)
        assertTrue(session.snapshot().player!!.questions.all { it.topicKey == "b" })
        assertTrue(session.retry("b").isFailure)
        repeat(5) { index -> session.visit(index).getOrThrow(); session.answer(0).getOrThrow() }
        session.submit().getOrThrow()
        val updated = session.snapshot()
        assertEquals(2, updated.attempts.size)
        assertEquals(5, updated.attempts.last().correctCount)
        assertEquals(GapStatus.DEVELOPING, analyzePracticeGap(updated.questions, updated.attempts, time).first { it.key == "b" }.status)
        assertEquals(s.cards.map { it.question.id }, updated.cards.map { it.question.id }) // no duplicate cards
    }

    @Test
    fun gapUsesFourteenDayRecencyAndClampsFutureTimestamp() {
        val q = question(1)
        val old = attempt(1, time - 30 * day, QuestionOutcome(q, 1), QuestionOutcome(q, 1))
        val near = attempt(2, time, QuestionOutcome(q, 0), QuestionOutcome(q, 0), QuestionOutcome(q, 0))
        val report = analyzePracticeGap(listOf(q), listOf(old, near), time).single()
        assertEquals(5, report.sampleCount)
        assertEquals(87, report.weightedAccuracy)
        assertEquals(GapStatus.SOLID, report.status)
        val future = attempt(2, time + day, *near.outcomes.toTypedArray())
        assertEquals(report, analyzePracticeGap(listOf(q), listOf(old, future), time).single())
    }

    @Test
    fun gapUsesUnroundedThresholdsAndRejectsBadPolicyOrWeightUnderflow() {
        val q = question(1)
        fun accuracy(correct: Int, total: Int) = analyzePracticeGap(
            listOf(q), listOf(attempt(1, time, *List(total) { QuestionOutcome(q, if (it < correct) 0 else 1) }.toTypedArray())), time,
        ).single()
        assertEquals(GapStatus.WEAK, accuracy(54, 100).status)
        assertEquals(GapStatus.DEVELOPING, accuracy(55, 100).status)
        assertEquals(GapStatus.DEVELOPING, accuracy(79, 100).status)
        assertEquals(GapStatus.SOLID, accuracy(80, 100).status)
        val history = listOf(attempt(1, time - day, *List(3) { QuestionOutcome(q, 0) }.toTypedArray()))
        for (halfLife in listOf(0.0, -1.0, Double.NaN, Double.POSITIVE_INFINITY, 1e-300)) {
            val invalid = analyzePracticeGap(listOf(q), history, time, halfLifeDays = halfLife).single()
            assertEquals(GapStatus.INSUFFICIENT_DATA, invalid.status)
            assertNull(invalid.weightedAccuracy)
        }
        assertEquals(GapStatus.INSUFFICIENT_DATA, analyzePracticeGap(listOf(q), history, time, minSamples = 0).single().status)
    }

    @Test
    fun flashcardSuggestionsHaveDueGuardAndNeverCreateDuplicateOnRetry() {
        var now = time
        val session = ManualPracticeSession("a", "course", { "a" }, { now })
        session.saveQuestion(input()).getOrThrow()
        session.publishAndStart("Bộ đề").getOrThrow()
        session.answer(1).getOrThrow()
        session.submit().getOrThrow()
        val card = session.snapshot().cards.single()
        assertTrue(card.isDue(now))
        session.reviewCard(card.question.id, false).getOrThrow()
        assertEquals(1, session.snapshot().cards.single().intervalDays)
        assertEquals(time + day, session.snapshot().cards.single().nextReviewAt)
        assertTrue(session.reviewCard(card.question.id, true).isFailure)
        now += day
        session.reviewCard(card.question.id, true).getOrThrow()
        assertEquals(3, session.snapshot().cards.single().intervalDays)
        assertEquals(time + 4 * day, session.snapshot().cards.single().nextReviewAt)
        val scheduled = session.snapshot().cards.single()
        session.retry().getOrThrow()
        session.answer(1).getOrThrow()
        session.submit().getOrThrow()
        assertEquals(scheduled, session.snapshot().cards.single())
        assertEquals(30, card.copy(intervalDays = 30).review(true, now).intervalDays)
    }

    @Test
    fun closesOnAccountSwitchAndCannotResurrectOrRetainQuestions() {
        var uid: String? = "a"
        val session = ManualPracticeSession("a", "real-course", { uid })
        session.saveQuestion(input(prompt = "Private A")).getOrThrow()
        session.publishAndStart("Private quiz").getOrThrow()
        uid = "b"
        assertTrue(session.answer(0).isFailure)
        assertTrue(session.snapshot().accessEnded)
        assertTrue(session.snapshot().questions.isEmpty())
        assertNull(session.snapshot().player)
        uid = "a"
        assertTrue(session.snapshot().accessEnded)
        val second = ManualPracticeSession("a", "real-course", { uid })
        assertTrue(second.snapshot().questions.isEmpty())
        second.saveQuestion(input()).getOrThrow()
        second.clear()
        assertTrue(second.snapshot().questions.isEmpty())
        assertTrue(second.publishAndStart("Bộ đề").isFailure)
    }

    @Test
    fun sessionBoundsQuestionsAndAttempts() {
        val session = ManualPracticeSession("a", "course", { "a" }, { time })
        repeat(PracticeLimits.MAX_QUESTIONS) { session.saveQuestion(input(prompt = "Câu $it")).getOrThrow() }
        assertTrue(session.saveQuestion(input()).isFailure)
        session.publishAndStart("Bộ đề").getOrThrow()
        repeat(PracticeLimits.MAX_ATTEMPTS) { index ->
            session.submit().getOrThrow()
            if (index < PracticeLimits.MAX_ATTEMPTS - 1) session.retry().getOrThrow()
        }
        assertEquals(PracticeLimits.MAX_ATTEMPTS, session.snapshot().attempts.size)
        assertTrue(session.retry().isFailure)
        assertEquals(PracticeLimits.MAX_QUESTIONS, session.snapshot().cards.size)
    }
}
