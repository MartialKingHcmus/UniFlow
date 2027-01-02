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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import org.junit.runner.RunWith
import vn.hcmus.uniflow.core.firebase.FirebaseServices
import vn.hcmus.uniflow.core.firebase.FirestoreCourseRepository
import vn.hcmus.uniflow.core.firebase.FirestoreSemesterRepository
import vn.hcmus.uniflow.feature.learning.data.repository.AcademicCourseRepository
import vn.hcmus.uniflow.feature.performance.data.repository.FirestorePerformanceRepository
import vn.hcmus.uniflow.feature.performance.data.repository.PerformanceAcademicSummaryRepository
import vn.hcmus.uniflow.feature.performance.domain.model.AuditAllocationStatus
import vn.hcmus.uniflow.feature.performance.domain.model.ConductEntry
import vn.hcmus.uniflow.feature.performance.domain.model.ConductRecord
import vn.hcmus.uniflow.feature.performance.domain.model.Course
import vn.hcmus.uniflow.feature.performance.domain.model.CourseStatus
import vn.hcmus.uniflow.feature.performance.domain.model.CurriculumSourceType
import vn.hcmus.uniflow.feature.performance.domain.model.CurriculumVersion
import vn.hcmus.uniflow.feature.performance.domain.model.DegreeAuditReport
import vn.hcmus.uniflow.feature.performance.domain.model.GpaScenario
import vn.hcmus.uniflow.feature.performance.domain.model.GradingPolicy
import vn.hcmus.uniflow.feature.performance.domain.model.GraduationClassification
import vn.hcmus.uniflow.feature.performance.domain.model.GraduationGoal
import vn.hcmus.uniflow.feature.performance.domain.model.KnowledgeBlock
import vn.hcmus.uniflow.feature.performance.domain.model.ReportSectionKind
import vn.hcmus.uniflow.feature.performance.domain.model.ReportVersion
import vn.hcmus.uniflow.feature.performance.domain.model.RetakePolicy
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
        val semesterId = "demo-semester"
        val legacyCourseId = "demo-course-1"
        val eventId = "evt_cls_${UUID.randomUUID().toString().take(8)}"
        val seedCreatedAt = Timestamp(Date(1788220800000L)) // 2026-09-01T00:00:00Z

        try {
            // Seed exact v0 legacy shape from firebase/tests/emulator-smoke.mjs:92-94
            // (ONLY `courseCode`, NO `code` field, plus `status` and `createdAt`).
            awaitTask(
                "seed legacy semester",
                userDoc.collection("semesters").document(semesterId).set(
                    mapOf(
                        "label" to "Học kỳ demo",
                        "startDate" to "2026-09-01",
                        "endDate" to "2027-01-31",
                        "createdAt" to seedCreatedAt,
                    )
                ),
            )
            awaitTask(
                "seed v0 legacy course",
                userDoc.collection("courses").document(legacyCourseId).set(
                    mapOf(
                        "semesterId" to semesterId,
                        "courseCode" to "CSC1000",
                        "courseName" to "Môn demo",
                        "credits" to 3,
                        "status" to "STUDYING",
                        "createdAt" to seedCreatedAt,
                        "updatedAt" to seedCreatedAt,
                    )
                ),
            )
            awaitTask(
                "seed linked attempt",
                userDoc.collection("courseAttempts").document("att_demo_1").set(
                    mapOf(
                        "courseId" to legacyCourseId,
                        "semesterId" to semesterId,
                        "credits" to 3,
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
                        "title" to "Môn demo",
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
                            Course("c_csc1000", "csc1000", "Môn demo (Import v1)", 3, semesterId, 1, true, KnowledgeBlock.FOUNDATION),
                            Course("new_id_mad", "CSC13009", "MAD (Import v1)", 4, semesterId, 5, true, KnowledgeBlock.SPECIALIZED),
                            Course("tmp_new", "CSC14005", "Xử lý ảnh số", 4, semesterId, 6, false, KnowledgeBlock.ELECTIVE),
                        )
                    )
                }
                val secondMap = withTimeout(30_000) {
                    repoA.upsertCoursesReconciled(
                        listOf(
                            Course("c_csc1000", "CSC1000", "Môn demo (Reimport v2)", 3, semesterId, 1, true, KnowledgeBlock.FOUNDATION),
                            Course("other_id_mad", "csc13009", "MAD (Reimport v2)", 4, semesterId, 5, true, KnowledgeBlock.SPECIALIZED),
                        )
                    )
                }

                assertEquals(legacyCourseId, firstMap["CSC1000"])
                assertEquals("c_csc13009", firstMap["CSC13009"])
                assertEquals("c_csc14005", firstMap["CSC14005"])
                assertEquals(legacyCourseId, secondMap["CSC1000"])
                assertEquals("c_csc13009", secondMap["CSC13009"])
            }

            val allCourses = awaitTask(
                "list reconciled courses",
                userDoc.collection("courses").get(Source.SERVER),
            ).documents.associateBy { it.id }
            assertEquals(3, allCourses.size)
            assertTrue(allCourses.containsKey(legacyCourseId))
            assertFalse(allCourses.containsKey("c_csc1000"))

            val legacyDoc = allCourses[legacyCourseId]!!
            assertEquals("Môn demo (Reimport v2)", legacyDoc.getString("courseName"))
            assertEquals("CSC1000", legacyDoc.getString("code"))
            assertEquals("CSC1000", legacyDoc.getString("courseCode"))
            assertEquals("STUDYING", legacyDoc.getString("status"))
            assertEquals(seedCreatedAt, legacyDoc.getTimestamp("createdAt"))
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
    fun slugCollisionPreventionAndLegacyIdCollisionGuard() {
        val uidA = signInNewUser("perf-col")
        val userDoc = FirebaseServices.firestore.collection("users").document(uidA)
        val semesterId = "HK1_2026_2027"

        try {
            runBlocking {
                val repoA = FirestorePerformanceRepository(
                    db = FirebaseServices.firestore,
                    auth = FirebaseServices.authRepository,
                    ownerUid = uidA,
                )

                // Distinct normalized codes that used to collide on `c_csc_10001`.
                assertTrue(
                    withTimeout(30_000) {
                        repoA.addCourse(Course("t1", "CSC-10001", "Môn dấu gạch", 3, semesterId, 1))
                    }
                )
                assertTrue(
                    withTimeout(30_000) {
                        repoA.addCourse(Course("t2", "CSC 10001", "Môn dấu cách", 4, semesterId, 2))
                    }
                )

                val mapped = withTimeout(30_000) {
                    repoA.upsertCoursesReconciled(
                        listOf(
                            Course("r1", "CSC-10001", "Môn dấu gạch v2", 3, semesterId, 1),
                            Course("r2", "CSC 10001", "Môn dấu cách v2", 4, semesterId, 2),
                        )
                    )
                }
                val idDash = mapped["CSC-10001"]!!
                val idSpace = mapped["CSC 10001"]!!
                assertNotEquals(idDash, idSpace)

                withTimeout(30_000) { repoA.addRetakeAttempt(idDash) }
                withTimeout(30_000) { repoA.addRetakeAttempt(idSpace) }

                val coursesAfter = awaitTask(
                    "read distinct courses",
                    userDoc.collection("courses").get(Source.SERVER),
                ).documents.associateBy { it.id }
                assertEquals(2, coursesAfter.size)
                assertEquals("CSC-10001", coursesAfter[idDash]?.getString("courseCode"))
                assertEquals("CSC 10001", coursesAfter[idSpace]?.getString("courseCode"))

                // Seed legacy doc occupying canonical ID `c_csc20001` with a DIFFERENT courseCode.
                awaitTask(
                    "seed colliding legacy doc",
                    userDoc.collection("courses").document("c_csc20001").set(
                        mapOf(
                            "courseCode" to "OLD_20001",
                            "courseName" to "Môn cũ giữ nguyên",
                            "semesterId" to semesterId,
                            "credits" to 3,
                        )
                    ),
                )
                awaitTask(
                    "seed colliding legacy attempt",
                    userDoc.collection("courseAttempts").document("att_old_20001").set(
                        mapOf(
                            "courseId" to "c_csc20001",
                            "semesterId" to semesterId,
                            "credits" to 3,
                            "status" to "IN_PROGRESS",
                            "countsInGpa" to false,
                            "countsAsEarned" to false,
                            "components" to emptyList<Map<String, Any?>>(),
                        )
                    ),
                )

                try {
                    withTimeout(30_000) {
                        repoA.addCourse(Course("x", "CSC20001", "Không được ghi đè", 4, semesterId, 3))
                    }
                    fail("Expected IllegalStateException when addCourse collides with legacy doc ID")
                } catch (_: IllegalStateException) {
                    // Expected
                }

                try {
                    withTimeout(30_000) {
                        repoA.upsertCoursesReconciled(
                            listOf(Course("x", "CSC20001", "Không được ghi đè", 4, semesterId, 3))
                        )
                    }
                    fail("Expected IllegalStateException when upsertCoursesReconciled collides with legacy doc ID")
                } catch (_: IllegalStateException) {
                    // Expected
                }

                val intactDoc = awaitTask(
                    "verify legacy doc untouched",
                    userDoc.collection("courses").document("c_csc20001").get(Source.SERVER),
                )
                assertEquals("OLD_20001", intactDoc.getString("courseCode"))
                assertEquals("Môn cũ giữ nguyên", intactDoc.getString("courseName"))
                val intactAttempt = awaitTask(
                    "verify legacy attempt untouched",
                    userDoc.collection("courseAttempts").document("att_old_20001").get(Source.SERVER),
                )
                assertEquals("c_csc20001", intactAttempt.getString("courseId"))
            }
        } finally {
            FirebaseServices.auth.signOut()
        }
    }

    @Test
    fun concurrentAddRetakeAttemptAcrossTwoSessionsDoesNotOverwrite() {
        val uidA = signInNewUser("perf-conc")
        val userDoc = FirebaseServices.firestore.collection("users").document(uidA)
        val courseId = "c_csc13009"
        val semesterId = "HK1_2026_2027"

        try {
            runBlocking {
                val repoSession1 = FirestorePerformanceRepository(
                    db = FirebaseServices.firestore,
                    auth = FirebaseServices.authRepository,
                    ownerUid = uidA,
                )
                val repoSession2 = FirestorePerformanceRepository(
                    db = FirebaseServices.firestore,
                    auth = FirebaseServices.authRepository,
                    ownerUid = uidA,
                )
                assertTrue(
                    withTimeout(30_000) {
                        repoSession1.addCourse(Course("c", "CSC13009", "MAD", 4, semesterId, 5))
                    }
                )

                val jobs = listOf(
                    async(Dispatchers.IO) { withTimeout(30_000) { repoSession1.addRetakeAttempt(courseId) } },
                    async(Dispatchers.IO) { withTimeout(30_000) { repoSession2.addRetakeAttempt(courseId) } },
                )
                jobs.awaitAll()
            }

            val attempts = awaitTask(
                "read concurrent attempts",
                userDoc.collection("courseAttempts").whereEqualTo("courseId", courseId).get(Source.SERVER),
            ).documents
            assertEquals(2, attempts.size)
            assertEquals(setOf("att_${courseId}_1", "att_${courseId}_2"), attempts.map { it.id }.toSet())
            assertEquals(setOf(1L, 2L), attempts.map { it.getLong("attemptNumber") }.toSet())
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

            // Schema-invalid V2 curriculum write must be denied by merged PR #30 firestore.rules.
            assertPermissionDenied("invalid V2 curricula write") {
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
            }
        } finally {
            FirebaseServices.auth.signOut()
        }
    }

    @Test
    fun allSixV2CollectionsPersistReadBackImmutableAndCrossUserDenied() {
        val uidA = signInNewUser("perf-v2-a")
        val semesterId = "HK1_2026_2027"
        val scenarioId = "sc_v2_1"
        val curriculumId = "cv_v1_test"
        val auditId = "audit_v2_1"
        val reportId = "rep_v1_test"
        val termId = "cr_hk1_2026_2027"
        val entryId = "ce_v2_1"

        try {
            runBlocking {
                val repoA = FirestorePerformanceRepository(
                    db = FirebaseServices.firestore,
                    auth = FirebaseServices.authRepository,
                    ownerUid = uidA,
                )

                val goal = GraduationGoal(GraduationClassification.EXCELLENT, 3.6, 140)
                val policy = GradingPolicy(retakePolicy = RetakePolicy.LATEST, verifiedWithUniversity = true)
                val scenario = GpaScenario(scenarioId, "Cải thiện CTDL", mapOf("c_ctdl" to 3.5), 3.6, 1700000000L)
                val curriculum = CurriculumVersion(
                    id = curriculumId,
                    major = "Khoa học máy tính",
                    cohort = "K24",
                    versionNumber = 1,
                    sourceType = CurriculumSourceType.CSV,
                    items = listOf(Course("c_csc13009", "CSC13009", "MAD", 4, semesterId, 5)),
                    confirmedAtEpochMs = 1700000001L
                )
                val audit = DegreeAuditReport(
                    id = auditId,
                    curriculumVersionId = curriculumId,
                    allocationStatus = AuditAllocationStatus.OPTIMAL,
                    allocationResult = mapOf("CSC13009" to "blk_specialized"),
                    blockSummaries = emptyList(),
                    unknownRules = emptyList(),
                    missingMandatoryCourses = emptyList(),
                    totalEarnedCredits = 4,
                    totalRequiredCredits = 140,
                    computedAtEpochMs = 1700000002L
                )
                val report = ReportVersion(
                    id = reportId,
                    title = "Báo cáo học vụ HK1",
                    fromSemester = semesterId,
                    toSemester = semesterId,
                    includedSections = listOf(ReportSectionKind.GPA_SUMMARY),
                    includeSimulation = false,
                    pageCount = 2,
                    versionNumber = 1,
                    createdAtEpochMs = 1700000003L
                )
                val conductTerm = ConductRecord(termId, semesterId, 28, 25, 30)
                val conductEntry = ConductEntry(
                    id = entryId,
                    termId = termId,
                    criterionId = "c1_1",
                    title = "Chuyên cần đầy đủ",
                    points = 10.0,
                    createdAtEpochMs = 1700000004L
                )

                withTimeout(30_000) {
                    repoA.updateGraduationGoal(goal)
                    repoA.updateGradingPolicy(policy)
                    repoA.saveScenario(scenario)
                    repoA.saveCurriculumVersion(curriculum, replaceCourses = true)
                    repoA.saveDegreeAuditSnapshot(audit)
                    repoA.saveReportVersion(report)
                    repoA.saveConductRecord(conductTerm)
                    repoA.saveConductEntry(conductEntry)
                }

                // Restart / Read-back using a brand-new repository instance (zero shared RAM).
                val freshRepo = FirestorePerformanceRepository(
                    db = FirebaseServices.firestore,
                    auth = FirebaseServices.authRepository,
                    ownerUid = uidA,
                )
                val goalBack = withTimeout(30_000) {
                    freshRepo.observeGraduationGoal().first { it.totalRequiredCredits == 140 }
                }
                assertEquals(GraduationClassification.EXCELLENT, goalBack.classification)
                val policyBack = withTimeout(30_000) {
                    freshRepo.observeGradingPolicy().first { it.retakePolicy == RetakePolicy.LATEST }
                }
                assertTrue(policyBack.verifiedWithUniversity)
                val scenariosBack = withTimeout(30_000) {
                    freshRepo.observeScenarios().first { list -> list.any { it.id == scenarioId } }
                }
                assertEquals("Cải thiện CTDL", scenariosBack.first { it.id == scenarioId }.name)
                val curriculaBack = withTimeout(30_000) {
                    freshRepo.observeCurriculumVersions().first { list -> list.any { it.id == curriculumId } }
                }
                assertEquals("Khoa học máy tính", curriculaBack.first { it.id == curriculumId }.major)
                val auditBack = withTimeout(30_000) {
                    freshRepo.observeLatestDegreeAudit().first { it?.id == auditId }
                }
                assertEquals(curriculumId, auditBack?.curriculumVersionId)
                val reportsBack = withTimeout(30_000) {
                    freshRepo.observeReportVersions().first { list -> list.any { it.id == reportId } }
                }
                assertEquals("Báo cáo học vụ HK1", reportsBack.first { it.id == reportId }.title)
                val termsBack = withTimeout(30_000) {
                    freshRepo.observeConductRecords().first { list -> list.any { it.id == termId } }
                }
                assertEquals(83, termsBack.first { it.id == termId }.totalScore)
                val entriesBack = withTimeout(30_000) {
                    freshRepo.observeConductEntries(termId).first { list -> list.any { it.id == entryId } }
                }
                assertEquals("Chuyên cần đầy đủ", entriesBack.first { it.id == entryId }.title)

                // Immutable snapshots must deny overwrites under PR #30 Rules.
                assertPermissionDenied("overwrite immutable curriculumVersion") {
                    runBlocking { repoA.saveCurriculumVersion(curriculum, replaceCourses = false) }
                }
                assertPermissionDenied("overwrite immutable degreeAudit") {
                    runBlocking { repoA.saveDegreeAuditSnapshot(audit) }
                }
                assertPermissionDenied("overwrite immutable reportVersion") {
                    runBlocking { repoA.saveReportVersion(report) }
                }
            }

            // Switch to User B and verify cross-UID PERMISSION_DENIED on all 6 V2 collections.
            signInNewUser("perf-v2-b")
            val userADoc = FirebaseServices.firestore.collection("users").document(uidA)
            val protectedPaths = listOf(
                "gradingPolicies/goal",
                "gradingPolicies/default",
                "gpaScenarios/$scenarioId",
                "curricula/default/versions/$curriculumId",
                "degreeAudits/$auditId",
                "reportVersions/$reportId",
                "conductTerms/$termId",
                "conductTerms/$termId/entries/$entryId",
            )
            for (path in protectedPaths) {
                assertPermissionDenied("B cannot read A $path") {
                    awaitTask("read $path", FirebaseServices.firestore.document("users/$uidA/$path").get(Source.SERVER))
                }
            }
        } finally {
            FirebaseServices.auth.signOut()
        }
    }

    @Test
    fun saveCurriculumVersionAtomicNoPartialWriteAndReconcilesLegacyV0() {
        val uidA = signInNewUser("perf-atomic")
        val userDoc = FirebaseServices.firestore.collection("users").document(uidA)
        val semesterId = "demo-semester"
        val legacyCourseId = "demo-course-1"
        val seedCreatedAt = Timestamp(Date(1788220800000L))

        try {
            awaitTask(
                "seed v0 legacy semester",
                userDoc.collection("semesters").document(semesterId).set(
                    mapOf("label" to "Học kỳ demo", "createdAt" to seedCreatedAt)
                ),
            )
            awaitTask(
                "seed v0 legacy course",
                userDoc.collection("courses").document(legacyCourseId).set(
                    mapOf(
                        "semesterId" to semesterId,
                        "courseCode" to "CSC1000",
                        "courseName" to "Môn demo",
                        "credits" to 3,
                        "status" to "STUDYING",
                        "createdAt" to seedCreatedAt,
                        "updatedAt" to seedCreatedAt,
                    )
                ),
            )

            runBlocking {
                val repoA = FirestorePerformanceRepository(
                    db = FirebaseServices.firestore,
                    auth = FirebaseServices.authRepository,
                    ownerUid = uidA,
                )
                val validVersion = CurriculumVersion(
                    id = "cv_atomic_1",
                    major = "CNTT",
                    cohort = "K24",
                    versionNumber = 1,
                    sourceType = CurriculumSourceType.CSV,
                    items = listOf(
                        Course("c_csc1000", "csc1000", "Môn demo (CTĐT v1)", 3, semesterId, 1),
                        Course("tmp_mad", "CSC13009", "MAD", 4, semesterId, 5),
                    ),
                    confirmedAtEpochMs = 1700000010L
                )
                withTimeout(30_000) { repoA.saveCurriculumVersion(validVersion, replaceCourses = true) }

                val coursesAfterValid = awaitTask(
                    "read reconciled courses",
                    userDoc.collection("courses").get(Source.SERVER),
                ).documents.associateBy { it.id }
                assertEquals(2, coursesAfterValid.size)
                assertTrue(coursesAfterValid.containsKey(legacyCourseId))
                assertFalse(coursesAfterValid.containsKey("c_csc1000"))
                assertEquals("STUDYING", coursesAfterValid[legacyCourseId]?.getString("status"))
                assertEquals(seedCreatedAt, coursesAfterValid[legacyCourseId]?.getTimestamp("createdAt"))
                assertTrue(coursesAfterValid.containsKey("c_csc13009"))

                // Stored curriculumVersion.items must hold reconciled legacy doc ID!
                val storedVersion = withTimeout(30_000) {
                    repoA.observeCurriculumVersions().first { list -> list.any { it.id == "cv_atomic_1" } }
                        .first { it.id == "cv_atomic_1" }
                }
                assertEquals(
                    setOf(legacyCourseId, "c_csc13009"),
                    storedVersion.items.map { it.id }.toSet()
                )

                // NO PARTIAL WRITE: duplicate immutable version ID carrying new course CSC99999 must roll back!
                val failingVersion = validVersion.copy(
                    id = "cv_atomic_1", // immutable create rejects duplicate ID
                    versionNumber = 2,
                    items = listOf(
                        Course("tmp_new", "CSC99999", "Không được ghi lẻ", 4, semesterId, 6)
                    )
                )
                assertPermissionDenied("duplicate immutable curriculumVersion rolls back batch") {
                    runBlocking { repoA.saveCurriculumVersion(failingVersion, replaceCourses = true) }
                }

                val coursesAfterFail = awaitTask(
                    "verify no partial course write",
                    userDoc.collection("courses").get(Source.SERVER),
                ).documents.associateBy { it.id }
                assertEquals(2, coursesAfterFail.size)
                assertFalse(coursesAfterFail.containsKey("c_csc99999"))
            }
        } finally {
            FirebaseServices.auth.signOut()
        }
    }

    @Test
    fun tv4ProducerWritesAreObservedByTv2AcademicCourseRepositoryWithAccountIsolation() {
        val uidA = signInNewUser("perf-tv2-a")
        val userADoc = FirebaseServices.firestore.collection("users").document(uidA)
        val semesterId = "demo-semester"
        val legacyCourseId = "demo-course-1"

        try {
            // Seed exact v0 legacy course doc (`courseCode` only, no `code`).
            awaitTask(
                "seed v0 semester",
                userADoc.collection("semesters").document(semesterId).set(mapOf("label" to "Học kỳ demo")),
            )
            awaitTask(
                "seed v0 course",
                userADoc.collection("courses").document(legacyCourseId).set(
                    mapOf(
                        "semesterId" to semesterId,
                        "courseCode" to "CSC1000",
                        "courseName" to "Môn demo",
                        "credits" to 3,
                    )
                ),
            )

            val tv2RepoA = AcademicCourseRepository(
                ownerUid = uidA,
                courses = FirebaseServices.courseRepository,
                semesters = FirebaseServices.semesterRepository,
            )

            runBlocking {
                val tv4RepoA = FirestorePerformanceRepository(
                    db = FirebaseServices.firestore,
                    auth = FirebaseServices.authRepository,
                    ownerUid = uidA,
                )
                assertTrue(
                    withTimeout(30_000) {
                        tv4RepoA.addCourse(Course("ignored", "CSC13009", "MAD", 4, "HK1_2026_2027", 5))
                    }
                )
                val cv = CurriculumVersion(
                    id = "cv_tv2_sync_1",
                    major = "CNTT",
                    cohort = "K24",
                    versionNumber = 1,
                    sourceType = CurriculumSourceType.CSV,
                    items = listOf(
                        Course("c_csc1000", "CSC1000", "Môn demo (Đồng bộ TV2)", 3, semesterId, 1),
                        Course("tmp_ai", "CSC14003", "Cơ sở AI", 4, "HK1_2026_2027", 6),
                    ),
                    confirmedAtEpochMs = 1700000050L,
                )
                withTimeout(30_000) { tv4RepoA.saveCurriculumVersion(cv, replaceCourses = true) }

                val tv2Semesters = withTimeout(30_000) {
                    tv2RepoA.observeSemesters().first { res -> res.getOrNull()?.size == 2 }.getOrThrow()
                }
                assertEquals(setOf(semesterId, "HK1_2026_2027"), tv2Semesters.map { it.semesterId }.toSet())

                val demoCourses = withTimeout(30_000) {
                    tv2RepoA.observeCoursesBySemester(semesterId)
                        .first { res -> res.getOrNull()?.any { it.courseId == legacyCourseId && it.title.contains("TV2") } == true }
                        .getOrThrow()
                }
                assertEquals(1, demoCourses.size)
                assertEquals(legacyCourseId, demoCourses.single().courseId)
                assertEquals("CSC1000", demoCourses.single().code)
                assertEquals("Môn demo (Đồng bộ TV2)", demoCourses.single().title)

                val hk1Courses = withTimeout(30_000) {
                    tv2RepoA.observeCoursesBySemester("HK1_2026_2027")
                        .first { res -> res.getOrNull()?.size == 2 }
                        .getOrThrow()
                }
                assertEquals(setOf("CSC13009", "CSC14003"), hk1Courses.map { it.code }.toSet())
            }

            // Switch to User B: A's TV2 AcademicCourseRepository must fail closed; B sees only B's courses.
            val uidB = signInNewUser("perf-tv2-b")
            runBlocking {
                val tv4RepoB = FirestorePerformanceRepository(
                    db = FirebaseServices.firestore,
                    auth = FirebaseServices.authRepository,
                    ownerUid = uidB,
                )
                assertTrue(
                    withTimeout(30_000) {
                        tv4RepoB.addCourse(Course("b_only", "CSC20002", "Môn riêng B", 3, "HK1_2026_2027", 1))
                    }
                )
                assertTrue(withTimeout(20_000) { tv2RepoA.observeSemesters().first().isFailure })

                val tv2RepoB = AcademicCourseRepository(
                    ownerUid = uidB,
                    courses = FirebaseServices.courseRepository,
                    semesters = FirebaseServices.semesterRepository,
                )
                val bCourses = withTimeout(30_000) {
                    tv2RepoB.observeCoursesBySemester("HK1_2026_2027")
                        .first { res -> res.getOrNull()?.isNotEmpty() == true }
                        .getOrThrow()
                }
                assertEquals(listOf("CSC20002"), bCourses.map { it.code })
            }
        } finally {
            FirebaseServices.auth.signOut()
        }
    }

    @Test
    fun gradingPolicyScaleTablePersistsUnderRulesAndDrivesSaveAssessments() {
        val uidA = signInNewUser("perf-scale")
        val courseId = "c_csc10004"

        try {
            runBlocking {
                val repoA = FirestorePerformanceRepository(
                    db = FirebaseServices.firestore,
                    auth = FirebaseServices.authRepository,
                    ownerUid = uidA,
                )
                val hcmusPolicy = GradingPolicy(
                    retakePolicy = RetakePolicy.LATEST,
                    verifiedWithUniversity = false,
                    scaleTable = GradingPolicy.hcmusDraftScaleTable(),
                )
                withTimeout(30_000) {
                    repoA.updateGradingPolicy(hcmusPolicy)
                    repoA.addCourse(Course(courseId, "CSC10004", "CTDL & GT", 4, "HK1_2026_2027", 3))
                    repoA.addRetakeAttempt(courseId)
                }

                // Read back via brand-new repo instance to confirm Firestore persistence under PR #30 Rules.
                val freshRepo = FirestorePerformanceRepository(
                    db = FirebaseServices.firestore,
                    auth = FirebaseServices.authRepository,
                    ownerUid = uidA,
                )
                val loadedPolicy = withTimeout(30_000) {
                    freshRepo.observeGradingPolicy().first { it.retakePolicy == RetakePolicy.LATEST }
                }
                assertFalse(loadedPolicy.verifiedWithUniversity)
                assertEquals(GradingPolicy.hcmusDraftScaleTable(), loadedPolicy.scaleTable)

                // Save 4.5 score -> under HCMUS draft (>= 5.0 pass) it MUST persist as FAILED / F / 0.0 / countsAsEarned=false.
                val attemptId = "att_${courseId}_1"
                withTimeout(30_000) {
                    freshRepo.saveAssessments(
                        attemptId,
                        listOf(
                            AssessmentScore("Quá trình", 40.0, 4.5),
                            AssessmentScore("Cuối kỳ", 60.0, 4.5),
                        ),
                    )
                }
                val raw = awaitTask(
                    "read graded attempt under HCMUS draft scale",
                    FirebaseServices.firestore.collection("users").document(uidA)
                        .collection("courseAttempts").document(attemptId)
                        .get(Source.SERVER),
                ).data!!
                assertEquals(4.5, (raw["finalScore10"] as Number).toDouble(), 0.01)
                assertEquals(0.0, (raw["grade4"] as Number).toDouble(), 0.01)
                assertEquals("F", raw["letterGrade"])
                assertEquals("FAILED", raw["status"])
                assertEquals(false, raw["countsAsEarned"])
            }
        } finally {
            FirebaseServices.auth.signOut()
        }
    }

    @Test
    fun academicSummaryContractProducerIsolationAndConsumerReadBack() {
        val uidA = signInNewUser("perf-summary")
        try {
            runBlocking {
                val repoA = FirestorePerformanceRepository(
                    db = FirebaseServices.firestore,
                    auth = FirebaseServices.authRepository,
                    ownerUid = uidA,
                )
                val summaryRepoA = PerformanceAcademicSummaryRepository(uidA, repoA)

                // Empty user: nullable GPA stays null, complete stays false.
                val emptySummary = withTimeout(30_000) { summaryRepoA.getForOwner(uidA) }
                assertNotNull(emptySummary)
                assertNull(emptySummary!!.gpa)
                assertNull(emptySummary.gpaScale)
                assertEquals(0, emptySummary.earnedCredits)
                assertEquals(0, emptySummary.gpaCredits)
                assertFalse(emptySummary.complete)

                // Seed 3 courses (including PE001 exempt) + HCMUS draft policy + semester + conduct entry.
                val cs1 = Course("c_csc10001", "CSC10001", "Nhập môn lập trình", 4, "HK1_2026_2027", 1, true, KnowledgeBlock.FOUNDATION)
                val cs4 = Course("c_csc10004", "CSC10004", "CTDL & Giải thuật", 4, "HK1_2026_2027", 2, true, KnowledgeBlock.FOUNDATION)
                val pe = Course(
                    id = "c_pe001",
                    code = "PE001",
                    name = "Giáo dục thể chất",
                    credits = 2,
                    semester = "HK1_2026_2027",
                    semesterNumber = 1,
                    isRequired = true,
                    knowledgeBlock = KnowledgeBlock.GENERAL,
                    countsInGpa = false,
                    countsTowardEarnedCredits = false,
                )
                withTimeout(30_000) {
                    repoA.updateGradingPolicy(
                        GradingPolicy(
                            retakePolicy = RetakePolicy.BEST,
                            verifiedWithUniversity = false,
                            scaleTable = GradingPolicy.hcmusDraftScaleTable(),
                        )
                    )
                    repoA.addCourse(cs1)
                    repoA.addCourse(cs4)
                    repoA.addCourse(pe)
                    repoA.addRetakeAttempt(cs1.id)
                    repoA.addRetakeAttempt(cs4.id)
                    repoA.addRetakeAttempt(pe.id)
                    repoA.saveAssessments("att_${cs1.id}_1", listOf(AssessmentScore("Cuối kỳ", 100.0, 8.5)))
                    repoA.saveAssessments("att_${cs4.id}_1", listOf(AssessmentScore("Cuối kỳ", 100.0, 4.5)))
                    repoA.saveAssessments("att_${pe.id}_1", listOf(AssessmentScore("Cuối kỳ", 100.0, 8.0)))
                    repoA.saveConductRecord(ConductRecord("HK1_2026_2027", "HK1_2026_2027", 20, 15, 10))
                    repoA.saveConductEntry(
                        ConductEntry(
                            id = "ce_sum_1",
                            termId = "HK1_2026_2027",
                            criterionId = "c4_2",
                            title = "Hoạt động cộng đồng",
                            points = 5.0,
                            createdAtEpochMs = System.currentTimeMillis(),
                        )
                    )
                }

                // Owner summary matches HCMUS draft scale with PE001 excluded.
                val computed = withTimeout(30_000) { summaryRepoA.getForOwner(uidA) }!!
                assertEquals(2.0, computed.gpa!!, 0.001)
                assertEquals(4.0, computed.gpaScale!!, 0.001)
                assertEquals(8, computed.gpaCredits)
                assertEquals(4, computed.earnedCredits)
                assertEquals(5.0, computed.conductScore!!, 0.001)
                assertFalse(computed.complete)
                assertNull(summaryRepoA.getForOwner("other_uid"))

                // Shared consumer adapters read canonical IDs, courseCode/courseName, and semester.
                val courseRefs = withTimeout(30_000) {
                    FirestoreCourseRepository(FirebaseServices.firestore, FirebaseServices.authRepository)
                        .observeCourses(uidA)
                        .first { it.size == 3 }
                }
                assertEquals(setOf("c_csc10001", "c_csc10004", "c_pe001"), courseRefs.map { it.courseId }.toSet())
                assertEquals(setOf("CSC10001", "CSC10004", "PE001"), courseRefs.map { it.code }.toSet())

                val semRefs = withTimeout(30_000) {
                    FirestoreSemesterRepository(FirebaseServices.firestore, FirebaseServices.authRepository)
                        .observeSemesters(uidA)
                        .first { it.isNotEmpty() }
                }
                assertTrue(semRefs.any { it.semesterId == "HK1_2026_2027" || it.label.contains("HK1") })
            }
        } finally {
            FirebaseServices.auth.signOut()
        }
    }

    @Test
    fun sessionLogoutInFlightCancelsListenersAndRestartPersistsServerData() {
        assertTrue(FirebaseServices.usesEmulator)
        assertEquals("demo-uniflow", FirebaseServices.projectId)
        assertEmulatorReachable("Auth", 9099)
        assertEmulatorReachable("Firestore", 8080)

        val auth = FirebaseServices.auth
        auth.signOut()
        auth.firebaseAuthSettings.setAppVerificationDisabledForTesting(true)
        val email = "perf-session-${UUID.randomUUID()}@example.test"
        val password = UUID.randomUUID().toString()
        val uid = checkNotNull(
            awaitTask("createUser-session", auth.createUserWithEmailAndPassword(email, password)).user
        ).uid

        try {
            runBlocking {
                val repoA = FirestorePerformanceRepository(
                    db = FirebaseServices.firestore,
                    auth = FirebaseServices.authRepository,
                    ownerUid = uid,
                )
                val pe = Course(
                    id = "c_pe001",
                    code = "PE001",
                    name = "Giáo dục thể chất",
                    credits = 2,
                    semester = "HK1_2026_2027",
                    semesterNumber = 1,
                    isRequired = true,
                    knowledgeBlock = KnowledgeBlock.GENERAL,
                    countsInGpa = false,
                    countsTowardEarnedCredits = false,
                )
                val cs1 = Course("c_csc10001", "CSC10001", "Nhập môn lập trình", 4, "HK1_2026_2027", 1)
                withTimeout(30_000) {
                    repoA.addCourse(cs1)
                    repoA.addCourse(pe)
                    repoA.updateGradingPolicy(
                        GradingPolicy(
                            retakePolicy = RetakePolicy.LATEST,
                            verifiedWithUniversity = false,
                            scaleTable = GradingPolicy.hcmusDraftScaleTable(),
                        )
                    )
                    repoA.saveConductEntry(
                        ConductEntry(
                            id = "ce_restart_1",
                            termId = "HK1_2026_2027",
                            criterionId = "c4_2",
                            title = "Minh chứng bền vững",
                            points = 4.0,
                            createdAtEpochMs = System.currentTimeMillis(),
                        )
                    )
                }

                // Wait until both listeners receive initial emissions before logging out mid-stream.
                val firstCourseEmission = kotlinx.coroutines.CompletableDeferred<Unit>()
                val firstConductEmission = kotlinx.coroutines.CompletableDeferred<Unit>()
                val coursesJob = launch {
                    repoA.observeCourses().collect { list ->
                        if (list.size == 2 && !firstCourseEmission.isCompleted) {
                            firstCourseEmission.complete(Unit)
                        }
                    }
                }
                val conductJob = launch {
                    repoA.observeConductEntries("HK1_2026_2027").collect { list ->
                        if (list.isNotEmpty() && !firstConductEmission.isCompleted) {
                            firstConductEmission.complete(Unit)
                        }
                    }
                }
                withTimeout(20_000) {
                    firstCourseEmission.await()
                    firstConductEmission.await()
                }

                // SESSION-01: logout while listeners are active must close them cleanly and block further writes.
                auth.signOut()
                withTimeout(10_000) {
                    coursesJob.join()
                    conductJob.join()
                }
                var rejectedAfterLogout = false
                try {
                    repoA.addCourse(Course("c_blocked", "BLK101", "Blocked", 3, "HK1_2026_2027", 1))
                } catch (e: IllegalStateException) {
                    rejectedAfterLogout = true
                }
                assertTrue("Expected post-logout write rejection", rejectedAfterLogout)

                // RESTART-01: re-sign in same user and read back via brand-new repository instance.
                awaitTask("reSignIn-session", auth.signInWithEmailAndPassword(email, password))
                val freshRepo = FirestorePerformanceRepository(
                    db = FirebaseServices.firestore,
                    auth = FirebaseServices.authRepository,
                    ownerUid = uid,
                )
                val persistedCourses = withTimeout(20_000) {
                    freshRepo.observeCourses().first { it.size == 2 }
                }
                val persistedPe = persistedCourses.first { it.id == "c_pe001" }
                assertFalse(persistedPe.countsInGpa)
                assertFalse(persistedPe.countsTowardEarnedCredits)

                val persistedPolicy = withTimeout(20_000) {
                    freshRepo.observeGradingPolicy().first { it.retakePolicy == RetakePolicy.LATEST }
                }
                assertEquals(GradingPolicy.hcmusDraftScaleTable(), persistedPolicy.scaleTable)

                val persistedEntries = withTimeout(20_000) {
                    freshRepo.observeConductEntries("HK1_2026_2027").first { it.any { e -> e.id == "ce_restart_1" } }
                }
                assertEquals("Minh chứng bền vững", persistedEntries.first { it.id == "ce_restart_1" }.title)
            }
        } finally {
            auth.signOut()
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
