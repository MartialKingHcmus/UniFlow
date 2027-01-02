package vn.hcmus.uniflow.feature.performance

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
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
import vn.hcmus.uniflow.core.designsystem.theme.UniFlowTheme
import vn.hcmus.uniflow.core.firebase.FirebaseServices
import vn.hcmus.uniflow.core.settings.AppearanceStyle
import vn.hcmus.uniflow.core.settings.LocalUserSettings
import vn.hcmus.uniflow.core.settings.UserSettings
import vn.hcmus.uniflow.feature.performance.data.repository.FirestorePerformanceRepository
import vn.hcmus.uniflow.feature.performance.domain.model.ConductEntry
import vn.hcmus.uniflow.feature.performance.domain.model.Course
import vn.hcmus.uniflow.feature.performance.domain.model.KnowledgeBlock
import vn.hcmus.uniflow.feature.performance.ui.navigation.PerformanceHubScreen

@RunWith(AndroidJUnit4::class)
class PerformanceConductAccountSwitchUiTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun roadmapAndConductStayUidIsolatedAcrossLiveAccountSwitch() {
        assertTrue(FirebaseServices.usesEmulator)
        assertEquals("demo-uniflow", FirebaseServices.projectId)

        val auth = FirebaseServices.auth
        auth.signOut()
        auth.firebaseAuthSettings.setAppVerificationDisabledForTesting(true)

        val uidA = checkNotNull(
            awaitTask(
                auth.createUserWithEmailAndPassword(
                    "ui-v2-a-${UUID.randomUUID()}@example.test",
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
                    repoA.saveConductEntry(
                        ConductEntry(
                            id = "ce_user_a_only",
                            termId = "HK1_2026_2027",
                            criterionId = "c4_2",
                            title = "Hoạt động riêng User A",
                            points = 6.0,
                            createdAtEpochMs = System.currentTimeMillis()
                        )
                    )
                }
            }

            composeRule.setContent {
                CompositionLocalProvider(LocalUserSettings provides UserSettings(appearance = AppearanceStyle.FROSTED)) {
                    UniFlowTheme {
                        PerformanceHubScreen()
                    }
                }
            }

            // User A sees own course on 4.1 Roadmap.
            composeRule.waitUntil(timeoutMillis = 15_000) {
                composeRule.onAllNodesWithText("CSC13009", substring = true).fetchSemanticsNodes().isNotEmpty()
            }

            // User A sees own persisted conduct entry on 4.4 Conduct (no fake seeded entries).
            composeRule.onNodeWithText("Rèn luyện").performScrollTo().performClick()
            composeRule.waitUntil(timeoutMillis = 15_000) {
                composeRule.onAllNodesWithText("Hoạt động riêng User A", substring = true).fetchSemanticsNodes().isNotEmpty()
            }
            composeRule.onNode(hasScrollToNodeAction()).performScrollToNode(hasText("Hoạt động riêng User A", substring = true))
            assertTrue(
                composeRule.onAllNodesWithText("Ngày hội hiến máu tình nguyện (TV5)", substring = true).fetchSemanticsNodes().isEmpty()
            )

            // Switch to User B in the same live Compose session.
            auth.signOut()
            checkNotNull(
                awaitTask(
                    auth.createUserWithEmailAndPassword(
                        "ui-v2-b-${UUID.randomUUID()}@example.test",
                        UUID.randomUUID().toString(),
                    )
                ).user
            )

            // User B must NOT see User A's conduct entry or fake seeded entries.
            composeRule.waitUntil(timeoutMillis = 15_000) {
                composeRule.onAllNodesWithText("Hoạt động riêng User A", substring = true).fetchSemanticsNodes().isEmpty()
            }
            assertTrue(
                composeRule.onAllNodesWithText("Ngày hội hiến máu tình nguyện (TV5)", substring = true).fetchSemanticsNodes().isEmpty()
            )

            // Switch back to 4.1 Roadmap: User B must NOT see User A's course.
            composeRule.waitForIdle()
            composeRule.onNodeWithText("Lộ trình").performScrollTo().performClick()
            composeRule.waitUntil(timeoutMillis = 15_000) {
                composeRule.onAllNodesWithText("Chưa có môn học nào", substring = true).fetchSemanticsNodes().isNotEmpty()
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
