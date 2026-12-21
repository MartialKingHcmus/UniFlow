package vn.hcmus.uniflow.feature.learning.ui.screen

import vn.hcmus.uniflow.core.designsystem.AppRefresh
import vn.hcmus.uniflow.core.designsystem.frostedAppearance
import vn.hcmus.uniflow.core.designsystem.AppTopBar
import vn.hcmus.uniflow.core.designsystem.AppPageTitle
import vn.hcmus.uniflow.core.designsystem.pageContainerColor
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import vn.hcmus.uniflow.feature.learning.di.LearningContainer
import vn.hcmus.uniflow.feature.learning.ui.component.CourseCard
import vn.hcmus.uniflow.feature.learning.ui.component.CourseCardShimmer
import vn.hcmus.uniflow.feature.learning.ui.component.MockDataBanner
import vn.hcmus.uniflow.feature.learning.ui.component.SemesterChipRow
import vn.hcmus.uniflow.feature.learning.ui.state.MyCoursesEffect
import vn.hcmus.uniflow.feature.learning.ui.state.MyCoursesEmptyReason
import vn.hcmus.uniflow.feature.learning.ui.state.MyCoursesUiEvent
import vn.hcmus.uniflow.feature.learning.ui.state.MyCoursesUiState
import vn.hcmus.uniflow.feature.learning.ui.viewmodel.MyCoursesViewModel

@Composable
fun MyCoursesRoute(
    container: LearningContainer,
    onOpenCourse: (String) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: MyCoursesViewModel = viewModel(
        key = "my_courses:${container.ownerUid}",
        factory = container.provideMyCoursesViewModelFactory(),
    ),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(viewModel) {
        viewModel.effects.collect { effect ->
            when (effect) {
                is MyCoursesEffect.NavigateToDocumentLibrary -> onOpenCourse(effect.courseId)
            }
        }
    }

    MyCoursesScreen(
        uiState = uiState,
        onEvent = viewModel::onEvent,
        modifier = modifier,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MyCoursesScreen(
    uiState: MyCoursesUiState,
    onEvent: (MyCoursesUiEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val dismissKeyboard = {
        focusManager.clearFocus()
        keyboardController?.hide()
        Unit
    }

    Scaffold(
        containerColor = pageContainerColor,
        modifier = modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                detectTapGestures(onTap = { dismissKeyboard() })
            },
        topBar = {
            AppTopBar(
                title = {
                    AppPageTitle("Môn học của tôi")
                },
            )
        },
    ) { innerPadding ->
        AppRefresh(uiState is MyCoursesUiState.Loading, { onEvent(MyCoursesUiEvent.Retry) }, Modifier.padding(innerPadding)) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (uiState.showMockBanner) {
                    MockDataBanner()
                }

                if (uiState.semesters.isNotEmpty()) {
                    SemesterChipRow(
                        semesters = uiState.semesters,
                        selectedSemesterId = uiState.selectedSemesterId,
                        onSelectSemester = { semesterId ->
                            dismissKeyboard()
                            onEvent(MyCoursesUiEvent.SelectSemester(semesterId))
                        },
                    )
                }

                OutlinedTextField(
                    value = uiState.searchQuery,
                    onValueChange = { query ->
                        onEvent(MyCoursesUiEvent.SearchQueryChanged(query))
                    },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { dismissKeyboard() }),
                    placeholder = {
                        Text(text = "Tìm theo tên môn hoặc mã học phần")
                    },
                    trailingIcon = if (uiState.searchQuery.isNotEmpty()) {
                        {
                            TextButton(onClick = { onEvent(MyCoursesUiEvent.ClearSearch) }) {
                                Text(text = "Xóa")
                            }
                        }
                    } else {
                        null
                    },
                )

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                ) {
                    when (uiState) {
                        is MyCoursesUiState.Loading -> {
                            LoadingCoursesGrid()
                        }

                        is MyCoursesUiState.Success -> {
                            LazyVerticalGrid(
                                columns = GridCells.Adaptive(minSize = if (frostedAppearance) 144.dp else 164.dp),
                                modifier = Modifier.fillMaxSize(),
                                contentPadding = PaddingValues(bottom = 16.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                items(
                                    items = uiState.courses,
                                    key = { it.course.courseId },
                                ) { summary ->
                                    CourseCard(
                                        summary = summary,
                                        onClick = {
                                            dismissKeyboard()
                                            onEvent(MyCoursesUiEvent.CourseClicked(summary.course.courseId))
                                        },
                                    )
                                }
                            }
                        }

                        is MyCoursesUiState.Empty -> {
                            EmptyCoursesContent(
                                reason = uiState.reason,
                                onClearSearch = { onEvent(MyCoursesUiEvent.ClearSearch) },
                            )
                        }

                        is MyCoursesUiState.Error -> {
                            ErrorCoursesContent(
                                message = uiState.message,
                                onRetry = { onEvent(MyCoursesUiEvent.Retry) },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LoadingCoursesGrid() {
    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = if (frostedAppearance) 144.dp else 164.dp),
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        items(count = 4) {
            CourseCardShimmer()
        }
    }
}

@Composable
private fun EmptyCoursesContent(
    reason: MyCoursesEmptyReason,
    onClearSearch: () -> Unit,
) {
    val message = when (reason) {
        MyCoursesEmptyReason.NO_ENROLLED_COURSES -> "Chưa đăng ký môn nào"
        MyCoursesEmptyReason.NO_SEARCH_RESULTS -> "Không tìm thấy môn phù hợp"
    }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        if (reason == MyCoursesEmptyReason.NO_SEARCH_RESULTS) {
            Spacer(modifier = Modifier.height(12.dp))
            OutlinedButton(onClick = onClearSearch) {
                Text(text = "Xóa tìm kiếm")
            }
        }
    }
}

@Composable
private fun ErrorCoursesContent(
    message: String,
    onRetry: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.error,
            textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(16.dp))
        Button(onClick = onRetry) {
            Text(text = "Thử lại")
        }
    }
}
