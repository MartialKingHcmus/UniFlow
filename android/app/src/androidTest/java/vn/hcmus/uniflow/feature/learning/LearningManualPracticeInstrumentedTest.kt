package vn.hcmus.uniflow.feature.learning

import android.graphics.Bitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextReplacement
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Source
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import vn.hcmus.uniflow.MainActivity
import vn.hcmus.uniflow.core.auth.SessionState
import vn.hcmus.uniflow.core.firebase.FirebaseServices
import vn.hcmus.uniflow.feature.learning.data.datasource.remote.awaitLearning
import java.util.UUID

/** Real MainActivity + demo Auth/Firestore Course contract, no Quiz persistence or AI. */
@RunWith(AndroidJUnit4::class)
class LearningManualPracticeInstrumentedTest {
    @get:Rule val ui = createEmptyComposeRule()
    private val auth get() = FirebaseServices.auth
    private val db get() = FirebaseServices.firestore
    private val context get() = InstrumentationRegistry.getInstrumentation().targetContext
    private val args get() = InstrumentationRegistry.getArguments()
    private val courseId = "manual-practice-course"

    @Test
    fun manualPracticeGapRetryCardsAndSessionIsolation() = runBlocking {
        withTimeout(480_000) {
            check(FirebaseServices.usesEmulator && FirebaseServices.projectId == "demo-uniflow")
            try {
                val uidA = createOwner("Môn luyện tập A")
                val collections = listOf("quizzes", "quizAttempts", "flashcards")
                for (collection in collections) {
                    val record = db.document("users/$uidA/$collection/test-denied")
                    assertPermissionDenied { record.set(mapOf("courseId" to courseId)).awaitLearning() }
                    assertPermissionDenied { record.get(Source.SERVER).awaitLearning() }
                }
                ActivityScenario.launch(MainActivity::class.java).use {
                    openPractice("Môn luyện tập A")
                    replace("practice-title", "Bộ câu hỏi cá nhân A")
                    addQuestion("A", "Kiến thức A")
                    addQuestion("B", "Kiến thức B1")
                    addQuestion("B", "Kiến thức B2")
                    addQuestion("B", "Kiến thức B3")
                    replace("practice-prompt", "Nháp chưa thêm")
                    assertPracticeDockHidden()
                    cancelPracticeExit()
                    reveal("practice-prompt")
                    ui.onNodeWithTag("practice-prompt").assertTextContains("Nháp chưa thêm")
                    reveal("practice-title")
                    ui.onNodeWithTag("practice-title").assertTextContains("Bộ câu hỏi cá nhân A")
                    reveal("practice-edit-1")
                    ui.onNodeWithTag("practice-edit-1").assertExists()
                    reveal("practice-add-question")
                    ui.onNodeWithText("Bỏ nháp").performClick()
                    reveal("practice-title")
                    capture("tv2-09-practice-builder.png")
                    click("practice-start")

                    // The authenticated course has loaded. Core practice runs without network.
                    db.disableNetwork().awaitLearning()
                    awaitText("Câu 1/4 · 0 đã trả lời")
                    click("practice-answer-1")
                    click("practice-mark")
                    assertPracticeDockHidden()
                    cancelPracticeExit()
                    reveal("practice-progress")
                    ui.onNodeWithText("Câu 1/4 · 1 đã trả lời").assertExists()
                    reveal("practice-mark")
                    ui.onNodeWithText("Bỏ đánh dấu xem lại").assertExists()
                    click("practice-next")
                    click("practice-answer-0")
                    click("practice-next")
                    click("practice-answer-1")
                    click("practice-next")
                    click("practice-answer-1")
                    reveal("practice-progress")
                    capture("tv2-09-practice-player.png")
                    click("practice-submit")
                    reveal("practice-score")
                    ui.onNodeWithText("1/4 đúng · 25% · 0 bỏ trống").assertExists()
                    capture("tv2-09-practice-result.png")
                    reveal("practice-gap-a")
                    ui.onNodeWithText("Thiếu dữ liệu").assertExists()
                    reveal("practice-gap-b")
                    ui.onNodeWithText("Yếu").assertExists()
                    ui.onNodeWithText("3 lượt trả lời · 33% có trọng số").assertExists()
                    capture("tv2-09-practice-gap.png")

                    click("practice-retry-b")
                    awaitText("Câu 1/3 · 0 đã trả lời")
                    repeat(3) { index ->
                        click("practice-answer-0")
                        if (index != 2) click("practice-next")
                    }
                    click("practice-submit")
                    reveal("practice-score")
                    ui.onNodeWithText("3/3 đúng · 100% · 0 bỏ trống").assertExists()
                    reveal("practice-gap-b")
                    ui.onNodeWithText("Đang tiến bộ").assertExists()
                    ui.onNodeWithText("6 lượt trả lời · 67% có trọng số").assertExists()
                    capture("tv2-09-practice-retry.png")

                    click("practice-reveal-1")
                    reveal("practice-review-known-1")
                    capture("tv2-09-practice-card.png")
                    click("practice-review-known-1")
                    reveal("practice-card-1")
                    ui.onNodeWithText("Gợi ý ôn sau 3 ngày", substring = true).assertExists()
                    capture("tv2-09-practice-card-schedule.png")
                    db.enableNetwork().awaitLearning()

                    // Leaving is explicit and discards private state, including history.
                    assertPracticeDockHidden()
                    ui.onNodeWithTag("practice-back").performClick()
                    ui.onNodeWithText("Kết thúc phiên luyện tập?").assertExists()
                    ui.onNodeWithTag("practice-confirm-exit").performClick()
                    awaitTag("learning-open-practice")
                    assertDockVisible()
                    capture("tv2-09-practice-return-library.png")
                    ui.onNodeWithTag("learning-open-practice").performClick()
                    awaitText("Chưa có câu hỏi nào.")
                    assertPracticeDockHidden()
                    ui.onNodeWithText("Bộ câu hỏi cá nhân A").assertDoesNotExist()
                    replace("practice-title", "Bản nháp riêng A")
                    // Switch real Auth accounts with a private draft still open in MainActivity.
                    val uidB = createOwner("Môn luyện tập B")
                    assertNotEquals(uidA, uidB)
                    for (collection in collections) {
                        assertPermissionDenied {
                            db.document("users/$uidA/$collection/test-denied").get(Source.SERVER).awaitLearning()
                        }
                    }
                    openPractice("Môn luyện tập B")
                    awaitText("Chưa có câu hỏi nào.")
                    ui.onNodeWithText("Bản nháp riêng A").assertDoesNotExist()
                    ui.onNodeWithText("Bộ câu hỏi cá nhân A").assertDoesNotExist()
                    capture("tv2-09-practice-isolation.png")
                }
            } finally {
                db.enableNetwork().awaitLearning()
                auth.signOut()
            }
        }
    }

    private suspend fun createOwner(name: String): String {
        auth.signOut()
        val user = checkNotNull(auth.createUserWithEmailAndPassword(
            "${UUID.randomUUID()}@example.test", UUID.randomUUID().toString(),
        ).awaitLearning().user)
        val uid = user.uid
        FirebaseServices.sessionCoordinator.state.first { it is SessionState.SignedIn && it.uid == uid }
        db.document("users/$uid/semesters/practice-term").set(mapOf("label" to "Học kỳ luyện tập")).awaitLearning()
        db.document("users/$uid/courses/$courseId").set(mapOf(
            "semesterId" to "practice-term", "courseName" to name, "courseCode" to "P09",
        )).awaitLearning()
        return uid
    }

    private suspend fun assertPermissionDenied(action: suspend () -> Any?) {
        val failure = runCatching { action() }.exceptionOrNull()
        assertTrue("Expected default-deny of unimplemented Feature 09 persistence", failure is FirebaseFirestoreException)
        assertEquals(FirebaseFirestoreException.Code.PERMISSION_DENIED, (failure as FirebaseFirestoreException).code)
    }

    private fun openPractice(courseName: String) {
        awaitTag("nav-learning")
        ui.onNodeWithTag("nav-learning").performClick()
        awaitText(courseName)
        ui.onNodeWithText(courseName).performClick()
        awaitTag("learning-open-practice")
        assertDockVisible()
        ui.onNodeWithTag("learning-open-practice").performClick()
        awaitText("Tự tạo và duyệt câu hỏi")
        assertPracticeDockHidden()
    }

    private val dockRoutes = listOf("academic", "learning", "project", "performance", "career")

    private fun assertPracticeDockHidden() {
        ui.waitForIdle()
        // Includes reselecting the current Learning tab: it must not even be a selectable node.
        dockRoutes.forEach { route ->
            ui.onNodeWithTag("nav-$route", useUnmergedTree = true).assertDoesNotExist()
        }
    }

    private fun assertDockVisible() {
        ui.waitForIdle()
        dockRoutes.forEach { route ->
            ui.onNodeWithTag("nav-$route", useUnmergedTree = true).assertExists()
        }
    }

    private fun cancelPracticeExit() {
        ui.onNodeWithTag("practice-back").performClick()
        ui.onNodeWithText("Kết thúc phiên luyện tập?").assertExists()
        ui.onNodeWithText("Ở lại").performClick()
        ui.onNodeWithText("Kết thúc phiên luyện tập?").assertDoesNotExist()
        assertPracticeDockHidden()
    }

    private fun addQuestion(topic: String, prompt: String) {
        replace("practice-topic", topic)
        replace("practice-prompt", prompt)
        replace("practice-option-0", "Đáp án đúng")
        replace("practice-option-1", "Đáp án sai")
        replace("practice-explanation", "Lời giải cho $prompt.")
        click("practice-add-question")
    }

    private fun awaitText(text: String) =
        ui.waitUntil(30_000) { ui.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty() }

    private fun awaitTag(tag: String) =
        ui.waitUntil(30_000) { ui.onAllNodesWithTag(tag).fetchSemanticsNodes().isNotEmpty() }

    private fun reveal(tag: String) {
        ui.onNodeWithTag("practice-list").performScrollToNode(hasTestTag(tag))
        ui.onNodeWithTag(tag).performScrollTo()
    }

    private fun replace(tag: String, value: String) {
        reveal(tag)
        ui.onNodeWithTag(tag).performTextReplacement(value)
    }

    private fun click(tag: String) {
        reveal(tag)
        ui.onNodeWithTag(tag).assertIsEnabled().performClick()
    }

    private fun capture(name: String) {
        if (args.getString("captureEvidence") != "true") return
        ui.waitForIdle()
        val bitmap = ui.onRoot().captureToImage().asAndroidBitmap()
        try {
            context.openFileOutput(name, 0).use { check(bitmap.compress(Bitmap.CompressFormat.PNG, 100, it)) }
        } finally {
            bitmap.recycle()
        }
    }
}
