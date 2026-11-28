package vn.hcmus.uniflow.feature.learning.ui.screen

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import vn.hcmus.uniflow.core.model.CourseRef
import vn.hcmus.uniflow.core.model.CourseRepository

sealed interface CourseListUiState {
    data object Loading : CourseListUiState
    data object Empty : CourseListUiState
    data class Success(val courses: List<CourseRef>) : CourseListUiState
    data class Error(val message: String) : CourseListUiState
}

/** Small UI -> state holder -> repository example. The feature owner chooses final DI/ViewModel wiring. */
class CourseListViewModel(private val repository: CourseRepository) : ViewModel() {
    private val mutableState = MutableStateFlow<CourseListUiState>(CourseListUiState.Loading)
    val state: StateFlow<CourseListUiState> = mutableState
    fun load(uid: String) {
        viewModelScope.launch {
            mutableState.value = CourseListUiState.Loading
            try {
                repository.observeCourses(uid).collect { courses ->
                    mutableState.value = if (courses.isEmpty()) CourseListUiState.Empty else CourseListUiState.Success(courses)
                }
            } catch (error: Exception) {
                mutableState.value = CourseListUiState.Error(error.message ?: "Could not load courses")
            }
        }
    }
}

@Composable
fun CourseListExample(state: StateFlow<CourseListUiState>) {
    when (val value = state.collectAsState().value) {
        CourseListUiState.Loading -> Text("Loading courses")
        CourseListUiState.Empty -> Text("No courses yet")
        is CourseListUiState.Success -> Text("${value.courses.size} courses")
        is CourseListUiState.Error -> Text(value.message)
    }
}
