package vn.hcmus.uniflow.feature.performance

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.printToString
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.android.gms.tasks.Task
import com.google.android.gms.tasks.Tasks
import java.util.UUID
import java.util.concurrent.ExecutionException
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import vn.hcmus.uniflow.core.firebase.FirebaseServices
import vn.hcmus.uniflow.feature.performance.data.repository.FirestorePerformanceRepository
import vn.hcmus.uniflow.feature.performance.domain.model.Course
import vn.hcmus.uniflow.feature.performance.domain.model.KnowledgeBlock
import vn.hcmus.uniflow.feature.performance.ui.navigation.PerformanceHubScreen

@RunWith(AndroidJUnit4::class)
class PerformanceConductAccountSwitchUiTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun conductTabIsUidScopedDisabledWithoutFakeDataAcrossAccountSwitch() {
        assertTrue(FirebaseServices.usesEmulator)
        assertEquals("demo-uniflow", FirebaseServices.projectId)

        val auth = FirebaseServices.auth
        auth.signOut()
        auth.firebaseAuthSettings.setAppVerificationDisabledForTesting(true)

        val uidA = checkNotNull(
            awaitTask(
                auth.createUserWithEmailAndPassword(
                    "ui-a-${UUID.randomUUID()}@example.test",
                    UUID.randomUUID().toString(),
                )
            ).user
        ).uid

        try {
            runBlocking {
                val repoA = FirestorePerformanceRepository(
                    db = FirebaseServices.firestore,
                    auth = FirebaseServices.authRepository,
                    ownerUid = uidA,
                )
                assertTrue(
                    withTimeout(30_000) {
                        repoA.addCourse(
                            Course(
                                id = "c_csc13009",
                                code = "CSC13009",
                                name = "MAD User A",
                                credits = 4,
                                semester = "HK1_2026_2027",
                                semesterNumber = 5,
                                isRequired = true,
                                knowledgeBlock = KnowledgeBlock.SPECIALIZED,
                            )
                        )
                    }
                )
            }

            composeRule.setContent {
                MaterialTheme {
                    PerformanceHubScreen()
                }
            }

            // User A sees own course on 4.1 Roadmap.
            composeRule.waitUntil(timeoutMillis = 15_000) {
                composeRule.onAllNodesWithText("CSC13009", substring = true).fetchSemanticsNodes().isNotEmpty()
            }

            // On 4.4 Conduct, User A sees honest unsupported message, disabled action, and NO fake singleton records.
            composeRule.onNodeWithText("4.4 Rèn luyện").performScrollTo().performClick()
            composeRule.waitUntil(timeoutMillis = 10_000) {
                composeRule.onAllNodesWithText("chưa hỗ trợ", substring = true).fetchSemanticsNodes().isNotEmpty()
            }
            composeRule.onNodeWithText("Tạo phiếu rèn luyện mẫu").assertIsNotEnabled()
            assertTrue(
                composeRule.onAllNodesWithText("HK1_2026_2027", substring = true).fetchSemanticsNodes().isEmpty()
            )
            assertTrue(
                composeRule.onAllNodesWithText("Đã lưu điểm rèn luyện", substring = true).fetchSemanticsNodes().isEmpty()
            )

            // Switch to User B in the same live Compose session.
            auth.signOut()
            checkNotNull(
                awaitTask(
                    auth.createUserWithEmailAndPassword(
                        "ui-b-${UUID.randomUUID()}@example.test",
                        UUID.randomUUID().toString(),
                    )
                ).user
            )

            // User B must NOT see any fake conduct data and button stays disabled.
            composeRule.waitUntil(timeoutMillis = 10_000) {
                composeRule.onAllNodesWithText("chưa hỗ trợ", substring = true).fetchSemanticsNodes().isNotEmpty()
            }
            composeRule.onNodeWithText("Tạo phiếu rèn luyện mẫu").assertIsNotEnabled()
            assertTrue(
                composeRule.onAllNodesWithText("HK1_2026_2027", substring = true).fetchSemanticsNodes().isEmpty()
            )

            // Switch back to 4.1 Roadmap: User B must NOT see User A's course.
            composeRule.waitForIdle()
            composeRule.onNodeWithText("4.1 Lộ trình").performScrollTo().performClick()
            try {
                composeRule.waitUntil(timeoutMillis = 15_000) {
                    composeRule.onAllNodesWithText("Chưa có môn học nào", substring = true).fetchSemanticsNodes().isNotEmpty()
                }
            } catch (t: Throwable) {
                throw AssertionError(
                    "Expected empty roadmap for User B. Tree:\n${composeRule.onRoot(useUnmergedTree = true).printToString()}",
                    t
                )
            }
            assertTrue(
                composeRule.onAllNodesWithText("CSC13009", substring = true).fetchSemanticsNodes().isEmpty()
            )
        } finally {
            auth.signOut()
        }
    }

    private fun <T> awaitTask(task: Task<T>, timeoutSec: Long = 20L): T {
        return try {
            Tasks.await(task, timeoutSec, TimeUnit.SECONDS)
        } catch (e: ExecutionException) {
            throw e.cause ?: e
        }
    }
}
