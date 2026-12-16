package vn.hcmus.uniflow.feature.learning.ui.state

sealed interface MyCoursesUiEvent {
    data class SelectSemester(val semesterId: String) : MyCoursesUiEvent

    data class SearchQueryChanged(val query: String) : MyCoursesUiEvent

    data object ClearSearch : MyCoursesUiEvent

    data object Retry : MyCoursesUiEvent

    data class CourseClicked(val courseId: String) : MyCoursesUiEvent
}

sealed interface MyCoursesEffect {
    data class NavigateToDocumentLibrary(val courseId: String) : MyCoursesEffect
}
