package vn.hcmus.uniflow.feature.performance.domain.model

enum class CurriculumSourceType {
    CSV,
    PDF,
    IMAGE,
    MANUAL
}

data class CourseEquivalence(
    val equivalenceGroupId: String,
    val courseCodes: List<String>
)

data class KnowledgeBlockRule(
    val id: String,
    val name: String,
    val block: KnowledgeBlock,
    val requiredCredits: Int,
    val strictCap: Boolean = true,
    val hasUnknownRule: Boolean = false,
    val eligibleCourseCodes: List<String> = emptyList()
)

data class CurriculumDraftItem(
    val rowIndex: Int,
    val courseCode: String,
    val courseName: String,
    val credits: Int,
    val knowledgeBlock: KnowledgeBlock?,
    val isMandatory: Boolean = true,
    val recommendedTerm: Int = 1,
    val prereqCodes: List<String> = emptyList(),
    val notes: String = ""
)

enum class DraftIssueSeverity {
    ERROR,
    WARNING
}

data class DraftValidationIssue(
    val rowIndex: Int,
    val code: String,
    val message: String,
    val severity: DraftIssueSeverity
)

data class CurriculumValidationResult(
    val errors: List<DraftValidationIssue>,
    val warnings: List<DraftValidationIssue>,
    val canCommit: Boolean
)

data class CurriculumVersion(
    val id: String,
    val major: String,
    val cohort: String,
    val versionNumber: Int,
    val sourceFileId: String? = null,
    val sourceType: CurriculumSourceType = CurriculumSourceType.CSV,
    val retakePolicy: RetakePolicy = RetakePolicy.BEST,
    val allowSplitCourseCredits: Boolean = false,
    val equivalences: List<CourseEquivalence> = emptyList(),
    val blocks: List<KnowledgeBlockRule> = emptyList(),
    val items: List<Course> = emptyList(),
    val confirmedAtEpochMs: Long = 0L
)
