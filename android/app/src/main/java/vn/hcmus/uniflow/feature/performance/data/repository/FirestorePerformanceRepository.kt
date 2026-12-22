package vn.hcmus.uniflow.feature.performance.data.repository

import com.google.android.gms.tasks.Task
import com.google.firebase.firestore.CollectionReference
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.SetOptions
import com.google.firebase.firestore.Source
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import vn.hcmus.uniflow.core.auth.AuthRepository
import vn.hcmus.uniflow.feature.performance.data.mapper.FirestorePerformanceMapper
import vn.hcmus.uniflow.feature.performance.domain.model.ConductEntry
import vn.hcmus.uniflow.feature.performance.domain.model.ConductRecord
import vn.hcmus.uniflow.feature.performance.domain.model.Course
import vn.hcmus.uniflow.feature.performance.domain.model.CourseAttempt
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
 * Real Firestore-backed [PerformanceRepository] scoped strictly by [ownerUid].
 * Writes canonical `courses` (`courseName`, `semesterId`) and `semesters` (`label`)
 * so TV1, TV2, TV3 consume live user academic references.
 */
class FirestorePerformanceRepository(
    private val db: FirebaseFirestore,
    private val auth: AuthRepository,
    private val ownerUid: String,
    private val gpaUseCase: CalculateGpaUseCase = CalculateGpaUseCase()
) : PerformanceRepository {

    private val mutex = Mutex()

    override fun observeCourses(): Flow<List<Course>> = observeCollection(coursesCol()) { snapshot ->
        snapshot.documents.mapNotNull { doc -> FirestorePerformanceMapper.mapCourse(doc.id, doc.data) }
            .sortedWith(compareBy<Course>({ it.semesterNumber }, { it.code }))
    }

    override suspend fun addCourse(course: Course): Boolean = mutex.withLock {
        requireOwner()
        val normalizedCode = course.code.trim().uppercase()
        val existing = coursesCol().get(Source.SERVER).awaitResult()
            .documents.mapNotNull { FirestorePerformanceMapper.mapCourse(it.id, it.data) }
        if (existing.any { it.code.equals(normalizedCode, ignoreCase = true) }) {
            return@withLock false
        }
        val cleanCourse = course.copy(code = normalizedCode)
        val semId = cleanCourse.semester.trim()
        semestersCol().document(semId)
            .set(
                FirestorePerformanceMapper.semesterToMap(semId, cleanCourse.semesterNumber) +
                    ("updatedAt" to FieldValue.serverTimestamp()),
                SetOptions.merge()
            ).awaitResult()
        coursesCol().document(cleanCourse.id)
            .set(
                FirestorePerformanceMapper.courseToMap(cleanCourse) +
                    ("updatedAt" to FieldValue.serverTimestamp())
            ).awaitResult()
        true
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
            val weighted = gpaUseCase.calculateWeightedScore10(assessments)
            val converted = weighted?.let { gpaUseCase.toScore4AndLetter(it) }
            val passed = (converted?.first ?: 0.0) >= 1.0
            val updated = current.copy(
                assessments = assessments,
                score10 = weighted,
                score4 = converted?.first,
                letterGrade = converted?.second,
                isPassed = passed,
                countsTowardGpa = weighted != null,
                status = when {
                    weighted == null -> CourseStatus.STUDYING
                    passed -> CourseStatus.PASSED
                    else -> CourseStatus.FAILED
                }
            )
            ref.set(
                FirestorePerformanceMapper.attemptToMap(updated) +
                    ("updatedAt" to FieldValue.serverTimestamp())
            ).awaitResult()
        }
    }

    override suspend fun addRetakeAttempt(courseId: String) {
        mutex.withLock {
            requireOwner()
            val existing = attemptsCol().whereEqualTo("courseId", courseId).get(Source.SERVER).awaitResult()
                .documents.mapNotNull { FirestorePerformanceMapper.mapAttempt(it.id, ownerUid, it.data) }
            val nextNumber = (existing.maxOfOrNull { it.attemptNumber } ?: 0) + 1
            val retake = CourseAttempt(
                id = "att_${courseId}_$nextNumber",
                userId = ownerUid,
                courseId = courseId,
                attemptNumber = nextNumber,
                status = CourseStatus.STUDYING,
                countsTowardGpa = false,
                assessments = listOf(
                    AssessmentScore("Quá trình", 30.0, null),
                    AssessmentScore("Giữa kỳ", 20.0, null),
                    AssessmentScore("Cuối kỳ", 50.0, null)
                )
            )
            attemptsCol().document(retake.id).set(
                FirestorePerformanceMapper.attemptToMap(retake) +
                    ("updatedAt" to FieldValue.serverTimestamp())
            ).awaitResult()
        }
    }

    override fun observeGraduationGoal(): Flow<GraduationGoal> = callbackFlow {
        requireOwner()
        val reg = policiesCol().document("goal").addSnapshotListener { snap, err ->
            if (auth.currentUid() != ownerUid) {
                close()
            } else if (err != null) {
                if (err.code == FirebaseFirestoreException.Code.PERMISSION_DENIED) {
                    trySend(GraduationGoal())
                } else {
                    close(err)
                }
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

    override fun observeConductRecords(): Flow<List<ConductRecord>> =
        observeCollection(conductTermsCol(), fallbackOnDenied = emptyList()) { snapshot ->
            snapshot.documents.mapNotNull { doc ->
                FirestorePerformanceMapper.mapConduct(doc.id, doc.data)
            }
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
        col = conductTermsCol().document(termId).collection("entries"),
        fallbackOnDenied = emptyList()
    ) { snapshot ->
        snapshot.documents.mapNotNull { doc ->
            FirestorePerformanceMapper.mapConductEntry(doc.id, termId, doc.data)
        }.sortedByDescending { it.createdAtEpochMs }
    }

    override suspend fun saveConductEntry(entry: ConductEntry) {
        mutex.withLock {
            requireOwner()
            conductTermsCol().document(entry.termId)
                .collection("entries")
                .document(entry.id)
                .set(
                    FirestorePerformanceMapper.conductEntryToMap(entry) +
                        ("updatedAt" to FieldValue.serverTimestamp())
                ).awaitResult()
        }
    }

    override suspend fun deleteConductEntry(termId: String, entryId: String) {
        mutex.withLock {
            requireOwner()
            conductTermsCol().document(termId)
                .collection("entries")
                .document(entryId)
                .delete()
                .awaitResult()
        }
    }

    override fun observeScenarios(): Flow<List<GpaScenario>> =
        observeCollection(scenariosCol(), fallbackOnDenied = emptyList()) { snapshot ->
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
                if (err.code == FirebaseFirestoreException.Code.PERMISSION_DENIED) {
                    trySend(GradingPolicy())
                } else {
                    close(err)
                }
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

    override fun observeCurriculumVersions(): Flow<List<CurriculumVersion>> =
        observeCollection(curriculumVersionsCol(), fallbackOnDenied = emptyList()) { snapshot ->
            snapshot.documents.mapNotNull { doc ->
                FirestorePerformanceMapper.mapCurriculumVersion(doc.id, doc.data)
            }.sortedByDescending { it.versionNumber }
        }

    override suspend fun saveCurriculumVersion(version: CurriculumVersion, replaceCourses: Boolean) {
        mutex.withLock {
            requireOwner()
            curriculumVersionsCol().document(version.id).set(
                FirestorePerformanceMapper.curriculumVersionToMap(version) +
                    ("updatedAt" to FieldValue.serverTimestamp())
            ).awaitResult()

            if (replaceCourses && version.items.isNotEmpty()) {
                val batch = db.batch()
                val seenSemesters = mutableSetOf<String>()
                for (course in version.items) {
                    val semId = course.semester.trim()
                    if (seenSemesters.add(semId)) {
                        batch.set(
                            semestersCol().document(semId),
                            FirestorePerformanceMapper.semesterToMap(semId, course.semesterNumber) +
                                ("updatedAt" to FieldValue.serverTimestamp()),
                            SetOptions.merge()
                        )
                    }
                    batch.set(
                        coursesCol().document(course.id),
                        FirestorePerformanceMapper.courseToMap(course) +
                            ("updatedAt" to FieldValue.serverTimestamp()),
                        SetOptions.merge()
                    )
                }
                batch.commit().awaitResult()
            }
        }
    }

    override fun observeLatestDegreeAudit(): Flow<DegreeAuditReport?> = callbackFlow {
        requireOwner()
        // Snapshots are saved to users/{uid}/degreeAudits; latest computation runs locally on live attempts.
        trySend(null)
        awaitClose { }
    }

    override suspend fun saveDegreeAuditSnapshot(report: DegreeAuditReport) {
        mutex.withLock {
            requireOwner()
            userDoc().collection("degreeAudits").document(report.id).set(
                FirestorePerformanceMapper.degreeAuditToMap(report) +
                    ("updatedAt" to FieldValue.serverTimestamp())
            ).awaitResult()
        }
    }

    override fun observeReportVersions(): Flow<List<ReportVersion>> = observeCollection(
        col = reportVersionsCol(),
        fallbackOnDenied = emptyList()
    ) { snapshot ->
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
        fallbackOnDenied: T? = null,
        mapper: (com.google.firebase.firestore.QuerySnapshot) -> T
    ): Flow<T> = callbackFlow {
        requireOwner()
        val registration = col.addSnapshotListener { snapshot, error ->
            if (auth.currentUid() != ownerUid) {
                close()
            } else if (error != null) {
                if (fallbackOnDenied != null && error.code == FirebaseFirestoreException.Code.PERMISSION_DENIED) {
                    trySend(fallbackOnDenied)
                } else {
                    close(error)
                }
            } else if (snapshot != null) {
                trySend(mapper(snapshot))
            }
        }
        awaitClose { registration.remove() }
    }

    private fun userDoc() = db.collection("users").document(ownerUid)
    private fun coursesCol() = userDoc().collection("courses")
    private fun semestersCol() = userDoc().collection("semesters")
    private fun attemptsCol() = userDoc().collection("courseAttempts")
    private fun scenariosCol() = userDoc().collection("gpaScenarios")
    private fun policiesCol() = userDoc().collection("gradingPolicies")
    private fun conductTermsCol() = userDoc().collection("conductTerms")
    private fun curriculumVersionsCol() = userDoc().collection("curricula").document("default").collection("versions")
    private fun reportVersionsCol() = userDoc().collection("reportVersions")

    private fun requireOwner() {
        check(ownerUid.isNotBlank() && auth.currentUid() == ownerUid) {
            "Cần đăng nhập đúng tài khoản để truy cập dữ liệu học vụ"
        }
    }
}

private suspend fun <T> Task<T>.awaitResult(): T = suspendCancellableCoroutine { cont ->
    addOnCompleteListener { task ->
        if (cont.isActive) {
            if (task.isSuccessful) cont.resume(task.result)
            else cont.resumeWithException(task.exception ?: IllegalStateException("Firestore error"))
        }
    }
}
