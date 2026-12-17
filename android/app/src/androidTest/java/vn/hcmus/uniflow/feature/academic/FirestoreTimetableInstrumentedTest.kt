package vn.hcmus.uniflow.feature.academic

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.android.gms.tasks.Task
import com.google.android.gms.tasks.Tasks
import com.google.firebase.Timestamp
import com.google.firebase.firestore.Source
import java.net.InetSocketAddress
import java.net.Socket
import java.util.Date
import java.util.UUID
import java.util.concurrent.TimeUnit
import java.util.concurrent.TimeoutException
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import org.junit.runner.RunWith
import vn.hcmus.uniflow.core.firebase.FirebaseServices
import vn.hcmus.uniflow.feature.academic.data.repository.FirestoreTimetableRepository
import vn.hcmus.uniflow.feature.academic.domain.model.ClassSessionDraft
import vn.hcmus.uniflow.feature.academic.domain.usecase.DetectScheduleConflict

@RunWith(AndroidJUnit4::class)
class FirestoreTimetableInstrumentedTest {
    @Test fun sdkCrudConflictAndLegacyCompatibility() {
        assertTrue(FirebaseServices.usesEmulator)
        assertEquals("demo-uniflow", FirebaseServices.projectId)
        assertEmulatorReachable("Auth", 9099)
        assertEmulatorReachable("Firestore", 8080)

        val auth = FirebaseServices.auth
        auth.signOut()
        auth.firebaseAuthSettings.setAppVerificationDisabledForTesting(true)

        val user = checkNotNull(
            awaitTask(
                step = "createUserWithEmailAndPassword",
                task = auth.createUserWithEmailAndPassword(
                    "timetable-${UUID.randomUUID()}@example.test",
                    UUID.randomUUID().toString(),
                ),
            ).user,
        )
        val uid = user.uid
        val events = FirebaseServices.firestore.collection("users").document(uid).collection("events")
        val legacy = events.document("legacy")
        val malformed = events.document("malformed")
        val draft = ClassSessionDraft(
            "demo-semester", "demo-course-1", 1, 600, 660,
            "A101", "2026-12-07", "2026-12-28", true, "Asia/Ho_Chi_Minh",
        )
        val known = checkNotNull(DetectScheduleConflict.firstOccurrence(draft))
        val base = mapOf(
            "type" to "CLASS", "title" to "Legacy", "timezone" to draft.timezone,
            "startAt" to Timestamp(Date(known.startEpochMs)), "endAt" to Timestamp(Date(known.endEpochMs)),
        )
        try {
            awaitTask("seed legacy event", legacy.set(base))
            awaitTask("seed malformed event", malformed.set(base + mapOf("weekday" to "unknown", "repeatsWeekly" to null)))
            runBlocking {
                val repo = FirestoreTimetableRepository(FirebaseServices.firestore, FirebaseServices.authRepository)
                val initial = withTimeout(30_000) { repo.observe(uid).first { it.legacy.size == 2 && !it.fromCache } }
                assertTrue(initial.classes.isEmpty())
                try {
                    repo.save(uid, draft)
                    fail("Legacy interval did not block overlap")
                } catch (expected: IllegalArgumentException) {
                    assertTrue(expected.message.orEmpty().contains("Trùng lịch"))
                }
                val adjacent = draft.copy(startMinute = 660, endMinute = 720)
                withTimeout(30_000) { repo.save(uid, adjacent) }
                val reloaded = FirestoreTimetableRepository(FirebaseServices.firestore, FirebaseServices.authRepository)
                val created = withTimeout(30_000) {
                    reloaded.observe(uid).first { it.classes.size == 1 && !it.fromCache }
                }.classes.single()
                assertEquals("A101", created.schedule.room)
                withTimeout(30_000) { reloaded.save(uid, adjacent.copy(room = "B202"), created.id) }
                val edited = withTimeout(30_000) {
                    reloaded.observe(uid).first { it.classes.any { c -> c.schedule.room == "B202" } && !it.fromCache }
                }.classes.single()
                assertEquals(created.id, edited.id)
                try {
                    reloaded.delete("another-uid", created.id)
                    fail("Repository accepted a foreign UID")
                } catch (_: IllegalStateException) { }
                withTimeout(30_000) { reloaded.delete(uid, created.id) }
                val after = withTimeout(30_000) {
                    reloaded.observe(uid).first { it.classes.isEmpty() && it.legacy.size == 2 && !it.fromCache }
                }
                assertEquals(0, after.unreadableCount)
            }
            val unchanged = awaitTask("verify legacy unchanged", legacy.get(Source.SERVER))
            assertEquals(base, unchanged.data)
            assertFalse(unchanged.contains("repeatsWeekly"))
        } finally {
            try {
                val remaining = awaitTask("list remaining test events", events.get(Source.SERVER), seconds = 15L)
                remaining.documents.forEach { awaitTask("cleanup test event", it.reference.delete(), seconds = 15L) }
                awaitTask("delete temporary emulator user", user.delete(), seconds = 15L)
            } finally {
                auth.signOut()
            }
        }
    }

    private fun assertEmulatorReachable(service: String, port: Int) {
        try {
            Socket().use { socket ->
                socket.connect(InetSocketAddress("10.0.2.2", port), 5_000)
            }
        } catch (error: Exception) {
            throw AssertionError(
                "$service Emulator is unreachable at 10.0.2.2:$port. " +
                    "Start local Auth/Firestore Emulators on demo-uniflow and run on an AVD routing 10.0.2.2.",
                error,
            )
        }
    }

    private fun <T> awaitTask(step: String, task: Task<T>, seconds: Long = 30L): T = try {
        Tasks.await(task, seconds, TimeUnit.SECONDS)
    } catch (error: TimeoutException) {
        throw AssertionError(
            "Timed out after ${seconds}s during '$step' (check Auth/Firestore Emulator reachability at 10.0.2.2:9099 & 8080)",
            error,
        )
    }
}
