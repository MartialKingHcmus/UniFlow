package vn.hcmus.uniflow.feature.learning.di

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import vn.hcmus.uniflow.feature.learning.data.repository.FakeBehavior
import vn.hcmus.uniflow.feature.learning.data.repository.FakeCourseRepository
import vn.hcmus.uniflow.feature.learning.data.repository.FakeDocumentRepository
import vn.hcmus.uniflow.feature.learning.data.repository.FakeLearningRepository
import vn.hcmus.uniflow.feature.learning.domain.repository.CourseRepository
import vn.hcmus.uniflow.feature.learning.domain.repository.DocumentRepository
import vn.hcmus.uniflow.feature.learning.domain.repository.LearningRepository
import vn.hcmus.uniflow.feature.learning.domain.usecase.GetCourseSummariesUseCase
import vn.hcmus.uniflow.feature.learning.domain.usecase.GetSemestersUseCase
import vn.hcmus.uniflow.feature.learning.ui.viewmodel.MyCoursesViewModel

object LearningContainer {
    val dataMode: LearningDataMode = LearningDataMode.MOCK

    @Volatile
    var fakeBehavior: FakeBehavior = FakeBehavior()

    val isMockBannerVisible: Boolean
        get() = dataMode == LearningDataMode.MOCK

    private val courseRepository: CourseRepository by lazy {
        when (dataMode) {
            LearningDataMode.MOCK -> FakeCourseRepository(behaviorProvider = { fakeBehavior })
            LearningDataMode.FIREBASE -> throw NotImplementedError("Firebase CourseRepository not implemented yet")
        }
    }

    private val documentRepository: DocumentRepository by lazy {
        when (dataMode) {
            LearningDataMode.MOCK -> FakeDocumentRepository(behaviorProvider = { fakeBehavior })
            LearningDataMode.FIREBASE -> throw NotImplementedError("Firebase DocumentRepository not implemented yet")
        }
    }

    private val learningRepository: LearningRepository by lazy {
        when (dataMode) {
            LearningDataMode.MOCK -> FakeLearningRepository(behaviorProvider = { fakeBehavior })
            LearningDataMode.FIREBASE -> throw NotImplementedError("Firebase LearningRepository not implemented yet")
        }
    }

    fun provideGetSemestersUseCase(): GetSemestersUseCase = GetSemestersUseCase(courseRepository)

    fun provideGetCourseSummariesUseCase(): GetCourseSummariesUseCase = GetCourseSummariesUseCase(
        courseRepository = courseRepository,
        documentRepository = documentRepository,
        learningRepository = learningRepository,
    )

    fun provideMyCoursesViewModelFactory(): ViewModelProvider.Factory {
        return object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                if (modelClass.isAssignableFrom(MyCoursesViewModel::class.java)) {
                    return MyCoursesViewModel(
                        getSemestersUseCase = provideGetSemestersUseCase(),
                        getCourseSummariesUseCase = provideGetCourseSummariesUseCase(),
                        showMockBanner = isMockBannerVisible,
                    ) as T
                }
                throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
            }
        }
    }
}
