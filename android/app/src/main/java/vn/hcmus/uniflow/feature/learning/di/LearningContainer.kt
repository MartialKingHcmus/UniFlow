package vn.hcmus.uniflow.feature.learning.di

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import java.io.File
import vn.hcmus.uniflow.core.storage.FileRepository
import vn.hcmus.uniflow.core.storage.fake.FakeFileRepository
import vn.hcmus.uniflow.feature.learning.data.datasource.local.mock.MockSession
import vn.hcmus.uniflow.feature.learning.data.repository.FakeBehavior
import vn.hcmus.uniflow.feature.learning.data.repository.FakeCourseRepository
import vn.hcmus.uniflow.feature.learning.data.repository.FakeDocumentRepository
import vn.hcmus.uniflow.feature.learning.data.repository.FakeLearningRepository
import vn.hcmus.uniflow.feature.learning.domain.repository.CourseRepository
import vn.hcmus.uniflow.feature.learning.domain.repository.DocumentRepository
import vn.hcmus.uniflow.feature.learning.domain.repository.LearningRepository
import vn.hcmus.uniflow.feature.learning.domain.usecase.DeleteDocumentUseCase
import vn.hcmus.uniflow.feature.learning.domain.usecase.GetCourseSummariesUseCase
import vn.hcmus.uniflow.feature.learning.domain.usecase.GetSemestersUseCase
import vn.hcmus.uniflow.feature.learning.domain.usecase.ObserveDocumentsUseCase
import vn.hcmus.uniflow.feature.learning.domain.usecase.RenameDocumentUseCase
import vn.hcmus.uniflow.feature.learning.domain.usecase.RetryUploadUseCase
import vn.hcmus.uniflow.feature.learning.domain.usecase.UploadDocumentUseCase
import vn.hcmus.uniflow.feature.learning.ui.viewmodel.DocumentLibraryViewModel
import vn.hcmus.uniflow.feature.learning.ui.viewmodel.MyCoursesViewModel

object LearningContainer {
    val dataMode: LearningDataMode = LearningDataMode.MOCK

    @Volatile
    var fakeBehavior: FakeBehavior = FakeBehavior()

    @Volatile
    private var cacheDir: File = File(System.getProperty("java.io.tmpdir"), "uniflow_mock_cache")

    val isMockBannerVisible: Boolean
        get() = dataMode == LearningDataMode.MOCK

    fun configureCacheDir(dir: File) {
        cacheDir = dir
    }

    private val courseRepository: CourseRepository by lazy {
        when (dataMode) {
            LearningDataMode.MOCK -> FakeCourseRepository(behaviorProvider = { fakeBehavior })
            LearningDataMode.FIREBASE -> throw NotImplementedError("Firebase CourseRepository not implemented yet")
        }
    }

    // Shared singleton so uploads/deletes on Screen 2.2 immediately reflect on Screen 2.1 counts.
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

    private val fileRepository: FileRepository by lazy {
        when (dataMode) {
            LearningDataMode.MOCK -> FakeFileRepository(
                cacheRootProvider = { cacheDir },
                uidProvider = { MockSession.currentUid },
                failUploadProvider = { fakeBehavior.failUpload },
                failDeleteProvider = { fakeBehavior.failDelete },
                stepDelayMsProvider = { fakeBehavior.uploadStepDelayMs },
            )
            LearningDataMode.FIREBASE -> throw NotImplementedError("Firebase FileRepository not implemented yet")
        }
    }

    fun provideGetSemestersUseCase(): GetSemestersUseCase = GetSemestersUseCase(courseRepository)

    fun provideGetCourseSummariesUseCase(): GetCourseSummariesUseCase = GetCourseSummariesUseCase(
        courseRepository = courseRepository,
        documentRepository = documentRepository,
        learningRepository = learningRepository,
    )

    fun provideObserveDocumentsUseCase(): ObserveDocumentsUseCase =
        ObserveDocumentsUseCase(documentRepository)

    fun provideUploadDocumentUseCase(): UploadDocumentUseCase = UploadDocumentUseCase(
        documentRepository = documentRepository,
        fileRepository = fileRepository,
    )

    fun provideRetryUploadUseCase(): RetryUploadUseCase =
        RetryUploadUseCase(provideUploadDocumentUseCase())

    fun provideRenameDocumentUseCase(): RenameDocumentUseCase =
        RenameDocumentUseCase(documentRepository)

    fun provideDeleteDocumentUseCase(): DeleteDocumentUseCase = DeleteDocumentUseCase(
        documentRepository = documentRepository,
        fileRepository = fileRepository,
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

    fun provideDocumentLibraryViewModelFactory(courseId: String): ViewModelProvider.Factory {
        return object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                if (modelClass.isAssignableFrom(DocumentLibraryViewModel::class.java)) {
                    return DocumentLibraryViewModel(
                        courseId = courseId,
                        observeDocumentsUseCase = provideObserveDocumentsUseCase(),
                        uploadDocumentUseCase = provideUploadDocumentUseCase(),
                        retryUploadUseCase = provideRetryUploadUseCase(),
                        renameDocumentUseCase = provideRenameDocumentUseCase(),
                        deleteDocumentUseCase = provideDeleteDocumentUseCase(),
                        showMockBanner = isMockBannerVisible,
                    ) as T
                }
                throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
            }
        }
    }
}
