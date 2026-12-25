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
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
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
 * - Writes canonical `courses` (`courseName`, `semesterId`), `semesters` (`label`), and `courseAttempts`
 *   directly to Firestore so TV1, TV2, TV3 consume live user academic references.
 * - For V2-only collections (`curricula`, `gpaScenarios`, `gradingPolicies`, `conductTerms`,
 *   `degreeAudits`, `reportVersions`), falls back cleanly to an owner-scoped session cache ONLY when
 *   shared `firestore.rules` returns `PERMISSION_DENIED` pending Tech Lead rules rollout.
 */
class FirestorePerformanceRepository(
    private val db: FirebaseFirestore,
    private val auth: AuthRepository,
    private val ownerUid: String,
    private val gpaUseCase: CalculateGpaUseCase = CalculateGpaUseCase()
) : PerformanceRepository {

    private val mutex = Mutex()

    // Owner-scoped fallback caches used strictly when V2 collections return PERMISSION_DENIED.
    private val fallbackGoalFlow = MutableStateFlow(GraduationGoal())
    private val fallbackPolicyFlow = MutableStateFlow(GradingPolicy())
    private val fallbackScenariosFlow = MutableStateFlow<List<GpaScenario>>(emptyList())
    private val fallbackConductRecordsFlow = MutableStateFlow<List<ConductRecord>>(emptyList())
    private val fallbackConductEntriesFlow = MutableStateFlow<List<ConductEntry>>(emptyList())
    private val fallbackCurriculaFlow = MutableStateFlow<List<CurriculumVersion>>(emptyList())
    private val fallbackAuditFlow = MutableStateFlow<DegreeAuditReport?>(null)
    private val fallbackReportsFlow = MutableStateFlow<List<ReportVersion>>(emptyList())

    override fun observeCourses(): Flow<List<Course>> = observeCollection(coursesCol()) { snapshot ->
        snapshot.documents.mapNotNull { doc -> FirestorePerformanceMapper.mapCourse(doc.id, doc.data) }
            .sortedWith(compareBy<Course>({ it.semesterNumber }, { it.code }))
    }.map { it.orEmpty() }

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
    }.map { it.orEmpty() }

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

    override fun observeGraduationGoal(): Flow<GraduationGoal> {
        val remote = callbackFlow {
            requireOwner()
            val reg = policiesCol().document("goal").addSnapshotListener { snap, err ->
                if (auth.currentUid() != ownerUid) {
                    close()
                } else if (err != null) {
                    if (err.code == FirebaseFirestoreException.Code.PERMISSION_DENIED) {
                        trySend(null)
                    } else {
                        close(err)
                    }
                } else {
                    trySend(FirestorePerformanceMapper.mapGoal(snap?.data))
                }
            }
            awaitClose { reg.remove() }
        }
        return combine(remote, fallbackGoalFlow) { remoteGoal, localGoal ->
            remoteGoal ?: localGoal
        }
    }

    override suspend fun updateGraduationGoal(goal: GraduationGoal) {
        mutex.withLock {
            requireOwner()
            writeAllowingPendingV2Rules(
                remoteWrite = {
                    policiesCol().document("goal").set(
                        FirestorePerformanceMapper.goalToMap(goal) +
                            ("updatedAt" to FieldValue.serverTimestamp())
                    ).awaitResult()
                },
                onPendingRules = { fallbackGoalFlow.value = goal }
            )
        }
    }

    override fun observeConductRecords(): Flow<List<ConductRecord>> {
        val remote = observeCollection(conductTermsCol(), fallbackOnDenied = null) { snapshot ->
            snapshot.documents.mapNotNull { doc ->
                FirestorePerformanceMapper.mapConduct(doc.id, doc.data)
            }
        }
        return combine(remote, fallbackConductRecordsFlow) { remoteList, localList ->
            remoteList ?: localList
        }
    }

    override suspend fun saveConductRecord(record: ConductRecord) {
        mutex.withLock {
            requireOwner()
            writeAllowingPendingV2Rules(
                remoteWrite = {
                    conductTermsCol().document(record.id).set(
                        FirestorePerformanceMapper.conductToMap(record) +
                            ("updatedAt" to FieldValue.serverTimestamp()),
                        SetOptions.merge()
                    ).awaitResult()
                },
                onPendingRules = {
                    fallbackConductRecordsFlow.update { current ->
                        val filtered = current.filterNot { it.semesterCode.equals(record.semesterCode, ignoreCase = true) }
                        (listOf(record) + filtered).sortedBy { it.semesterCode }
                    }
                }
            )
        }
    }

    override fun observeConductEntries(termId: String): Flow<List<ConductEntry>> {
        val remote = observeCollection(
            col = conductTermsCol().document(termId).collection("entries"),
            fallbackOnDenied = null
        ) { snapshot ->
            snapshot.documents.mapNotNull { doc ->
                FirestorePerformanceMapper.mapConductEntry(doc.id, termId, doc.data)
            }.sortedByDescending { it.createdAtEpochMs }
        }
        return combine(
            remote,
            fallbackConductEntriesFlow.map { all -> all.filter { it.termId == termId } }
        ) { remoteList, localList ->
            remoteList ?: localList
        }
    }

    override suspend fun saveConductEntry(entry: ConductEntry) {
        mutex.withLock {
            requireOwner()
            writeAllowingPendingV2Rules(
                remoteWrite = {
                    conductTermsCol().document(entry.termId)
                        .collection("entries")
                        .document(entry.id)
                        .set(
                            FirestorePerformanceMapper.conductEntryToMap(entry) +
                                ("updatedAt" to FieldValue.serverTimestamp())
                        ).awaitResult()
                },
                onPendingRules = {
                    fallbackConductEntriesFlow.update { current ->
                        listOf(entry) + current.filterNot { it.id == entry.id }
                    }
                }
            )
        }
    }

    override suspend fun deleteConductEntry(termId: String, entryId: String) {
        mutex.withLock {
            requireOwner()
            writeAllowingPendingV2Rules(
                remoteWrite = {
                    conductTermsCol().document(termId)
                        .collection("entries")
                        .document(entryId)
                        .delete()
                        .awaitResult()
                },
                onPendingRules = {
                    fallbackConductEntriesFlow.update { current ->
                        current.filterNot { it.termId == termId && it.id == entryId }
                    }
                }
            )
        }
    }

    override fun observeScenarios(): Flow<List<GpaScenario>> {
        val remote = observeCollection(scenariosCol(), fallbackOnDenied = null) { snapshot ->
            snapshot.documents.mapNotNull { doc ->
                FirestorePerformanceMapper.mapScenario(doc.id, doc.data)
            }.sortedByDescending { it.createdAtEpochMs }
        }
        return combine(remote, fallbackScenariosFlow) { remoteList, localList ->
            remoteList ?: localList
        }
    }

    override suspend fun saveScenario(scenario: GpaScenario) {
        mutex.withLock {
            requireOwner()
            writeAllowingPendingV2Rules(
                remoteWrite = {
                    scenariosCol().document(scenario.id).set(
                        FirestorePerformanceMapper.scenarioToMap(scenario) +
                            ("updatedAt" to FieldValue.serverTimestamp())
                    ).awaitResult()
                },
                onPendingRules = {
                    fallbackScenariosFlow.update { current ->
                        listOf(scenario) + current.filterNot { it.id == scenario.id }
                    }
                }
            )
        }
    }

    override suspend fun deleteScenario(scenarioId: String) {
        mutex.withLock {
            requireOwner()
            writeAllowingPendingV2Rules(
                remoteWrite = { scenariosCol().document(scenarioId).delete().awaitResult() },
                onPendingRules = {
                    fallbackScenariosFlow.update { current -> current.filterNot { it.id == scenarioId } }
                }
            )
        }
    }

    override fun observeGradingPolicy(): Flow<GradingPolicy> {
        val remote = callbackFlow {
            requireOwner()
            val reg = policiesCol().document("default").addSnapshotListener { snap, err ->
                if (auth.currentUid() != ownerUid) {
                    close()
                } else if (err != null) {
                    if (err.code == FirebaseFirestoreException.Code.PERMISSION_DENIED) {
                        trySend(null)
                    } else {
                        close(err)
                    }
                } else {
                    trySend(FirestorePerformanceMapper.mapPolicy("default", snap?.data))
                }
            }
            awaitClose { reg.remove() }
        }
        return combine(remote, fallbackPolicyFlow) { remotePolicy, localPolicy ->
            remotePolicy ?: localPolicy
        }
    }

    override suspend fun updateGradingPolicy(policy: GradingPolicy) {
        mutex.withLock {
            requireOwner()
            writeAllowingPendingV2Rules(
                remoteWrite = {
                    policiesCol().document("default").set(
                        FirestorePerformanceMapper.policyToMap(policy) +
                            ("updatedAt" to FieldValue.serverTimestamp())
                    ).awaitResult()
                },
                onPendingRules = { fallbackPolicyFlow.value = policy }
            )
        }
    }

    override fun observeCurriculumVersions(): Flow<List<CurriculumVersion>> {
        val remote = observeCollection(curriculumVersionsCol(), fallbackOnDenied = null) { snapshot ->
            snapshot.documents.mapNotNull { doc ->
                FirestorePerformanceMapper.mapCurriculumVersion(doc.id, doc.data)
            }.sortedByDescending { it.versionNumber }
        }
        return combine(remote, fallbackCurriculaFlow) { remoteList, localList ->
            remoteList ?: localList
        }
    }

    override suspend fun saveCurriculumVersion(version: CurriculumVersion, replaceCourses: Boolean) {
        mutex.withLock {
            requireOwner()
            // Sync canonical courses & semesters FIRST (covered by active shared firestore.rules).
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

            writeAllowingPendingV2Rules(
                remoteWrite = {
                    curriculumVersionsCol().document(version.id).set(
                        FirestorePerformanceMapper.curriculumVersionToMap(version) +
                            ("updatedAt" to FieldValue.serverTimestamp())
                    ).awaitResult()
                },
                onPendingRules = {
                    fallbackCurriculaFlow.update { current ->
                        listOf(version) + current.filterNot { it.id == version.id }
                    }
                }
            )
        }
    }

    override fun observeLatestDegreeAudit(): Flow<DegreeAuditReport?> {
        val remote = observeCollection(userDoc().collection("degreeAudits"), fallbackOnDenied = null) { snapshot ->
            snapshot.documents.mapNotNull { doc ->
                FirestorePerformanceMapper.mapDegreeAudit(doc.id, doc.data)
            }.maxByOrNull { it.computedAtEpochMs }
        }
        return combine(remote, fallbackAuditFlow) { remoteAudit, localAudit ->
            remoteAudit ?: localAudit
        }
    }

    override suspend fun saveDegreeAuditSnapshot(report: DegreeAuditReport) {
        mutex.withLock {
            requireOwner()
            writeAllowingPendingV2Rules(
                remoteWrite = {
                    userDoc().collection("degreeAudits").document(report.id).set(
                        FirestorePerformanceMapper.degreeAuditToMap(report) +
                            ("updatedAt" to FieldValue.serverTimestamp())
                    ).awaitResult()
                },
                onPendingRules = { fallbackAuditFlow.value = report }
            )
        }
    }

    override fun observeReportVersions(): Flow<List<ReportVersion>> {
        val remote = observeCollection(reportVersionsCol(), fallbackOnDenied = null) { snapshot ->
            snapshot.documents.mapNotNull { doc ->
                FirestorePerformanceMapper.mapReportVersion(doc.id, doc.data)
            }.sortedByDescending { it.versionNumber }
        }
        return combine(remote, fallbackReportsFlow) { remoteList, localList ->
            remoteList ?: localList
        }
    }

    override suspend fun saveReportVersion(version: ReportVersion) {
        mutex.withLock {
            requireOwner()
            writeAllowingPendingV2Rules(
                remoteWrite = {
                    reportVersionsCol().document(version.id).set(
                        FirestorePerformanceMapper.reportVersionToMap(version) +
                            ("updatedAt" to FieldValue.serverTimestamp())
                    ).awaitResult()
                },
                onPendingRules = {
                    fallbackReportsFlow.update { current ->
                        listOf(version) + current.filterNot { it.id == version.id }
                    }
                }
            )
        }
    }

    private suspend inline fun writeAllowingPendingV2Rules(
        remoteWrite: () -> Unit,
        onPendingRules: () -> Unit
    ) {
        try {
            remoteWrite()
        } catch (e: FirebaseFirestoreException) {
            if (e.code == FirebaseFirestoreException.Code.PERMISSION_DENIED) {
                onPendingRules()
            } else {
                throw e
            }
        }
    }

    private fun <T> observeCollection(
        col: CollectionReference,
        fallbackOnDenied: T? = null,
        mapper: (com.google.firebase.firestore.QuerySnapshot) -> T
    ): Flow<T?> = callbackFlow {
        requireOwner()
        val registration = col.addSnapshotListener { snapshot, error ->
            if (auth.currentUid() != ownerUid) {
                close()
            } else if (error != null) {
                if (error.code == FirebaseFirestoreException.Code.PERMISSION_DENIED) {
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
