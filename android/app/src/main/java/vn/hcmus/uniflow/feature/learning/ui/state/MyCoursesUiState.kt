package vn.hcmus.uniflow.feature.learning.ui.state

import vn.hcmus.uniflow.feature.learning.domain.model.CourseSummary
import vn.hcmus.uniflow.feature.learning.domain.model.LearningErrorCode
import vn.hcmus.uniflow.feature.learning.domain.model.Semester

enum class MyCoursesEmptyReason {
    NO_ENROLLED_COURSES,
    NO_SEARCH_RESULTS,
}

sealed interface MyCoursesUiState {
    val semesters: List<Semester>
    val selectedSemesterId: String?
    val searchQuery: String
    val showMockBanner: Boolean

    data class Loading(
        override val semesters: List<Semester> = emptyList(),
        override val selectedSemesterId: String? = null,
        override val searchQuery: String = "",
        override val showMockBanner: Boolean = false,
    ) : MyCoursesUiState

    data class Success(
        override val semesters: List<Semester>,
        override val selectedSemesterId: String?,
        override val searchQuery: String,
        override val showMockBanner: Boolean,
        val courses: List<CourseSummary>,
    ) : MyCoursesUiState

    data class Empty(
        override val semesters: List<Semester>,
        override val selectedSemesterId: String?,
        override val searchQuery: String,
        override val showMockBanner: Boolean,
        val reason: MyCoursesEmptyReason,
    ) : MyCoursesUiState

    data class Error(
        override val semesters: List<Semester>,
        override val selectedSemesterId: String?,
        override val searchQuery: String,
        override val showMockBanner: Boolean,
        val errorCode: LearningErrorCode?,
        val message: String,
    ) : MyCoursesUiState
}
