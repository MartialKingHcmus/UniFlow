package vn.hcmus.uniflow.feature.performance.domain.model

/**
 * Canonical course ID and reconciliation policy for TV4-owned `users/{uid}/courses`.
 *
 * Guarantees stable document IDs across manual creation, imports, and reimports while
 * preserving existing/legacy document IDs (e.g., `demo-course-1` or timestamp-suffixed IDs)
 * so cross-feature references from `courseAttempts`, TV1 `events`, and TV2 `documents`
 * stay intact.
 */
object CourseIdPolicy {

    private val NON_ALNUM_REGEX = Regex("[^a-z0-9]+")

    fun normalizeCourseCode(raw: String): String = raw.trim().uppercase()

    fun canonicalCourseId(code: String): String {
        val normalized = normalizeCourseCode(code)
        val slug = normalized
            .lowercase()
            .replace(NON_ALNUM_REGEX, "_")
            .trim('_')
        require(slug.isNotEmpty()) { "Mã môn học không hợp lệ: '$code'" }
        return "c_$slug"
    }

    data class ReconciledCourseBatch(
        val resolvedCourses: List<Course>,
        val codeToCourseId: Map<String, String>,
        val preservedExistingIds: Set<String>,
        val createdIds: Set<String>
    )

    fun reconcileCoursesByCode(
        existing: List<Course>,
        incoming: List<Course>
    ): ReconciledCourseBatch {
        val existingByCode: Map<String, Course> = existing
            .groupBy { normalizeCourseCode(it.code) }
            .mapValues { (code, docs) ->
                val preferredId = runCatching { canonicalCourseId(code) }.getOrNull()
                docs.firstOrNull { it.id == preferredId } ?: docs.minBy { it.id }
            }
        val existingById: Map<String, Course> = existing.associateBy { it.id }

        val dedupedIncoming = LinkedHashMap<String, Course>()
        for (course in incoming) {
            val code = normalizeCourseCode(course.code)
            dedupedIncoming[code] = course.copy(code = code)
        }

        val resolved = mutableListOf<Course>()
        val codeToCourseId = LinkedHashMap<String, String>()
        val preservedIds = linkedSetOf<String>()
        val createdIds = linkedSetOf<String>()

        for ((code, course) in dedupedIncoming) {
            val matched = existingByCode[code] ?: existingById[course.id.trim()]
            val resolvedId = if (matched != null) {
                preservedIds += matched.id
                matched.id
            } else {
                val id = canonicalCourseId(code)
                createdIds += id
                id
            }
            val cleanCourse = course.copy(
                id = resolvedId,
                code = code,
                name = course.name.trim(),
                semester = course.semester.trim()
            )
            resolved += cleanCourse
            codeToCourseId[code] = resolvedId
        }

        return ReconciledCourseBatch(
            resolvedCourses = resolved,
            codeToCourseId = codeToCourseId,
            preservedExistingIds = preservedIds,
            createdIds = createdIds
        )
    }
}
