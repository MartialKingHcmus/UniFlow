package vn.hcmus.uniflow.feature.performance.data.mapper

import vn.hcmus.uniflow.feature.performance.domain.model.Course
import vn.hcmus.uniflow.feature.performance.domain.model.CourseAttempt
import vn.hcmus.uniflow.feature.performance.domain.model.CourseIdPolicy
import vn.hcmus.uniflow.feature.performance.domain.model.CourseStatus
import vn.hcmus.uniflow.feature.performance.domain.model.KnowledgeBlock
import vn.hcmus.uniflow.feature.performance.domain.usecase.AssessmentScore

/**
 * Pure Kotlin Firestore mappers scoped strictly to TV4 producer collections:
 * `users/{uid}/courses`, `users/{uid}/semesters`, and `users/{uid}/courseAttempts`.
 *
 * - Keeps cross-feature compatibility with `core/firebase/FirestoreAcademicReferences.kt`
 *   (`courseName`, `semesterId` on `courses`; `label` on `semesters`).
 * - Writes `courseAttempts` using canonical `SCHEMA_V2.md` §5 keys exclusively, while
 *   supporting dual-read migration for legacy V1 documents.
 */
object FirestorePerformanceMapper {

    fun courseToMap(course: Course): Map<String, Any> {
        val normalizedCode = CourseIdPolicy.normalizeCourseCode(course.code)
        val trimmedName = course.name.trim()
        val trimmedSemester = course.semester.trim()
        return mapOf(
            "code" to normalizedCode,
            "courseCode" to normalizedCode, // preserves legacy v0 seed contract
            "name" to trimmedName,
            "courseName" to trimmedName, // required by core/firebase/FirestoreCourseRepository
            "credits" to course.credits,
            "semester" to trimmedSemester,
            "semesterId" to trimmedSemester, // required by core/firebase/FirestoreCourseRepository
            "semesterNumber" to course.semesterNumber,
            "isRequired" to course.isRequired,
            "knowledgeBlock" to course.knowledgeBlock.name
        )
    }

    fun semesterToMap(semesterId: String, semesterNumber: Int): Map<String, Any> = mapOf(
        "label" to semesterId.trim().replace('_', ' '), // required by core/firebase/FirestoreSemesterRepository
        "order" to semesterNumber
    )

    fun mapCourse(id: String, data: Map<String, Any?>?): Course? {
        val map = data ?: return null
        val cleanId = id.trim().takeIf { it.isNotEmpty() } ?: return null
        val name = ((map["name"] as? String) ?: (map["courseName"] as? String))
            ?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        val rawCode = (map["code"] as? String)?.trim()?.takeIf { it.isNotEmpty() }
            ?: (map["courseCode"] as? String)?.trim()?.takeIf { it.isNotEmpty() }
            ?: cleanId
        val code = CourseIdPolicy.normalizeCourseCode(rawCode)
        val credits = (map["credits"] as? Number)?.toInt()?.takeIf { it > 0 } ?: 4
        val semester = ((map["semesterId"] as? String) ?: (map["semester"] as? String))
            ?.trim()?.takeIf { it.isNotEmpty() } ?: "HK1"
        val semesterNumber = (map["semesterNumber"] as? Number)?.toInt()?.coerceAtLeast(1) ?: 1
        val isRequired = (map["isRequired"] as? Boolean) ?: true
        val blockName = (map["knowledgeBlock"] as? String)?.trim()
        val block = KnowledgeBlock.entries.firstOrNull { it.name == blockName } ?: KnowledgeBlock.FOUNDATION

        return Course(
            id = cleanId,
            code = code,
            name = name,
            credits = credits,
            semester = semester,
            semesterNumber = semesterNumber,
            isRequired = isRequired,
            knowledgeBlock = block
        )
    }

    /**
     * Writes canonical `SCHEMA_V2.md` §5 fields only (no legacy keys like `score10`, `score4`,
     * `countsTowardGpa`, `assessments`, `"STUDYING"`, `"PLANNED"`, `userId`, or `isPassed`).
     */
    fun attemptToMap(attempt: CourseAttempt): Map<String, Any?> {
        val canonicalStatus = when (attempt.status) {
            CourseStatus.PASSED -> "PASSED"
            CourseStatus.FAILED -> "FAILED"
            CourseStatus.STUDYING, CourseStatus.PLANNED -> "IN_PROGRESS"
        }
        return mapOf(
            "courseId" to attempt.courseId,
            "semesterId" to attempt.semesterId.trim(),
            "components" to attempt.assessments.map { item ->
                mapOf(
                    "name" to item.name,
                    "weight" to item.weightPercent,
                    "score" to item.score10
                )
            },
            "finalScore10" to attempt.score10,
            "grade4" to attempt.score4,
            "credits" to attempt.credits,
            "countsInGpa" to attempt.countsTowardGpa,
            "countsAsEarned" to attempt.countsAsEarned,
            "status" to canonicalStatus,
            "attemptNumber" to attempt.attemptNumber,
            "letterGrade" to attempt.letterGrade
        )
    }

    /**
     * Dual-reads both canonical `SCHEMA_V2.md` §5 documents and legacy V1 documents.
     */
    fun mapAttempt(id: String, uid: String, data: Map<String, Any?>?): CourseAttempt? {
        val map = data ?: return null
        val cleanId = id.trim().takeIf { it.isNotEmpty() } ?: return null
        val courseId = (map["courseId"] as? String)?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        val semesterId = (map["semesterId"] as? String)?.trim().orEmpty()
        val credits = (map["credits"] as? Number)?.toInt()?.coerceAtLeast(0) ?: 0
        val score10 = ((map["finalScore10"] as? Number) ?: (map["score10"] as? Number))?.toDouble()
        val score4 = ((map["grade4"] as? Number) ?: (map["score4"] as? Number))?.toDouble()
        val letter = (map["letterGrade"] as? String)?.trim()?.takeIf { it.isNotEmpty() }
        val rawStatus = (map["status"] as? String)?.trim()?.uppercase()
        val legacyIsPassed = (map["isPassed"] as? Boolean) == true
        val status = when (rawStatus) {
            "PASSED" -> CourseStatus.PASSED
            "FAILED" -> CourseStatus.FAILED
            "IN_PROGRESS", "STUDYING" -> CourseStatus.STUDYING
            "PLANNED" -> CourseStatus.PLANNED
            else -> when {
                legacyIsPassed -> CourseStatus.PASSED
                score10 != null -> CourseStatus.FAILED
                else -> CourseStatus.STUDYING
            }
        }
        val isPassed = (status == CourseStatus.PASSED) || (legacyIsPassed && rawStatus == null)
        val countsGpa = (map["countsInGpa"] as? Boolean)
            ?: (map["countsTowardGpa"] as? Boolean)
            ?: (score4 != null || score10 != null)
        val countsEarned = (map["countsAsEarned"] as? Boolean) ?: isPassed
        val attemptNum = (map["attemptNumber"] as? Number)?.toInt()?.coerceAtLeast(1) ?: 1

        val rawComponents = (map["components"] as? List<*>)
            ?: (map["assessments"] as? List<*>)
            ?: emptyList<Any?>()
        val assessments = rawComponents.mapNotNull { entry ->
            val aMap = entry as? Map<*, *> ?: return@mapNotNull null
            val name = (aMap["name"] as? String)?.trim()?.takeIf { it.isNotEmpty() } ?: return@mapNotNull null
            val weight = ((aMap["weight"] as? Number) ?: (aMap["weightPercent"] as? Number))
                ?.toDouble() ?: return@mapNotNull null
            val score = ((aMap["score"] as? Number) ?: (aMap["score10"] as? Number))?.toDouble()
            AssessmentScore(name = name, weightPercent = weight, score10 = score)
        }

        return CourseAttempt(
            id = cleanId,
            userId = uid,
            courseId = courseId,
            score10 = score10,
            score4 = score4,
            letterGrade = letter,
            isPassed = isPassed,
            countsTowardGpa = countsGpa,
            countsAsEarned = countsEarned,
            attemptNumber = attemptNum,
            status = status,
            assessments = assessments,
            semesterId = semesterId,
            credits = credits
        )
    }
}
