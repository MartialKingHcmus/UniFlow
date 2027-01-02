package vn.hcmus.uniflow.feature.performance.domain.model

enum class KnowledgeBlock(val displayName: String) {
    GENERAL("Đại cương"),
    FOUNDATION("Cơ sở ngành"),
    SPECIALIZED("Chuyên ngành"),
    ELECTIVE("Tự chọn"),
    GRADUATION("Tốt nghiệp")
}

/**
 * Shared `courses` collection contract owned by TV4.
 * Linked by TV1 (Timetable), TV2 (Resources), and TV3 (Projects) via [id].
 */
data class Course(
    val id: String,
    val code: String,
    val name: String,
    val credits: Int,
    val semester: String,
    val semesterNumber: Int = 1,
    val isRequired: Boolean = true,
    val knowledgeBlock: KnowledgeBlock = KnowledgeBlock.FOUNDATION,
    val prereqCodes: List<String> = emptyList(),
    val countsInGpa: Boolean = true,
    val countsTowardEarnedCredits: Boolean = true
)

