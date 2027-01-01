package vn.hcmus.uniflow.feature.performance

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.android.gms.tasks.Task
import com.google.android.gms.tasks.Tasks
import com.google.firebase.Timestamp
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Source
import java.net.InetSocketAddress
import java.net.Socket
import java.util.Date
import java.util.UUID
import java.util.concurrent.ExecutionException
import java.util.concurrent.TimeUnit
import java.util.concurrent.TimeoutException
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import org.junit.runner.RunWith
import vn.hcmus.uniflow.core.firebase.FirebaseServices
import vn.hcmus.uniflow.core.firebase.FirestoreCourseRepository
import vn.hcmus.uniflow.core.firebase.FirestoreSemesterRepository
import vn.hcmus.uniflow.feature.performance.data.repository.FirestorePerformanceRepository
import vn.hcmus.uniflow.feature.performance.domain.model.ConductRecord
import vn.hcmus.uniflow.feature.performance.domain.model.Course
import vn.hcmus.uniflow.feature.performance.domain.model.CourseStatus
import vn.hcmus.uniflow.feature.performance.domain.model.KnowledgeBlock
import vn.hcmus.uniflow.feature.performance.domain.usecase.AssessmentScore

@RunWith(AndroidJUnit4::class)
class FirestorePerformanceInstrumentedTest {

    @Test
    fun producerCrudCanonicalV2ConsumerRegressionAndRestartReadBack() {
        val uidA = signInNewUser("perf-a")
        val courseId = "c_csc13009"
        val semesterId = "HK1_2026_2027"
        val course = Course(
            id = "ignored_timestamp_12345",
            code = "csc13009",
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
                assertTrue(withTimeout(30_000) { repoA.addCourse(course) })
                assertFalse(withTimeout(30_000) { repoA.addCourse(course.copy(id = "dup_id")) })

                // Consumer TV1-TV3 read-only adapters observe canonical course & semester docs.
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

                // Create attempt and inspect RAW Firestore doc for exact canonical V2 keys.
                withTimeout(30_000) { repoA.addRetakeAttempt(courseId) }
                val attemptId = "att_${courseId}_1"
                val rawInitial = awaitTask(
                    "read initial attempt",
                    FirebaseServices.firestore.collection("users").document(uidA)
                        .collection("courseAttempts").document(attemptId)
                        .get(Source.SERVER),
                ).data!!

                assertEquals(courseId, rawInitial["courseId"])
                assertEquals(semesterId, rawInitial["semesterId"])
                assertEquals(4L, rawInitial["credits"])
                assertEquals("IN_PROGRESS", rawInitial["status"])
                assertEquals(false, rawInitial["countsInGpa"])
                assertEquals(false, rawInitial["countsAsEarned"])
                assertNull(rawInitial["finalScore10"])
                assertNull(rawInitial["grade4"])
                assertNotNull(rawInitial["updatedAt"])
                @Suppress("UNCHECKED_CAST")
                val initComponents = rawInitial["components"] as List<Map<String, Any?>>
                assertEquals(3, initComponents.size)
                assertTrue(initComponents.all { it.containsKey("name") && it.containsKey("weight") && it.containsKey("score") })
                assertFalse(rawInitial.containsKey("score10"))
                assertFalse(rawInitial.containsKey("score4"))
                assertFalse(rawInitial.containsKey("countsTowardGpa"))
                assertFalse(rawInitial.containsKey("assessments"))

                // Save graded assessments and verify canonical V2 update.
                withTimeout(30_000) {
                    repoA.saveAssessments(
                        attemptId,
                        listOf(
                            AssessmentScore("Quá trình", 30.0, 8.5),
                            AssessmentScore("Giữa kỳ", 20.0, 8.0),
                            AssessmentScore("Cuối kỳ", 50.0, 9.0),
                        ),
                    )
                }
                val rawGraded = awaitTask(
                    "read graded attempt",
                    FirebaseServices.firestore.collection("users").document(uidA)
                        .collection("courseAttempts").document(attemptId)
                        .get(Source.SERVER),
                ).data!!
                assertEquals(8.65, (rawGraded["finalScore10"] as Number).toDouble(), 0.01)
                assertEquals(4.0, (rawGraded["grade4"] as Number).toDouble(), 0.01)
                assertEquals(true, rawGraded["countsInGpa"])
                assertEquals(true, rawGraded["countsAsEarned"])
                assertEquals("PASSED", rawGraded["status"])

                // Restart / read-back check using a brand-new repository instance (no shared RAM).
                val freshRepo = FirestorePerformanceRepository(
                    db = FirebaseServices.firestore,
                    auth = FirebaseServices.authRepository,
                    ownerUid = uidA,
                )
                val coursesBack = withTimeout(30_000) {
                    freshRepo.observeCourses().first { list -> list.any { it.id == courseId } }
                }
                assertEquals(1, coursesBack.size)
                assertEquals("CSC13009", coursesBack.first().code)

                val attemptBack = withTimeout(30_000) {
                    freshRepo.observeCourseAttempts().first { list ->
                        list.any { it.id == attemptId && it.score10 != null }
                    }.first { it.id == attemptId }
                }
                assertEquals(8.65, attemptBack.score10!!, 0.01)
                assertEquals(4.0, attemptBack.score4!!, 0.01)
                assertEquals("A", attemptBack.letterGrade)
                assertEquals(CourseStatus.PASSED, attemptBack.status)
                assertEquals(semesterId, attemptBack.semesterId)
                assertEquals(4, attemptBack.credits)
            }
        } finally {
            FirebaseServices.auth.signOut()
        }
    }

    @Test
    fun legacyCourseAttemptDualReadAndMigrationToCanonicalV2() {
        val uidA = signInNewUser("perf-mig")
        val userDoc = FirebaseServices.firestore.collection("users").document(uidA)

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
                                id = "c_csc10002",
                                code = "CSC10002",
                                name = "Kỹ thuật lập trình",
                                credits = 4,
                                semester = "HK2_2026_2027",
                                semesterNumber = 2,
                                isRequired = true,
                                knowledgeBlock = KnowledgeBlock.FOUNDATION,
                            )
                        )
                    }
                )

                // Seed legacy V1 attempt doc with deprecated field names.
                awaitTask(
                    "seed legacy attempt",
                    userDoc.collection("courseAttempts").document("att_legacy_1").set(
                        mapOf(
                            "courseId" to "c_csc10002",
                            "score10" to 6.5,
                            "score4" to 2.5,
                            "countsTowardGpa" to true,
                            "status" to "STUDYING",
                            "assessments" to listOf(
                                mapOf("name" to "Quá trình", "weightPercent" to 30.0, "score10" to 6.5),
                                mapOf("name" to "Cuối kỳ", "weightPercent" to 70.0, "score10" to null),
                            ),
                        )
                    ),
                )

                // Dual-read must parse legacy V1 accurately.
                val parsed = withTimeout(30_000) {
                    repoA.observeCourseAttempts().first { list -> list.any { it.id == "att_legacy_1" } }
                        .first { it.id == "att_legacy_1" }
                }
                assertEquals(6.5, parsed.score10!!, 0.01)
                assertEquals(CourseStatus.STUDYING, parsed.status)
                assertTrue(parsed.countsTowardGpa)
                assertEquals(2, parsed.assessments.size)

                // Saving assessments must migrate doc to canonical V2 and drop deprecated keys.
                withTimeout(30_000) {
                    repoA.saveAssessments(
                        "att_legacy_1",
                        listOf(
                            AssessmentScore("Quá trình", 30.0, 8.0),
                            AssessmentScore("Cuối kỳ", 70.0, 9.0),
                        ),
                    )
                }
                val migrated = awaitTask(
                    "read migrated attempt",
                    userDoc.collection("courseAttempts").document("att_legacy_1").get(Source.SERVER),
                ).data!!
                assertEquals("HK2_2026_2027", migrated["semesterId"])
                assertEquals(4L, migrated["credits"])
                assertEquals("PASSED", migrated["status"])
                assertEquals(8.7, (migrated["finalScore10"] as Number).toDouble(), 0.01)
                assertEquals(4.0, (migrated["grade4"] as Number).toDouble(), 0.01)
                assertEquals(true, migrated["countsInGpa"])
                assertEquals(true, migrated["countsAsEarned"])
                assertNotNull(migrated["components"])
                assertFalse(migrated.containsKey("score10"))
                assertFalse(migrated.containsKey("score4"))
                assertFalse(migrated.containsKey("countsTowardGpa"))
                assertFalse(migrated.containsKey("assessments"))
            }
        } finally {
            FirebaseServices.auth.signOut()
        }
    }

    @Test
    fun reconcileImportAndReimportPreservesLegacyIdsAndCrossFeatureReferences() {
        val uidA = signInNewUser("perf-rec")
        val userDoc = FirebaseServices.firestore.collection("users").document(uidA)
        val semesterId = "HK1_2026_2027"
        val legacyCourseId = "demo-course-1"
        val eventId = "evt_cls_${UUID.randomUUID().toString().take(8)}"

        try {
            // Seed legacy course doc, linked attempt, and valid TV1 CLASS event.
            awaitTask(
                "seed legacy semester",
                userDoc.collection("semesters").document(semesterId).set(
                    mapOf("label" to "HK1 2026 2027", "order" to 1)
                ),
            )
            awaitTask(
                "seed legacy course",
                userDoc.collection("courses").document(legacyCourseId).set(
                    mapOf(
                        "code" to "CSC10001",
                        "name" to "NMLT cũ",
                        "courseName" to "NMLT cũ",
                        "credits" to 4,
                        "semesterId" to semesterId,
                        "semester" to semesterId,
                        "semesterNumber" to 1,
                        "isRequired" to true,
                        "knowledgeBlock" to "FOUNDATION",
                    )
                ),
            )
            awaitTask(
                "seed linked attempt",
                userDoc.collection("courseAttempts").document("att_demo_1").set(
                    mapOf(
                        "courseId" to legacyCourseId,
                        "semesterId" to semesterId,
                        "credits" to 4,
                        "status" to "IN_PROGRESS",
                        "countsInGpa" to false,
                        "countsAsEarned" to false,
                        "components" to emptyList<Map<String, Any?>>(),
                    )
                ),
            )
            val nowMs = System.currentTimeMillis()
            awaitTask(
                "seed TV1 CLASS event",
                userDoc.collection("events").document(eventId).set(
                    mapOf(
                        "type" to "CLASS",
                        "title" to "NMLT",
                        "startAt" to Timestamp(Date(nowMs)),
                        "endAt" to Timestamp(Date(nowMs + 7_200_000L)),
                        "timezone" to "Asia/Ho_Chi_Minh",
                        "sourceType" to "TIMETABLE",
                        "sourceId" to eventId,
                        "semesterId" to semesterId,
                        "courseId" to legacyCourseId,
                        "weekday" to 1,
                        "startMinute" to 450,
                        "endMinute" to 570,
                        "room" to "F203",
                        "effectiveFrom" to "2026-09-07",
                        "effectiveUntil" to "2026-12-20",
                        "repeatsWeekly" to true,
                    )
                ),
            )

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
                                id = "ignored_manual_ts",
                                code = "CSC13009",
                                name = "MAD ban đầu",
                                credits = 4,
                                semester = semesterId,
                                semesterNumber = 5,
                                isRequired = true,
                                knowledgeBlock = KnowledgeBlock.SPECIALIZED,
                            )
                        )
                    }
                )

                val firstMap = withTimeout(30_000) {
                    repoA.upsertCoursesReconciled(
                        listOf(
                            Course("c_csc10001", "csc10001", "Nhập môn lập trình (Import v1)", 4, semesterId, 1, true, KnowledgeBlock.FOUNDATION),
                            Course("new_id_mad", "CSC13009", "MAD (Import v1)", 4, semesterId, 5, true, KnowledgeBlock.SPECIALIZED),
                            Course("tmp_new", "CSC14005", "Xử lý ảnh số", 4, semesterId, 6, false, KnowledgeBlock.ELECTIVE),
                        )
                    )
                }
                val secondMap = withTimeout(30_000) {
                    repoA.upsertCoursesReconciled(
                        listOf(
                            Course("c_csc10001", "CSC10001", "Nhập môn lập trình (Reimport v2)", 4, semesterId, 1, true, KnowledgeBlock.FOUNDATION),
                            Course("other_id_mad", "csc13009", "MAD (Reimport v2)", 4, semesterId, 5, true, KnowledgeBlock.SPECIALIZED),
                        )
                    )
                }

                assertEquals(legacyCourseId, firstMap["CSC10001"])
                assertEquals("c_csc13009", firstMap["CSC13009"])
                assertEquals("c_csc14005", firstMap["CSC14005"])
                assertEquals(legacyCourseId, secondMap["CSC10001"])
                assertEquals("c_csc13009", secondMap["CSC13009"])
            }

            val allCourses = awaitTask(
                "list reconciled courses",
                userDoc.collection("courses").get(Source.SERVER),
            ).documents.associateBy { it.id }
            assertEquals(3, allCourses.size)
            assertTrue(allCourses.containsKey(legacyCourseId))
            assertFalse(allCourses.containsKey("c_csc10001"))
            assertEquals("Nhập môn lập trình (Reimport v2)", allCourses[legacyCourseId]?.getString("courseName"))
            assertEquals("MAD (Reimport v2)", allCourses["c_csc13009"]?.getString("courseName"))
            assertTrue(allCourses.containsKey("c_csc14005"))

            // Verify attempt & TV1 CLASS event references still point to existing legacy doc ID.
            val linkedAttempt = awaitTask(
                "read linked attempt",
                userDoc.collection("courseAttempts").document("att_demo_1").get(Source.SERVER),
            )
            assertEquals(legacyCourseId, linkedAttempt.getString("courseId"))
            assertTrue(allCourses.containsKey(linkedAttempt.getString("courseId")))

            val linkedEvent = awaitTask(
                "read linked event",
                userDoc.collection("events").document(eventId).get(Source.SERVER),
            )
            assertEquals(legacyCourseId, linkedEvent.getString("courseId"))
            assertTrue(allCourses.containsKey(linkedEvent.getString("courseId")))
        } finally {
            FirebaseServices.auth.signOut()
        }
    }

    @Test
    fun crossUserIsolationAndUnopenedV2CollectionsDeny() {
        val uidA = signInNewUser("perf-iso-a")
        val courseId = "c_csc13009"
        val semesterId = "HK1_2026_2027"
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
                                id = courseId,
                                code = "CSC13009",
                                name = "Phát triển ứng dụng di động",
                                credits = 4,
                                semester = semesterId,
                                semesterNumber = 5,
                                isRequired = true,
                                knowledgeBlock = KnowledgeBlock.SPECIALIZED,
                            )
                        )
                    }
                )
                withTimeout(30_000) { repoA.addRetakeAttempt(courseId) }
            }

            // Switch to User B.
            val uidB = signInNewUser("perf-iso-b")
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

            // Unopened V2 collection must still be denied by shared firestore.rules.
            assertPermissionDenied("unopened V2 curricula write") {
                awaitTask(
                    "write curricula",
                    FirebaseServices.firestore.collection("users").document(uidB)
                        .collection("curricula").document("default")
                        .collection("versions").document("v1")
                        .set(mapOf("major" to "CNTT")),
                )
            }

            runBlocking {
                val forgedRepo = FirestorePerformanceRepository(
                    db = FirebaseServices.firestore,
                    auth = FirebaseServices.authRepository,
                    ownerUid = uidA,
                )
                try {
                    forgedRepo.addCourse(Course("forged_2", "CSC99999", "Hack", 4, semesterId, 1))
                    fail("Expected requireOwner() to reject foreign ownerUid")
                } catch (_: IllegalStateException) {
                    // Expected
                }

                // Conduct save must fail fast rather than faking RAM success.
                val repoB = FirestorePerformanceRepository(
                    db = FirebaseServices.firestore,
                    auth = FirebaseServices.authRepository,
                    ownerUid = uidB,
                )
                try {
                    repoB.saveConductRecord(ConductRecord("cr_1", semesterId, 20, 20, 20))
                    fail("Expected UnsupportedOperationException for conduct write before Rules V2 PR")
                } catch (_: UnsupportedOperationException) {
                    // Expected
                }
            }
        } finally {
            FirebaseServices.auth.signOut()
        }
    }

    private fun signInNewUser(prefix: String): String {
        assertTrue(FirebaseServices.usesEmulator)
        assertEquals("demo-uniflow", FirebaseServices.projectId)
        assertEmulatorReachable("Auth", 9099)
        assertEmulatorReachable("Firestore", 8080)

        val auth = FirebaseServices.auth
        auth.signOut()
        auth.firebaseAuthSettings.setAppVerificationDisabledForTesting(true)
        val email = "$prefix-${UUID.randomUUID()}@example.test"
        return checkNotNull(
            awaitTask(
                step = "createUser-$prefix",
                task = auth.createUserWithEmailAndPassword(email, UUID.randomUUID().toString()),
            ).user,
        ).uid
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
