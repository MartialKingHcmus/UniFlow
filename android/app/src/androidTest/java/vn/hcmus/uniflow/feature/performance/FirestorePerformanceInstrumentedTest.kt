package vn.hcmus.uniflow.feature.performance

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.android.gms.tasks.Task
import com.google.android.gms.tasks.Tasks
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Source
import java.net.InetSocketAddress
import java.net.Socket
import java.util.UUID
import java.util.concurrent.ExecutionException
import java.util.concurrent.TimeUnit
import java.util.concurrent.TimeoutException
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import org.junit.runner.RunWith
import vn.hcmus.uniflow.core.firebase.FirebaseServices
import vn.hcmus.uniflow.core.firebase.FirestoreCourseRepository
import vn.hcmus.uniflow.core.firebase.FirestoreSemesterRepository
import vn.hcmus.uniflow.feature.performance.data.repository.FirestorePerformanceRepository
import vn.hcmus.uniflow.feature.performance.domain.model.Course
import vn.hcmus.uniflow.feature.performance.domain.model.KnowledgeBlock
import vn.hcmus.uniflow.feature.performance.domain.usecase.AssessmentScore

@RunWith(AndroidJUnit4::class)
class FirestorePerformanceInstrumentedTest {

    @Test
    fun tv4CrudSharedContractsAndCrossUserIsolation() {
        assertTrue(FirebaseServices.usesEmulator)
        assertEquals("demo-uniflow", FirebaseServices.projectId)
        assertEmulatorReachable("Auth", 9099)
        assertEmulatorReachable("Firestore", 8080)

        val auth = FirebaseServices.auth
        auth.signOut()
        auth.firebaseAuthSettings.setAppVerificationDisabledForTesting(true)

        val emailA = "perf-a-${UUID.randomUUID()}@example.test"
        val userA = checkNotNull(
            awaitTask(
                step = "createUserA",
                task = auth.createUserWithEmailAndPassword(emailA, UUID.randomUUID().toString()),
            ).user,
        )
        val uidA = userA.uid
        val courseId = "c_inst_${UUID.randomUUID().toString().take(8)}"
        val semesterId = "HK1_2026_2027"
        val course = Course(
            id = courseId,
            code = "CSC13009",
            name = "Phát triển ứng dụng di động",
            credits = 4,
            semester = semesterId,
            semesterNumber = 5,
            isRequired = true,
            knowledgeBlock = KnowledgeBlock.SPECIALIZED,
        )

        try {
            runBlocking {
                val repoA = FirestorePerformanceRepository(
                    db = FirebaseServices.firestore,
                    auth = FirebaseServices.authRepository,
                    ownerUid = uidA,
                )
                val added = withTimeout(30_000) { repoA.addCourse(course) }
                assertTrue(added)

                // Verify shared read-only consumer adapters (TV1-TV3 contract) observe TV4 writes.
                val courseRef = withTimeout(30_000) {
                    FirestoreCourseRepository(FirebaseServices.firestore, FirebaseServices.authRepository)
                        .observeCourses(uidA)
                        .first { list -> list.any { it.courseId == courseId } }
                        .first { it.courseId == courseId }
                }
                assertEquals(course.name, courseRef.name)
                assertEquals(semesterId, courseRef.semesterId)

                val semesterRef = withTimeout(30_000) {
                    FirestoreSemesterRepository(FirebaseServices.firestore, FirebaseServices.authRepository)
                        .observeSemesters(uidA)
                        .first { list -> list.any { it.semesterId == semesterId } }
                        .first { it.semesterId == semesterId }
                }
                assertTrue(semesterRef.label.isNotBlank())

                // Create CourseAttempt and save weighted assessments.
                withTimeout(30_000) { repoA.addRetakeAttempt(courseId) }
                val attempt = withTimeout(30_000) {
                    repoA.observeCourseAttempts().first { list -> list.any { it.courseId == courseId } }
                        .first { it.courseId == courseId }
                }
                withTimeout(30_000) {
                    repoA.saveAssessments(
                        attempt.id,
                        listOf(
                            AssessmentScore("Quá trình", 30.0, 8.5),
                            AssessmentScore("Giữa kỳ", 20.0, 8.0),
                            AssessmentScore("Cuối kỳ", 50.0, 9.0),
                        ),
                    )
                }
                val updated = withTimeout(30_000) {
                    repoA.observeCourseAttempts().first { list ->
                        list.any { it.id == attempt.id && it.score10 != null }
                    }.first { it.id == attempt.id }
                }
                assertEquals(8.65, updated.score10!!, 0.01)
                assertEquals(4.0, updated.score4!!, 0.01)
                assertEquals("A", updated.letterGrade)
            }

            // Switch to User B and verify Firestore Rules + repository owner guard deny cross-UID access.
            auth.signOut()
            checkNotNull(
                awaitTask(
                    step = "createUserB",
                    task = auth.createUserWithEmailAndPassword(
                        "perf-b-${UUID.randomUUID()}@example.test",
                        UUID.randomUUID().toString(),
                    ),
                ).user,
            )

            val userADoc = FirebaseServices.firestore.collection("users").document(uidA)
            assertPermissionDenied("foreign user B read course") {
                awaitTask("read course", userADoc.collection("courses").document(courseId).get(Source.SERVER))
            }
            assertPermissionDenied("foreign user B write course") {
                awaitTask("write course", userADoc.collection("courses").document("forged").set(mapOf("courseName" to "hack")))
            }
            assertPermissionDenied("foreign user B read semester") {
                awaitTask("read semester", userADoc.collection("semesters").document(semesterId).get(Source.SERVER))
            }
            assertPermissionDenied("foreign user B read attempt") {
                awaitTask("read attempt", userADoc.collection("courseAttempts").document("att_${courseId}_1").get(Source.SERVER))
            }

            runBlocking {
                val forgedRepo = FirestorePerformanceRepository(
                    db = FirebaseServices.firestore,
                    auth = FirebaseServices.authRepository,
                    ownerUid = uidA,
                )
                try {
                    forgedRepo.addCourse(course.copy(id = "forged_2", code = "CSC99999"))
                    fail("Expected requireOwner() to reject foreign ownerUid")
                } catch (_: IllegalStateException) {
                    // Expected
                }
            }
        } finally {
            auth.signOut()
        }
    }

    private fun assertEmulatorReachable(service: String, port: Int) {
        try {
            Socket().use { socket ->
                socket.connect(InetSocketAddress("10.0.2.2", port), 3_000)
            }
        } catch (t: Throwable) {
            throw AssertionError("$service Emulator unreachable at 10.0.2.2:$port", t)
        }
    }

    private fun assertPermissionDenied(label: String, action: () -> Unit) {
        try {
            action()
            fail("Expected PERMISSION_DENIED for $label")
        } catch (t: Throwable) {
            val fsEx = generateSequence(t) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            assertEquals("Expected PERMISSION_DENIED for $label, got $t", FirebaseFirestoreException.Code.PERMISSION_DENIED, fsEx?.code)
        }
    }

    private fun <T> awaitTask(step: String, task: Task<T>, timeoutSec: Long = 20L): T {
        return try {
            Tasks.await(task, timeoutSec, TimeUnit.SECONDS)
        } catch (e: ExecutionException) {
            throw e.cause ?: e
        } catch (e: TimeoutException) {
            throw AssertionError("Timed out waiting for Firebase task: $step", e)
        } catch (e: InterruptedException) {
            Thread.currentThread().interrupt()
            throw AssertionError("Interrupted waiting for Firebase task: $step", e)
        }
    }
}
