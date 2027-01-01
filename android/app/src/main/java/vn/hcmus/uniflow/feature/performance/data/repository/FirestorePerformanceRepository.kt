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
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import vn.hcmus.uniflow.core.auth.AuthRepository
import vn.hcmus.uniflow.feature.performance.data.mapper.FirestorePerformanceMapper
import vn.hcmus.uniflow.feature.performance.domain.model.ConductRecord
import vn.hcmus.uniflow.feature.performance.domain.model.Course
import vn.hcmus.uniflow.feature.performance.domain.model.CourseAttempt
import vn.hcmus.uniflow.feature.performance.domain.model.CourseIdPolicy
import vn.hcmus.uniflow.feature.performance.domain.model.CourseStatus
import vn.hcmus.uniflow.feature.performance.domain.model.GraduationGoal
import vn.hcmus.uniflow.feature.performance.domain.repository.PerformanceRepository
import vn.hcmus.uniflow.feature.performance.domain.usecase.AssessmentScore
import vn.hcmus.uniflow.feature.performance.domain.usecase.CalculateGpaUseCase

/**
 * Safe Firestore-backed producer repository for TV4 (`users/{uid}/courses`,
 * `users/{uid}/semesters`, `users/{uid}/courseAttempts`), scoped strictly by [ownerUid].
 *
 * - Never swallows `PERMISSION_DENIED` or reports RAM-only persistence as saved.
 * - Uses canonical deterministic course IDs (`CourseIdPolicy`) and server-side reconciliation
 *   by normalized `code` to preserve existing/legacy document IDs across imports/reimports.
 * - Writes `courseAttempts` exclusively in canonical `SCHEMA_V2.md` §5 format and dual-reads
 *   legacy V1 documents.
 * - [observeGraduationGoal]/[updateGraduationGoal] hold an **in-session simulator target only**
 *   (NOT persisted to Firestore; `gradingPolicies` Rules belong to the V2 Rules PR).
 * - [saveConductRecord] fails fast with [UnsupportedOperationException] until `conductTerms`
 *   Rules are opened in the V2 Rules PR.
 */
class FirestorePerformanceRepository(
    private val db: FirebaseFirestore,
    private val auth: AuthRepository,
    private val ownerUid: String,
    private val gpaUseCase: CalculateGpaUseCase = CalculateGpaUseCase()
) : PerformanceRepository {

    override val supportsConductPersistence: Boolean = false

    private val mutex = Mutex()

    // In-session simulator target only (explicitly not persisted to Firestore).
    private val sessionSimulatorGoalFlow = MutableStateFlow(GraduationGoal())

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

            val weighted = gpaUseCase.calculateWeightedScore10(assessments)
            val converted = weighted?.let { gpaUseCase.toScore4AndLetter(it) }
            val passed = (converted?.first ?: 0.0) >= 1.0
            val updated = current.copy(
                semesterId = resolvedSemesterId,
                credits = resolvedCredits,
                assessments = assessments,
                score10 = weighted,
                score4 = converted?.first,
                letterGrade = converted?.second,
                isPassed = passed,
                countsTowardGpa = weighted != null,
                countsAsEarned = passed,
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

    /** In-session simulator target only; NOT persisted to Firestore. */
    override fun observeGraduationGoal(): Flow<GraduationGoal> = sessionSimulatorGoalFlow.asStateFlow()

    /** Updates the in-session simulator target only; NOT persisted to Firestore. */
    override suspend fun updateGraduationGoal(goal: GraduationGoal) {
        sessionSimulatorGoalFlow.value = goal
    }

    override fun observeConductRecords(): Flow<List<ConductRecord>> = flowOf(emptyList())

    override suspend fun saveConductRecord(record: ConductRecord) {
        throw UnsupportedOperationException(
            "Lưu điểm rèn luyện lên Firestore chưa bật trong bản producer này (sẽ tích hợp ở PR 2 — 17–20)."
        )
    }

    private fun <T> observeCollection(
        col: CollectionReference,
        mapper: (com.google.firebase.firestore.QuerySnapshot) -> T
    ): Flow<T> = callbackFlow {
        requireOwner()
        val registration = col.addSnapshotListener { snapshot, error ->
            if (auth.currentUid() != ownerUid) {
                close()
            } else if (error != null) {
                close(error)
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
        private const val MAX_RETAKE_CLAIM_RETRIES = 20
    }
}
