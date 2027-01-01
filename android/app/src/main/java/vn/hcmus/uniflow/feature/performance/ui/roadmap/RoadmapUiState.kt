package vn.hcmus.uniflow.feature.performance.ui.roadmap

import vn.hcmus.uniflow.feature.performance.domain.model.Course
import vn.hcmus.uniflow.feature.performance.domain.model.CourseStatus
import vn.hcmus.uniflow.feature.performance.domain.model.CurriculumDraftItem
import vn.hcmus.uniflow.feature.performance.domain.model.CurriculumSourceType
import vn.hcmus.uniflow.feature.performance.domain.model.CurriculumValidationResult
import vn.hcmus.uniflow.feature.performance.domain.model.CurriculumVersion
import vn.hcmus.uniflow.feature.performance.domain.model.KnowledgeBlock

enum class RequiredFilter(val label: String) {
    ALL("Tất cả"),
    REQUIRED("Bắt buộc"),
    ELECTIVE("Tự chọn")
}

data class RoadmapCourseItem(
    val course: Course,
    val status: CourseStatus
)

data class CurriculumImportDraftState(
    val items: List<CurriculumDraftItem>,
    val validation: CurriculumValidationResult,
    val sourceType: CurriculumSourceType,
    val sourceLabel: String,
    val isExtractingAi: Boolean = false
)

data class RoadmapContent(
    val groupedBySemester: Map<Int, List<RoadmapCourseItem>>,
    val selectedBlock: KnowledgeBlock?,
    val requiredFilter: RequiredFilter,
    val totalCredits: Int,
    val passedCredits: Int,
    val curriculumVersions: List<CurriculumVersion> = emptyList(),
    val importDraft: CurriculumImportDraftState? = null,
    val feedbackMessage: String? = null,
    val validationError: String? = null
)

sealed interface RoadmapUiState {
    data object Loading : RoadmapUiState
    data class Empty(val message: String) : RoadmapUiState
    data class Error(val message: String) : RoadmapUiState
    data class Success(val data: RoadmapContent) : RoadmapUiState
}
