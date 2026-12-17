package vn.hcmus.uniflow.feature.learning.di

import android.content.Context
import android.content.res.AssetManager
import android.graphics.Bitmap
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewmodel.CreationExtras
import java.io.File
import java.io.InputStream
import java.util.Locale
import vn.hcmus.uniflow.feature.learning.data.datasource.local.AndroidExternalDocumentOpener
import vn.hcmus.uniflow.feature.learning.data.datasource.local.AndroidPdfPageSourceFactory
import vn.hcmus.uniflow.feature.learning.data.datasource.local.mock.MockSeed
import vn.hcmus.uniflow.feature.learning.data.datasource.local.mock.MockSession
import vn.hcmus.uniflow.feature.learning.data.repository.FakeBehavior
import vn.hcmus.uniflow.feature.learning.data.repository.FakeCourseRepository
import vn.hcmus.uniflow.feature.learning.data.repository.FakeDocumentRepository
import vn.hcmus.uniflow.feature.learning.data.repository.FakeLearningFileRepository
import vn.hcmus.uniflow.feature.learning.data.repository.FakeLearningRepository
import vn.hcmus.uniflow.feature.learning.domain.repository.CourseRepository
import vn.hcmus.uniflow.feature.learning.domain.repository.DocumentRepository
import vn.hcmus.uniflow.feature.learning.domain.repository.ExternalDocumentOpener
import vn.hcmus.uniflow.feature.learning.domain.repository.LearningRepository
import vn.hcmus.uniflow.feature.learning.domain.repository.PdfPageSourceFactory
import vn.hcmus.uniflow.feature.learning.domain.storage.LearningFileRepository
import vn.hcmus.uniflow.feature.learning.domain.usecase.DeleteDocumentUseCase
import vn.hcmus.uniflow.feature.learning.domain.usecase.DeleteFlashcardSetUseCase
import vn.hcmus.uniflow.feature.learning.domain.usecase.DeleteNoteUseCase
import vn.hcmus.uniflow.feature.learning.domain.usecase.DeleteQuizSetUseCase
import vn.hcmus.uniflow.feature.learning.domain.usecase.GetCourseSummariesUseCase
import vn.hcmus.uniflow.feature.learning.domain.usecase.GetSemestersUseCase
import vn.hcmus.uniflow.feature.learning.domain.usecase.ObserveDocumentsUseCase
import vn.hcmus.uniflow.feature.learning.domain.usecase.ObserveNotesUseCase
import vn.hcmus.uniflow.feature.learning.domain.usecase.ObserveStudyHubUseCase
import vn.hcmus.uniflow.feature.learning.domain.usecase.PrepareDocumentForViewingUseCase
import vn.hcmus.uniflow.feature.learning.domain.usecase.RenameDocumentUseCase
import vn.hcmus.uniflow.feature.learning.domain.usecase.RetryUploadUseCase
import vn.hcmus.uniflow.feature.learning.domain.usecase.SaveFlashcardSetUseCase
import vn.hcmus.uniflow.feature.learning.domain.usecase.SaveNoteUseCase
import vn.hcmus.uniflow.feature.learning.domain.usecase.SaveQuizSetUseCase
import vn.hcmus.uniflow.feature.learning.domain.usecase.SubmitQuizAttemptUseCase
import vn.hcmus.uniflow.feature.learning.domain.usecase.SyncPendingNotesUseCase
import vn.hcmus.uniflow.feature.learning.domain.usecase.UpdateFlashcardStatusUseCase
import vn.hcmus.uniflow.feature.learning.domain.usecase.UploadDocumentUseCase
import vn.hcmus.uniflow.feature.learning.ui.viewmodel.DocumentLibraryViewModel
import vn.hcmus.uniflow.feature.learning.ui.viewmodel.DocumentViewerViewModel
import vn.hcmus.uniflow.feature.learning.ui.viewmodel.MyCoursesViewModel
import vn.hcmus.uniflow.feature.learning.ui.viewmodel.NoteEditorViewModel
import vn.hcmus.uniflow.feature.learning.ui.viewmodel.NotesViewModel
import vn.hcmus.uniflow.feature.learning.ui.viewmodel.StudyHubViewModel

// Scoped to one authenticated user on the navigation graph, shared by both Learning screens.
class LearningContainer(
    val ownerUid: String,
    private val cacheDir: File,
    private val appAssetManager: AssetManager? = null,
    currentUid: () -> String?,
) : ViewModel() {
    private val activeUid = { currentUid()?.takeIf { it == ownerUid }.orEmpty() }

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
            LearningDataMode.MOCK -> FakeDocumentRepository(
                behaviorProvider = { fakeBehavior },
                uidProvider = activeUid,
                ownerUid = ownerUid,
                initialDocuments = MockSeed.documents.filter { it.ownerUid == MockSession.DEFAULT_UID }.map {
                    it.copy(
                        ownerUid = ownerUid,
                        storagePath = "users/$ownerUid/documents/" + it.storagePath.substringAfter("/documents/"),
                    )
                },
            )
            LearningDataMode.FIREBASE -> throw NotImplementedError("Firebase DocumentRepository not implemented yet")
        }
    }

    private val learningRepository: LearningRepository by lazy {
        when (dataMode) {
            LearningDataMode.MOCK -> FakeLearningRepository(behaviorProvider = { fakeBehavior })
            LearningDataMode.FIREBASE -> throw NotImplementedError("Firebase LearningRepository not implemented yet")
        }
    }

    private val fileRepository: LearningFileRepository by lazy {
        when (dataMode) {
            LearningDataMode.MOCK -> FakeLearningFileRepository(
                cacheRootProvider = { cacheDir },
                uidProvider = activeUid,
                failUploadProvider = { fakeBehavior.failUpload },
                failDeleteProvider = { fakeBehavior.failDelete },
                stepDelayMsProvider = { fakeBehavior.uploadStepDelayMs },
                assetStreamProvider = ::openMockAssetForStoragePath,
                failOpenProvider = { fakeBehavior.failOpen },
                missingFileProvider = { fakeBehavior.missingFile },
                corruptPdfProvider = { fakeBehavior.corruptPdf },
            )
            LearningDataMode.FIREBASE -> throw NotImplementedError("Firebase LearningFileRepository not implemented yet")
        }
    }

    private val pdfPageSourceFactory: PdfPageSourceFactory<Bitmap> by lazy {
        AndroidPdfPageSourceFactory(passwordPdfProvider = { fakeBehavior.passwordPdf })
    }

    private val externalDocumentOpener: ExternalDocumentOpener by lazy {
        AndroidExternalDocumentOpener()
    }

    private fun openMockAssetForStoragePath(storagePath: String): InputStream? {
        val assets = appAssetManager ?: return null
        val ext = storagePath.substringAfterLast('.', "").lowercase(Locale.ROOT)
        val assetPath = when (ext) {
            "pdf" -> "mock/sample_lecture.pdf"
            "png" -> "mock/sample_diagram.png"
            "jpg", "jpeg" -> "mock/sample_photo.jpg"
            "txt", "csv" -> "mock/sample_notes.txt"
            else -> "mock/sample_office.docx"
        }
        return runCatching { assets.open(assetPath) }.getOrNull()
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

    fun providePrepareDocumentForViewingUseCase(): PrepareDocumentForViewingUseCase =
        PrepareDocumentForViewingUseCase(
            documentRepository = documentRepository,
            fileRepository = fileRepository,
            pdfPageCountProvider = { file ->
                pdfPageSourceFactory.open(file).map { source ->
                    source.use { it.pageCount }
                }
            },
        )

    fun provideObserveNotesUseCase(): ObserveNotesUseCase =
        ObserveNotesUseCase(learningRepository)

    fun provideSaveNoteUseCase(): SaveNoteUseCase =
        SaveNoteUseCase(learningRepository)

    fun provideDeleteNoteUseCase(): DeleteNoteUseCase =
        DeleteNoteUseCase(learningRepository)

    fun provideSyncPendingNotesUseCase(): SyncPendingNotesUseCase =
        SyncPendingNotesUseCase(learningRepository)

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
                        ownerUidProvider = activeUid,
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

    fun provideDocumentViewerViewModelFactory(documentId: String): ViewModelProvider.Factory {
        return object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(
                modelClass: Class<T>,
                extras: CreationExtras,
            ): T {
                if (modelClass.isAssignableFrom(DocumentViewerViewModel::class.java)) {
                    val savedStateHandle = extras.createSavedStateHandle()
                    return DocumentViewerViewModel(
                        documentId = documentId,
                        prepareDocumentForViewingUseCase = providePrepareDocumentForViewingUseCase(),
                        pdfPageSourceFactory = pdfPageSourceFactory,
                        externalDocumentOpener = externalDocumentOpener,
                        savedStateHandle = savedStateHandle,
                        showMockBanner = isMockBannerVisible,
                    ) as T
                }
                throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
            }

            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                if (modelClass.isAssignableFrom(DocumentViewerViewModel::class.java)) {
                    return DocumentViewerViewModel(
                        documentId = documentId,
                        prepareDocumentForViewingUseCase = providePrepareDocumentForViewingUseCase(),
                        pdfPageSourceFactory = pdfPageSourceFactory,
                        externalDocumentOpener = externalDocumentOpener,
                        savedStateHandle = null,
                        showMockBanner = isMockBannerVisible,
                    ) as T
                }
                throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
            }
        }
    }

    fun provideNotesViewModelFactory(courseId: String): ViewModelProvider.Factory {
        return object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                if (modelClass.isAssignableFrom(NotesViewModel::class.java)) {
                    return NotesViewModel(
                        courseId = courseId,
                        observeNotesUseCase = provideObserveNotesUseCase(),
                        observeDocumentsUseCase = provideObserveDocumentsUseCase(),
                        deleteNoteUseCase = provideDeleteNoteUseCase(),
                        syncPendingNotesUseCase = provideSyncPendingNotesUseCase(),
                        isOfflineProvider = { fakeBehavior.offline },
                        showMockBanner = isMockBannerVisible,
                    ) as T
                }
                throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
            }
        }
    }

    fun provideNoteEditorViewModelFactory(
        courseId: String,
        noteId: String,
        initialDocumentId: String?,
    ): ViewModelProvider.Factory {
        return object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(
                modelClass: Class<T>,
                extras: CreationExtras,
            ): T {
                if (modelClass.isAssignableFrom(NoteEditorViewModel::class.java)) {
                    return NoteEditorViewModel(
                        courseId = courseId,
                        noteIdArg = noteId,
                        initialDocumentId = initialDocumentId,
                        learningRepository = learningRepository,
                        observeDocumentsUseCase = provideObserveDocumentsUseCase(),
                        saveNoteUseCase = provideSaveNoteUseCase(),
                        savedStateHandle = extras.createSavedStateHandle(),
                        showMockBanner = isMockBannerVisible,
                    ) as T
                }
                throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
            }

            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                if (modelClass.isAssignableFrom(NoteEditorViewModel::class.java)) {
                    return NoteEditorViewModel(
                        courseId = courseId,
                        noteIdArg = noteId,
                        initialDocumentId = initialDocumentId,
                        learningRepository = learningRepository,
                        observeDocumentsUseCase = provideObserveDocumentsUseCase(),
                        saveNoteUseCase = provideSaveNoteUseCase(),
                        savedStateHandle = null,
                        showMockBanner = isMockBannerVisible,
                    ) as T
                }
                throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
            }
        }
    }

    fun provideStudyHubViewModelFactory(courseId: String): ViewModelProvider.Factory {
        return object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                if (modelClass.isAssignableFrom(StudyHubViewModel::class.java)) {
                    return StudyHubViewModel(
                        courseId = courseId,
                        observeStudyHubUseCase = ObserveStudyHubUseCase(learningRepository),
                        saveFlashcardSetUseCase = SaveFlashcardSetUseCase(learningRepository),
                        updateFlashcardStatusUseCase = UpdateFlashcardStatusUseCase(learningRepository),
                        deleteFlashcardSetUseCase = DeleteFlashcardSetUseCase(learningRepository),
                        saveQuizSetUseCase = SaveQuizSetUseCase(learningRepository),
                        deleteQuizSetUseCase = DeleteQuizSetUseCase(learningRepository),
                        submitQuizAttemptUseCase = SubmitQuizAttemptUseCase(learningRepository),
                        showMockBanner = isMockBannerVisible,
                    ) as T
                }
                throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
            }
        }
    }
}
