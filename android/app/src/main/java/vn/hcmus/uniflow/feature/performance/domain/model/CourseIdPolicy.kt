package vn.hcmus.uniflow.feature.performance.domain.model

import java.security.MessageDigest

/**
 * Canonical course ID and reconciliation policy for TV4-owned `users/{uid}/courses`.
 *
 * - Pure alphanumeric codes map to `c_<lowercase>` (e.g., `CSC1000` -> `c_csc1000`).
 * - Codes containing punctuation/whitespace append an 8-char SHA-256 hash of the normalized
 *   code (e.g., `CSC-10001` vs `CSC 10001`) so distinct normalized codes never collapse to
 *   the same Firestore document ID.
 * - Reconciliation matches existing documents strictly by normalized `code` / legacy
 *   `courseCode`, preserving existing/legacy IDs (`demo-course-1`, timestamped IDs) and
 *   failing fast on any ID collision with a different course code.
 */
object CourseIdPolicy {

    private val NON_ALNUM_REGEX = Regex("[^a-z0-9]+")
    private val PURE_ALNUM_REGEX = Regex("^[A-Z0-9]+$")

    fun normalizeCourseCode(raw: String): String = raw.trim().uppercase()

    fun canonicalCourseId(code: String): String {
        val normalized = normalizeCourseCode(code)
        val slug = normalized
            .lowercase()
            .replace(NON_ALNUM_REGEX, "_")
            .trim('_')
        require(slug.isNotEmpty()) { "Mã môn học không hợp lệ: '$code'" }
        return if (PURE_ALNUM_REGEX.matches(normalized)) {
            "c_${normalized.lowercase()}"
        } else {
            "c_${slug}_${shortHash8(normalized)}"
        }
    }

    private fun shortHash8(value: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(value.toByteArray(Charsets.UTF_8))
        return buildString(8) {
            for (i in 0 until 4) {
                val b = digest[i].toInt() and 0xFF
                append(HEX_CHARS[b ushr 4])
                append(HEX_CHARS[b and 0x0F])
            }
        }
    }

    private const val HEX_CHARS = "0123456789abcdef"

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
        val existingOwnerCodeById: Map<String, String> = existing.associate {
            it.id to normalizeCourseCode(it.code)
        }

        val dedupedIncoming = LinkedHashMap<String, Course>()
        for (course in incoming) {
            val code = normalizeCourseCode(course.code)
            dedupedIncoming[code] = course.copy(code = code)
        }

        val resolved = mutableListOf<Course>()
        val codeToCourseId = LinkedHashMap<String, String>()
        val preservedIds = linkedSetOf<String>()
        val createdIds = linkedSetOf<String>()
        val claimedCodeById = mutableMapOf<String, String>()

        for ((code, course) in dedupedIncoming) {
            // Strictly match existing documents by normalized code/courseCode — never hijack by ID.
            val matched = existingByCode[code]
            val resolvedId = if (matched != null) {
                val id = matched.id
                val claimed = claimedCodeById[id]
                if (claimed != null && claimed != code) {
                    throw IllegalStateException(
                        "Xung đột ID tài liệu '$id' giữa '$claimed' và '$code'."
                    )
                }
                claimedCodeById[id] = code
                preservedIds += id
                id
            } else {
                val candidateId = canonicalCourseId(code)
                val occupyingCode = existingOwnerCodeById[candidateId]
                if (occupyingCode != null && occupyingCode != code) {
                    throw IllegalStateException(
                        "Xung đột ID tài liệu '$candidateId': đã thuộc về môn '$occupyingCode', không thể ghi bằng mã '$code'."
                    )
                }
                val claimed = claimedCodeById[candidateId]
                if (claimed != null && claimed != code) {
                    throw IllegalStateException(
                        "Xung đột ID tài liệu '$candidateId' giữa '$claimed' và '$code'."
                    )
                }
                claimedCodeById[candidateId] = code
                createdIds += candidateId
                candidateId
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
