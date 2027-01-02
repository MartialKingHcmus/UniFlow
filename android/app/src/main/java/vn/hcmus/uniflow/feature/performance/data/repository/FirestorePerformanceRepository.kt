package vn.hcmus.uniflow.feature.performance.data.repository

import com.google.android.gms.tasks.Task
import com.google.firebase.firestore.CollectionReference
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import com.google.firebase.firestore.Source
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import vn.hcmus.uniflow.core.auth.AuthRepository
import vn.hcmus.uniflow.core.auth.AuthState
import vn.hcmus.uniflow.feature.performance.data.mapper.FirestorePerformanceMapper
import vn.hcmus.uniflow.feature.performance.domain.model.ConductEntry
import vn.hcmus.uniflow.feature.performance.domain.model.ConductRecord
import vn.hcmus.uniflow.feature.performance.domain.model.Course
import vn.hcmus.uniflow.feature.performance.domain.model.CourseAttempt
import vn.hcmus.uniflow.feature.performance.domain.model.CourseIdPolicy
import vn.hcmus.uniflow.feature.performance.domain.model.CourseStatus
import vn.hcmus.uniflow.feature.performance.domain.model.CurriculumVersion
import vn.hcmus.uniflow.feature.performance.domain.model.DegreeAuditReport
import vn.hcmus.uniflow.feature.performance.domain.model.GpaScenario
import vn.hcmus.uniflow.feature.performance.domain.model.GradingPolicy
import vn.hcmus.uniflow.feature.performance.domain.model.GraduationGoal
import vn.hcmus.uniflow.feature.performance.domain.model.ReportVersion
import vn.hcmus.uniflow.feature.performance.domain.repository.PerformanceRepository
import vn.hcmus.uniflow.feature.performance.domain.usecase.AssessmentScore
import vn.hcmus.uniflow.feature.performance.domain.usecase.CalculateGpaUseCase

/**
 * Real Firestore-backed [PerformanceRepository] for TV4 (`16`–`20`), scoped strictly by [ownerUid].
 *
 * - Preserves 100% of PR #31 producer guarantees:
 *   - Collision-free `CourseIdPolicy`, dual-read `code`/`courseCode`, metadata preservation.
 *   - Transaction create-if-absent in `addCourse` and concurrent-safe retry loop in `addRetakeAttempt`.
 *   - Canonical `SCHEMA_V2.md` §5 `courseAttempts` writes with dual-read migration for legacy V1.
 * - ZERO RAM fallbacks: all 6 V2 collections (`gpaScenarios`, `gradingPolicies`,
 *   `curricula/{id}/versions`, `degreeAudits`, `reportVersions`, `conductTerms` + `entries`)
 *   read and write directly to Firestore under PR #30 owner-only Rules, propagating errors honestly.
 * - `saveCurriculumVersion` reconciles courses by normalized `code`/`courseCode` and writes
 *   `semesters` + `courses` + immutable `curriculumVersion` in a SINGLE atomic `WriteBatch`
 *   (zero partial writes).
 */
class FirestorePerformanceRepository(
    private val db: FirebaseFirestore,
    private val auth: AuthRepository,
    private val ownerUid: String,
    private val gpaUseCase: CalculateGpaUseCase = CalculateGpaUseCase()
) : PerformanceRepository {

    override val supportsConductPersistence: Boolean = true

    private val mutex = Mutex()

    override fun observeCourses(): Flow<List<Course>> = observeCollection(coursesCol()) { snapshot ->
        snapshot.documents.mapNotNull { doc -> FirestorePerformanceMapper.mapCourse(doc.id, doc.data) }
            .sortedWith(compareBy<Course>({ it.semesterNumber }, { it.code }))
    }

    override suspend fun addCourse(course: Course): Boolean = mutex.withLock {
        requireOwner()
        val normalizedCode = CourseIdPolicy.normalizeCourseCode(course.code)
        val canonicalId = CourseIdPolicy.canonicalCourseId(normalizedCode)
        val existing = coursesCol().get(Source.SERVER).awaitResult()
            .documents.mapNotNull { FirestorePerformanceMapper.mapCourse(it.id, it.data) }
        if (existing.any { CourseIdPolicy.normalizeCourseCode(it.code) == normalizedCode }) {
            return@withLock false
        }
        val occupant = existing.firstOrNull { it.id == canonicalId }
        if (occupant != null) {
            throw IllegalStateException(
                "Xung đột ID tài liệu '$canonicalId': đã thuộc về môn '${occupant.code}', không thể ghi bằng mã '$normalizedCode'."
            )
        }

        val cleanCourse = course.copy(
            id = canonicalId,
            code = normalizedCode,
            name = course.name.trim(),
            semester = course.semester.trim()
        )
        val semId = cleanCourse.semester
        val courseRef = coursesCol().document(canonicalId)
        val semesterRef = semestersCol().document(semId)

        db.runTransaction { tx ->
            val snap = tx.get(courseRef)
            if (snap.exists()) {
                val existingCourse = FirestorePerformanceMapper.mapCourse(snap.id, snap.data)
                if (existingCourse != null && CourseIdPolicy.normalizeCourseCode(existingCourse.code) == normalizedCode) {
                    return@runTransaction false
                }
                val otherCode = existingCourse?.code ?: snap.id
                throw IllegalStateException(
                    "Xung đột ID tài liệu '$canonicalId': tài liệu đã tồn tại với mã '$otherCode'."
                )
            }
            tx.set(
                semesterRef,
                FirestorePerformanceMapper.semesterToMap(semId, cleanCourse.semesterNumber) +
                    ("updatedAt" to FieldValue.serverTimestamp()),
                SetOptions.merge()
            )
            tx.set(
                courseRef,
                FirestorePerformanceMapper.courseToMap(cleanCourse) + mapOf(
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            true
        }.awaitResult()
    }

    override suspend fun upsertCoursesReconciled(courses: List<Course>): Map<String, String> = mutex.withLock {
        requireOwner()
        if (courses.isEmpty()) return@withLock emptyMap()

        val existing = coursesCol().get(Source.SERVER).awaitResult()
            .documents.mapNotNull { FirestorePerformanceMapper.mapCourse(it.id, it.data) }
        val reconciled = CourseIdPolicy.reconcileCoursesByCode(existing, courses)
        val writtenSemesters = mutableSetOf<String>()

        for (chunk in reconciled.resolvedCourses.chunked(BATCH_COURSE_CHUNK_SIZE)) {
            val batch = db.batch()
            for (course in chunk) {
                val semId = course.semester.trim()
                if (semId.isNotEmpty() && writtenSemesters.add(semId)) {
                    batch.set(
                        semestersCol().document(semId),
                        FirestorePerformanceMapper.semesterToMap(semId, course.semesterNumber) +
                            ("updatedAt" to FieldValue.serverTimestamp()),
                        SetOptions.merge()
                    )
                }
                val payload = FirestorePerformanceMapper.courseToMap(course) +
                    if (course.id in reconciled.createdIds) {
                        mapOf(
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    } else {
                        mapOf("updatedAt" to FieldValue.serverTimestamp())
                    }
                batch.set(
                    coursesCol().document(course.id),
                    payload,
                    SetOptions.merge()
                )
            }
            batch.commit().awaitResult()
        }
        reconciled.codeToCourseId
    }

    override fun observeCourseAttempts(): Flow<List<CourseAttempt>> = observeCollection(attemptsCol()) { snapshot ->
        snapshot.documents.mapNotNull { doc ->
            FirestorePerformanceMapper.mapAttempt(doc.id, ownerUid, doc.data)
        }.sortedWith(compareBy<CourseAttempt>({ it.courseId }, { it.attemptNumber }))
    }

    override suspend fun saveAssessments(attemptId: String, assessments: List<AssessmentScore>) {
        mutex.withLock {
            requireOwner()
            val ref = attemptsCol().document(attemptId)
            val snap = ref.get(Source.SERVER).awaitResult()
            val current = FirestorePerformanceMapper.mapAttempt(snap.id, ownerUid, snap.data)
                ?: throw NoSuchElementException("Không tìm thấy lượt học $attemptId")

            val courseSnap = coursesCol().document(current.courseId).get(Source.SERVER).awaitResult()
            val course = FirestorePerformanceMapper.mapCourse(courseSnap.id, courseSnap.data)
            val resolvedSemesterId = course?.semester ?: current.semesterId
            val resolvedCredits = course?.credits ?: current.credits

            val policySnap = policiesCol().document("default").get(Source.SERVER).awaitResult()
            val policy = FirestorePerformanceMapper.mapPolicy("default", policySnap.data)

            val weighted = gpaUseCase.calculateWeightedScore10(assessments)
            val converted = weighted?.let { gpaUseCase.toScore4AndLetter(it, policy.scaleTable) }
            val passed = weighted?.let { gpaUseCase.isPassingScore(it, policy.scaleTable) } ?: false
            val effGpaEligible = (course?.countsInGpa ?: true) && current.gpaEligible
            val effEarnedEligible = (course?.countsTowardEarnedCredits ?: true) && current.earnedCreditEligible
            val updated = current.copy(
                semesterId = resolvedSemesterId,
                credits = resolvedCredits,
                assessments = assessments,
                score10 = weighted,
                score4 = converted?.first,
                letterGrade = converted?.second,
                isPassed = passed,
                countsTowardGpa = effGpaEligible && weighted != null,
                countsAsEarned = effEarnedEligible && passed,
                gpaEligible = effGpaEligible,
                earnedCreditEligible = effEarnedEligible,
                status = when {
                    weighted == null -> CourseStatus.STUDYING
                    passed -> CourseStatus.PASSED
                    else -> CourseStatus.FAILED
                }
            )
            // Write without merge so migrated legacy documents drop deprecated keys cleanly.
            ref.set(
                FirestorePerformanceMapper.attemptToMap(updated) +
                    ("updatedAt" to FieldValue.serverTimestamp())
            ).awaitResult()
        }
    }

    override suspend fun addRetakeAttempt(courseId: String) {
        requireOwner()
        val existing = attemptsCol().whereEqualTo("courseId", courseId).get(Source.SERVER).awaitResult()
            .documents.mapNotNull { FirestorePerformanceMapper.mapAttempt(it.id, ownerUid, it.data) }
        var candidateNumber = (existing.maxOfOrNull { it.attemptNumber } ?: 0) + 1
        val defaultAssessments = listOf(
            AssessmentScore("Quá trình", 30.0, null),
            AssessmentScore("Giữa kỳ", 20.0, null),
            AssessmentScore("Cuối kỳ", 50.0, null)
        )
        val courseRef = coursesCol().document(courseId)

        repeat(MAX_RETAKE_CLAIM_RETRIES) {
            requireOwner()
            val attemptId = "att_${courseId}_$candidateNumber"
            val targetRef = attemptsCol().document(attemptId)
            val claimed = db.runTransaction { tx ->
                val courseSnap = tx.get(courseRef)
                val course = FirestorePerformanceMapper.mapCourse(courseSnap.id, courseSnap.data)
                    ?: throw NoSuchElementException("Không tìm thấy môn học $courseId")
                val targetSnap = tx.get(targetRef)
                if (targetSnap.exists()) {
                    return@runTransaction false
                }
                val retake = CourseAttempt(
                    id = attemptId,
                    userId = ownerUid,
                    courseId = courseId,
                    attemptNumber = candidateNumber,
                    status = CourseStatus.STUDYING,
                    isPassed = false,
                    countsTowardGpa = false,
                    countsAsEarned = false,
                    gpaEligible = course.countsInGpa,
                    earnedCreditEligible = course.countsTowardEarnedCredits,
                    assessments = defaultAssessments,
                    semesterId = course.semester,
                    credits = course.credits
                )
                tx.set(
                    targetRef,
                    FirestorePerformanceMapper.attemptToMap(retake) +
                        ("updatedAt" to FieldValue.serverTimestamp())
                )
                true
            }.awaitResult()
            if (claimed) return
            candidateNumber += 1
        }
        throw IllegalStateException("Không thể tạo lượt học mới cho $courseId do xung đột đồng thời.")
    }

    override fun observeGraduationGoal(): Flow<GraduationGoal> = callbackFlow {
        requireOwner()
        val reg = policiesCol().document("goal").addSnapshotListener { snap, err ->
            if (auth.currentUid() != ownerUid) {
                close()
            } else if (err != null) {
                close(err)
            } else {
                trySend(FirestorePerformanceMapper.mapGoal(snap?.data))
            }
        }
        awaitClose { reg.remove() }
    }

    override suspend fun updateGraduationGoal(goal: GraduationGoal) {
        mutex.withLock {
            requireOwner()
            policiesCol().document("goal").set(
                FirestorePerformanceMapper.goalToMap(goal) +
                    ("updatedAt" to FieldValue.serverTimestamp())
            ).awaitResult()
        }
    }

    override fun observeConductRecords(): Flow<List<ConductRecord>> = observeCollection(conductTermsCol()) { snapshot ->
        snapshot.documents.mapNotNull { doc ->
            FirestorePerformanceMapper.mapConduct(doc.id, doc.data)
        }.sortedBy { it.semesterCode }
    }

    override suspend fun saveConductRecord(record: ConductRecord) {
        mutex.withLock {
            requireOwner()
            conductTermsCol().document(record.id).set(
                FirestorePerformanceMapper.conductToMap(record) +
                    ("updatedAt" to FieldValue.serverTimestamp()),
                SetOptions.merge()
            ).awaitResult()
        }
    }

    override fun observeConductEntries(termId: String): Flow<List<ConductEntry>> = observeCollection(
        conductTermsCol().document(termId).collection("entries")
    ) { snapshot ->
        snapshot.documents.mapNotNull { doc ->
            FirestorePerformanceMapper.mapConductEntry(doc.id, termId, doc.data)
        }.sortedByDescending { it.createdAtEpochMs }
    }

    override suspend fun saveConductEntry(entry: ConductEntry) {
        mutex.withLock {
            requireOwner()
            val normalizedEntry = entry.copy(termId = entry.termId.trim())
            conductTermsCol().document(normalizedEntry.termId)
                .collection("entries")
                .document(normalizedEntry.id)
                .set(
                    FirestorePerformanceMapper.conductEntryToMap(normalizedEntry) +
                        ("updatedAt" to FieldValue.serverTimestamp())
                ).awaitResult()
        }
    }

    override suspend fun deleteConductEntry(termId: String, entryId: String) {
        mutex.withLock {
            requireOwner()
            conductTermsCol().document(termId.trim())
                .collection("entries")
                .document(entryId)
                .delete()
                .awaitResult()
        }
    }

    override fun observeScenarios(): Flow<List<GpaScenario>> = observeCollection(scenariosCol()) { snapshot ->
        snapshot.documents.mapNotNull { doc ->
            FirestorePerformanceMapper.mapScenario(doc.id, doc.data)
        }.sortedByDescending { it.createdAtEpochMs }
    }

    override suspend fun saveScenario(scenario: GpaScenario) {
        mutex.withLock {
            requireOwner()
            scenariosCol().document(scenario.id).set(
                FirestorePerformanceMapper.scenarioToMap(scenario) +
                    ("updatedAt" to FieldValue.serverTimestamp())
            ).awaitResult()
        }
    }

    override suspend fun deleteScenario(scenarioId: String) {
        mutex.withLock {
            requireOwner()
            scenariosCol().document(scenarioId).delete().awaitResult()
        }
    }

    override fun observeGradingPolicy(): Flow<GradingPolicy> = callbackFlow {
        requireOwner()
        val reg = policiesCol().document("default").addSnapshotListener { snap, err ->
            if (auth.currentUid() != ownerUid) {
                close()
            } else if (err != null) {
                close(err)
            } else {
                trySend(FirestorePerformanceMapper.mapPolicy("default", snap?.data))
            }
        }
        awaitClose { reg.remove() }
    }

    override suspend fun updateGradingPolicy(policy: GradingPolicy) {
        mutex.withLock {
            requireOwner()
            policiesCol().document("default").set(
                FirestorePerformanceMapper.policyToMap(policy) +
                    ("updatedAt" to FieldValue.serverTimestamp())
            ).awaitResult()
        }
    }

    override fun observeCurriculumVersions(): Flow<List<CurriculumVersion>> = observeCollection(curriculumVersionsCol()) { snapshot ->
        snapshot.documents.mapNotNull { doc ->
            FirestorePerformanceMapper.mapCurriculumVersion(doc.id, doc.data)
        }.sortedByDescending { it.versionNumber }
    }

    /**
     * Reconciles courses by normalized `code`/`courseCode` (preserving legacy IDs and rejecting
     * collisions before any write), then writes `semesters` + `courses` + immutable
     * `curriculumVersion` in ONE single atomic [WriteBatch] so partial writes are impossible.
     */
    override suspend fun saveCurriculumVersion(version: CurriculumVersion, replaceCourses: Boolean) {
        mutex.withLock {
            requireOwner()
            require(version.items.isNotEmpty()) { "Chương trình đào tạo phải có ít nhất 1 môn học." }
            require(version.items.size <= MAX_ATOMIC_CURRICULUM_COURSES) {
                "Số môn trong 1 lần lưu atomic vượt giới hạn $MAX_ATOMIC_CURRICULUM_COURSES môn."
            }

            val existing = coursesCol().get(Source.SERVER).awaitResult()
                .documents.mapNotNull { FirestorePerformanceMapper.mapCourse(it.id, it.data) }
            val reconciled = CourseIdPolicy.reconcileCoursesByCode(existing, version.items)
            val reconciledVersion = version.copy(items = reconciled.resolvedCourses)

            val batch = db.batch()
            if (replaceCourses) {
                val writtenSemesters = mutableSetOf<String>()
                for (course in reconciled.resolvedCourses) {
                    val semId = course.semester.trim()
                    if (semId.isNotEmpty() && writtenSemesters.add(semId)) {
                        batch.set(
                            semestersCol().document(semId),
                            FirestorePerformanceMapper.semesterToMap(semId, course.semesterNumber) +
                                ("updatedAt" to FieldValue.serverTimestamp()),
                            SetOptions.merge()
                        )
                    }
                    val payload = FirestorePerformanceMapper.courseToMap(course) +
                        if (course.id in reconciled.createdIds) {
                            mapOf(
                                "createdAt" to FieldValue.serverTimestamp(),
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        } else {
                            mapOf("updatedAt" to FieldValue.serverTimestamp())
                        }
                    batch.set(
                        coursesCol().document(course.id),
                        payload,
                        SetOptions.merge()
                    )
                }
            }

            // Immutable create: if this fails or collides with an existing version ID,
            // Firestore rolls back the entire batch atomically (zero partial course writes).
            batch.set(
                curriculumVersionsCol().document(reconciledVersion.id),
                FirestorePerformanceMapper.curriculumVersionToMap(reconciledVersion) +
                    ("updatedAt" to FieldValue.serverTimestamp())
            )
            batch.commit().awaitResult()
        }
    }

    override fun observeLatestDegreeAudit(): Flow<DegreeAuditReport?> = observeCollection(degreeAuditsCol()) { snapshot ->
        snapshot.documents.mapNotNull { doc ->
            FirestorePerformanceMapper.mapDegreeAudit(doc.id, doc.data)
        }.maxByOrNull { it.computedAtEpochMs }
    }

    override suspend fun saveDegreeAuditSnapshot(report: DegreeAuditReport) {
        mutex.withLock {
            requireOwner()
            degreeAuditsCol().document(report.id).set(
                FirestorePerformanceMapper.degreeAuditToMap(report) +
                    ("updatedAt" to FieldValue.serverTimestamp())
            ).awaitResult()
        }
    }

    override fun observeReportVersions(): Flow<List<ReportVersion>> = observeCollection(reportVersionsCol()) { snapshot ->
        snapshot.documents.mapNotNull { doc ->
            FirestorePerformanceMapper.mapReportVersion(doc.id, doc.data)
        }.sortedByDescending { it.versionNumber }
    }

    override suspend fun saveReportVersion(version: ReportVersion) {
        mutex.withLock {
            requireOwner()
            reportVersionsCol().document(version.id).set(
                FirestorePerformanceMapper.reportVersionToMap(version) +
                    ("updatedAt" to FieldValue.serverTimestamp())
            ).awaitResult()
        }
    }

    private fun <T> observeCollection(
        col: CollectionReference,
        mapper: (com.google.firebase.firestore.QuerySnapshot) -> T
    ): Flow<T> = callbackFlow {
        requireOwner()
        val authWatcher = launch {
            auth.state.collect { state ->
                if (state is AuthState.SignedOut || (state is AuthState.SignedIn && state.uid != ownerUid)) {
                    close()
                }
            }
        }
        val registration = col.addSnapshotListener { snapshot, error ->
            if (auth.currentUid() != ownerUid) {
                close()
            } else if (error != null) {
                close(error)
            } else if (snapshot != null) {
                trySend(mapper(snapshot))
            }
        }
        awaitClose {
            authWatcher.cancel()
            registration.remove()
        }
    }

    private fun userDoc() = db.collection("users").document(ownerUid)
    private fun coursesCol() = userDoc().collection("courses")
    private fun semestersCol() = userDoc().collection("semesters")
    private fun attemptsCol() = userDoc().collection("courseAttempts")
    private fun scenariosCol() = userDoc().collection("gpaScenarios")
    private fun policiesCol() = userDoc().collection("gradingPolicies")
    private fun conductTermsCol() = userDoc().collection("conductTerms")
    private fun curriculumVersionsCol() = userDoc().collection("curricula").document("default").collection("versions")
    private fun degreeAuditsCol() = userDoc().collection("degreeAudits")
    private fun reportVersionsCol() = userDoc().collection("reportVersions")

    private fun requireOwner() {
        check(ownerUid.isNotBlank() && auth.currentUid() == ownerUid) {
            "Cần đăng nhập đúng tài khoản sở hữu dữ liệu."
        }
    }

    private suspend fun <T> Task<T>.awaitResult(): T = suspendCancellableCoroutine { cont ->
        addOnSuccessListener { result ->
            if (cont.isActive) cont.resume(result)
        }
        addOnFailureListener { exc ->
            if (cont.isActive) cont.resumeWithException(exc)
        }
        addOnCanceledListener {
            if (cont.isActive) cont.cancel()
        }
    }

    companion object {
        private const val BATCH_COURSE_CHUNK_SIZE = 200
        private const val MAX_ATOMIC_CURRICULUM_COURSES = 200
        private const val MAX_RETAKE_CLAIM_RETRIES = 20
    }
}
