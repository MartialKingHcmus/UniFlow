package vn.hcmus.uniflow.feature.project

import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.functions.FirebaseFunctions
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.junit.runner.RunWith
import vn.hcmus.uniflow.BuildConfig
import vn.hcmus.uniflow.MainActivity
import vn.hcmus.uniflow.core.auth.FirebaseAuthRepository
import vn.hcmus.uniflow.feature.project.data.FirebaseProjectRepository
import vn.hcmus.uniflow.feature.project.domain.ProjectBlueprint
import vn.hcmus.uniflow.feature.project.domain.ProjectTemplate
import java.util.UUID
import java.util.concurrent.TimeUnit

@RunWith(AndroidJUnit4::class)
class ProjectAiSdkTest {
    @Test fun sandboxAndroidRepositoryGeneratesAProjectBlueprint() = runBlocking {
        assumeTrue(BuildConfig.USE_SUPABASE_PROJECT_BACKEND && BuildConfig.CLOUD_MOCK_PASSWORD.isNotEmpty())
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val options = FirebaseApp.getInstance().options
        assertEquals("uniflow-test-c5cb2", options.projectId)
        assertEquals("https://qgliufjgjwnldktxftst.supabase.co", BuildConfig.SUPABASE_URL)
        ActivityScenario.launch(MainActivity::class.java).use {
            verifyHostedDraft()
        }
    }

    private suspend fun verifyHostedDraft() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        lateinit var isolated: FirebaseApp
        instrumentation.runOnMainSync {
            isolated = FirebaseApp.initializeApp(
                instrumentation.targetContext.applicationContext,
                FirebaseApp.getInstance().options,
                "project-ai-test-${UUID.randomUUID()}"
            )
        }
        val identity = FirebaseAuthRepository(FirebaseAuth.getInstance(isolated))
        try {
            withTimeout(30_000) { identity.signIn("p1-owner@example.test", BuildConfig.CLOUD_MOCK_PASSWORD) }
            val repository = FirebaseProjectRepository(
                FirebaseFirestore.getInstance(isolated), FirebaseFunctions.getInstance(isolated, BuildConfig.FIREBASE_FUNCTIONS_REGION)
            )
            val deadline = System.currentTimeMillis() + TimeUnit.DAYS.toMillis(10)
            val result = withTimeout(65_000) {
                repository.draftNewProject(mapOf(
                    "title" to "Synthetic lending demo", "teamSize" to 3, "deadlineAt" to deadline,
                    "idea" to "Build a student equipment lending app using fictional data, with inventory and checkout screens.",
                    "context" to "Plan a prototype and a test report.", "clarify" to false, "consent" to true,
                    "templateId" to "scrum", "templateLocale" to "en"
                ))
            }
            val plan = ProjectBlueprint.read(result)
            assertEquals(ProjectTemplate.SCRUM, plan.template)
            assertEquals(2, plan.slots.size)
            assertEquals(2, plan.weeks.size)
            assertEquals(deadline, plan.weeks.last().dueAt)
            assertTrue(plan.ownerRole.isNotBlank())
            assertTrue(plan.weeks.all { it.tasks.size >= 3 && it.tasks.all { task -> task.checklist.isNotEmpty() } })
        } finally {
            identity.signOut()
            isolated.delete()
        }
    }
}
