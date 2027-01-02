package vn.hcmus.uniflow.feature.academic

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.android.gms.tasks.Task
import com.google.android.gms.tasks.Tasks
import com.google.firebase.Timestamp
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Source
import java.net.HttpURLConnection
import java.net.InetSocketAddress
import java.net.Socket
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.UUID
import java.util.concurrent.ExecutionException
import java.util.concurrent.TimeUnit
import java.util.concurrent.TimeoutException
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import org.junit.runner.RunWith
import vn.hcmus.uniflow.core.firebase.FirebaseServices
import vn.hcmus.uniflow.core.firebase.FirestoreCourseRepository
import vn.hcmus.uniflow.core.firebase.FirestoreSemesterRepository
import vn.hcmus.uniflow.feature.academic.data.repository.FirestoreTimetableRepository
import vn.hcmus.uniflow.feature.academic.domain.model.ClassSessionDraft
import vn.hcmus.uniflow.feature.academic.domain.usecase.DetectScheduleConflict

@RunWith(AndroidJUnit4::class)
class FirestoreTimetableInstrumentedTest {
    @Test fun sdkCrudConflictLegacyAndCrossUserRules() {
        assertTrue(FirebaseServices.usesEmulator)
        assertEquals("demo-uniflow", FirebaseServices.projectId)
        assertEmulatorReachable("Auth", 9099)
        assertEmulatorReachable("Firestore", 8080)

        val auth = FirebaseServices.auth
        auth.signOut()
        auth.firebaseAuthSettings.setAppVerificationDisabledForTesting(true)

        val emailA = "timetable-a-${UUID.randomUUID()}@example.test"
        val passwordA = UUID.randomUUID().toString()
        val userA = checkNotNull(
            awaitTask(
                step = "createUserA",
                task = auth.createUserWithEmailAndPassword(emailA, passwordA),
            ).user,
        )
        val uidA = userA.uid
        val events = FirebaseServices.firestore.collection("users").document(uidA).collection("events")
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
            // A05 validClassEvent blocks incomplete 5-field CLASS writes from client SDK.
            assertPermissionDenied("client incomplete CLASS write") {
                awaitTask("attempt incomplete legacy client write", legacy.set(base))
            }

            // Seed pre-existing legacy and malformed CLASS documents via Emulator admin REST.
            seedEmulatorEventAdmin(uidA, "legacy", base, includeMalformed = false)
            seedEmulatorEventAdmin(uidA, "malformed", base, includeMalformed = true)

            val createdId: String = runBlocking {
                val repo = FirestoreTimetableRepository(FirebaseServices.firestore, FirebaseServices.authRepository)
                val initial = withTimeout(30_000) { repo.observe(uidA).first { it.legacy.size == 2 && !it.fromCache } }
                assertTrue(initial.classes.isEmpty())
                try {
                    repo.save(uidA, draft, title = "Môn demo")
                    fail("Legacy interval did not block overlap")
                } catch (expected: IllegalArgumentException) {
                    assertTrue(expected.message.orEmpty().contains("Trùng lịch"))
                }
                val adjacent = draft.copy(startMinute = 660, endMinute = 720)
                withTimeout(30_000) { repo.save(uidA, adjacent, title = "Môn demo") }
                val reloaded = FirestoreTimetableRepository(FirebaseServices.firestore, FirebaseServices.authRepository)
                val created = withTimeout(30_000) {
                    reloaded.observe(uidA).first { it.classes.size == 1 && !it.fromCache }
                }.classes.single()
                assertEquals("A101", created.schedule.room)

                withTimeout(30_000) { reloaded.save(uidA, adjacent.copy(room = "B202"), created.id, "Môn demo") }
                val edited = withTimeout(30_000) {
                    reloaded.observe(uidA).first { it.classes.any { c -> c.schedule.room == "B202" } && !it.fromCache }
                }.classes.single()
                assertEquals(created.id, edited.id)
                try {
                    reloaded.delete("another-uid", created.id)
                    fail("Repository accepted a foreign UID")
                } catch (_: IllegalStateException) { }
                created.id
            }

            val createdSnapshot = awaitTask("verify custom title written", events.document(createdId).get(Source.SERVER))
            assertEquals("Môn demo", createdSnapshot.getString("title"))
            assertFalse(createdSnapshot.contains("version"))

            val versionedClass = events.document(createdId)
            awaitTask("migrate class to V2", versionedClass.update("version", 1L))
            runBlocking {
                val repo = FirestoreTimetableRepository(FirebaseServices.firestore, FirebaseServices.authRepository)
                val loaded = withTimeout(30_000) {
                    repo.observe(uidA).first { it.classes.any { c -> c.id == createdId } && !it.fromCache }
                }.classes.single { it.id == createdId }
                assertEquals(1L, loaded.version)
                val edit = loaded.schedule.copy(room = "V2-A101")
                withTimeout(30_000) { repo.save(uidA, edit, loaded.id, "Môn demo", loaded.version) }
                try {
                    withTimeout(30_000) { repo.save(uidA, edit.copy(room = "Stale"), loaded.id, "Môn demo", loaded.version) }
                    fail("Repository accepted an outdated edit")
                } catch (expected: IllegalStateException) {
                    assertTrue(expected.message.orEmpty().contains("đã thay đổi"))
                }
            }
            val v2Snapshot = awaitTask("read edited V2 class", versionedClass.get(Source.SERVER))
            assertEquals(2L, v2Snapshot.getLong("version"))
            assertEquals("V2-A101", v2Snapshot.getString("room"))
            assertEquals(createdSnapshot.getTimestamp("createdAt"), v2Snapshot.getTimestamp("createdAt"))

            // Verify real cross-user isolation under Firestore Rules with a second account B.
            auth.signOut()
            val userB = checkNotNull(
                awaitTask(
                    step = "createUserB",
                    task = auth.createUserWithEmailAndPassword(
                        "timetable-b-${UUID.randomUUID()}@example.test",
                        UUID.randomUUID().toString(),
                    ),
                ).user,
            )
            try {
                assertPermissionDenied("foreign user B read") {
                    awaitTask("foreign read", events.document(createdId).get(Source.SERVER))
                }
                assertPermissionDenied("foreign user B write") {
                    awaitTask("foreign write", events.document("foreign-write").set(base))
                }
            } finally {
                awaitTask("delete temporary userB", userB.delete(), seconds = 15L)
                auth.signOut()
            }

            // Re-authenticate as user A, delete created class, and verify legacy remained untouched.
            awaitTask("re-authenticate userA", auth.signInWithEmailAndPassword(emailA, passwordA))
            runBlocking {
                val repoAfter = FirestoreTimetableRepository(FirebaseServices.firestore, FirebaseServices.authRepository)
                withTimeout(30_000) { repoAfter.delete(uidA, createdId) }
                val after = withTimeout(30_000) {
                    repoAfter.observe(uidA).first { it.classes.isEmpty() && it.legacy.size == 2 && !it.fromCache }
                }
                assertEquals(0, after.unreadableCount)
            }
            val unchanged = awaitTask("verify legacy unchanged", legacy.get(Source.SERVER))
            assertEquals(base, unchanged.data)
            assertFalse(unchanged.contains("repeatsWeekly"))
        } finally {
            try {
                if (auth.currentUser == null) {
                    awaitTask("signIn userA for cleanup", auth.signInWithEmailAndPassword(emailA, passwordA), seconds = 15L)
                }
                val remaining = awaitTask("list remaining test events", events.get(Source.SERVER), seconds = 15L)
                remaining.documents.forEach { awaitTask("cleanup test event", it.reference.delete(), seconds = 15L) }
                awaitTask("delete temporary userA", auth.currentUser?.delete() ?: userA.delete(), seconds = 15L)
            } finally {
                auth.signOut()
            }
        }
    }

    @Test fun academicReferencesSkipMalformedDocumentsWithoutCrashingListener() {
        assertTrue(FirebaseServices.usesEmulator)
        assertEmulatorReachable("Auth", 9099)
        assertEmulatorReachable("Firestore", 8080)

        val auth = FirebaseServices.auth
        auth.signOut()
        auth.firebaseAuthSettings.setAppVerificationDisabledForTesting(true)

        val email = "refs-${UUID.randomUUID()}@example.test"
        val user = checkNotNull(
            awaitTask(
                step = "createUserRefs",
                task = auth.createUserWithEmailAndPassword(email, UUID.randomUUID().toString()),
            ).user,
        )
        val uid = user.uid
        val userDoc = FirebaseServices.firestore.collection("users").document(uid)
        val semesters = userDoc.collection("semesters")
        val courses = userDoc.collection("courses")
        try {
            awaitTask(
                "write valid semester",
                semesters.document("s-valid").set(mapOf("label" to "HK1 2026-2027")),
            )
            awaitTask(
                "write malformed semester",
                semesters.document("s-bad").set(mapOf("label" to true)),
            )
            awaitTask(
                "write valid course",
                courses.document("c-valid").set(mapOf("semesterId" to "s-valid", "courseName" to "Mobile Dev")),
            )
            awaitTask(
                "write malformed course",
                courses.document("c-bad").set(mapOf("semesterId" to 123L, "courseName" to "Broken")),
            )

            runBlocking {
                val semesterRepo = FirestoreSemesterRepository(FirebaseServices.firestore, FirebaseServices.authRepository)
                val courseRepo = FirestoreCourseRepository(FirebaseServices.firestore, FirebaseServices.authRepository)
                val loadedSemesters = withTimeout(30_000) {
                    semesterRepo.observeSemesters(uid).first { it.any { s -> s.semesterId == "s-valid" } }
                }
                val loadedCourses = withTimeout(30_000) {
                    courseRepo.observeCourses(uid).first { it.any { c -> c.courseId == "c-valid" } }
                }
                assertEquals(1, loadedSemesters.size)
                assertEquals("HK1 2026-2027", loadedSemesters.single().label)
                assertEquals(1, loadedCourses.size)
                assertEquals("Mobile Dev", loadedCourses.single().name)
            }
        } finally {
            try {
                semesters.get(Source.SERVER).let { snap ->
                    awaitTask("read cleanup semesters", snap).documents.forEach {
                        awaitTask("delete semester", it.reference.delete(), seconds = 15L)
                    }
                }
                courses.get(Source.SERVER).let { snap ->
                    awaitTask("read cleanup courses", snap).documents.forEach {
                        awaitTask("delete course", it.reference.delete(), seconds = 15L)
                    }
                }
                awaitTask("delete refs user", user.delete(), seconds = 15L)
            } finally {
                auth.signOut()
            }
        }
    }

    private fun seedEmulatorEventAdmin(
        uid: String,
        eventId: String,
        base: Map<String, Any>,
        includeMalformed: Boolean,
    ) {
        val url = URL("http://10.0.2.2:8080/v1/projects/demo-uniflow/databases/(default)/documents/users/$uid/events/$eventId")
        val fields = JSONObject().apply {
            put("type", JSONObject().put("stringValue", base.getValue("type") as String))
            put("title", JSONObject().put("stringValue", base.getValue("title") as String))
            put("timezone", JSONObject().put("stringValue", base.getValue("timezone") as String))
            put("startAt", JSONObject().put("timestampValue", formatUtcIso(base.getValue("startAt") as Timestamp)))
            put("endAt", JSONObject().put("timestampValue", formatUtcIso(base.getValue("endAt") as Timestamp)))
            if (includeMalformed) {
                put("weekday", JSONObject().put("stringValue", "unknown"))
                put("repeatsWeekly", JSONObject().put("nullValue", JSONObject.NULL))
            }
        }
        val body = JSONObject().put("fields", fields).toString().toByteArray(Charsets.UTF_8)
        val conn = (url.openConnection() as HttpURLConnection).apply {
            requestMethod = "PATCH"
            connectTimeout = 5_000
            readTimeout = 10_000
            doOutput = true
            setRequestProperty("Authorization", "Bearer owner")
            setRequestProperty("Content-Type", "application/json; charset=utf-8")
        }
        try {
            conn.outputStream.use { it.write(body) }
            val code = conn.responseCode
            assertTrue("Admin seed $eventId failed with HTTP $code", code in 200..299)
        } finally {
            conn.disconnect()
        }
    }

    private fun formatUtcIso(timestamp: Timestamp): String =
        SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }.format(timestamp.toDate())

    private fun assertPermissionDenied(action: String, block: () -> Unit) {
        try {
            block()
            fail("Expected PERMISSION_DENIED for $action")
        } catch (error: ExecutionException) {
            val fs = error.cause as? FirebaseFirestoreException
            assertEquals("Expected PERMISSION_DENIED for $action", FirebaseFirestoreException.Code.PERMISSION_DENIED, fs?.code)
        } catch (error: FirebaseFirestoreException) {
            assertEquals("Expected PERMISSION_DENIED for $action", FirebaseFirestoreException.Code.PERMISSION_DENIED, error.code)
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
