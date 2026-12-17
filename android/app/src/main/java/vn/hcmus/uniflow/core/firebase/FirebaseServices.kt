package vn.hcmus.uniflow.core.firebase

import android.app.Application
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.storage.FirebaseStorage
import com.google.firebase.storage.StorageReference
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import vn.hcmus.uniflow.BuildConfig
import vn.hcmus.uniflow.core.auth.AuthRepository
import vn.hcmus.uniflow.core.auth.FirebaseAuthRepository
import vn.hcmus.uniflow.core.auth.SessionCoordinator
import vn.hcmus.uniflow.core.model.CourseRepository
import vn.hcmus.uniflow.core.model.SemesterRepository

/** Shared dependency provider. Debug is always a demo project on local emulators; release uses the configured cloud app. */
object FirebaseServices {
    private const val DEMO_PROJECT = "demo-uniflow"
    private const val DEMO_STORAGE_BUCKET = "$DEMO_PROJECT.appspot.com"
    private const val ANDROID_EMULATOR_HOST = "10.0.2.2"
    private lateinit var selectedApp: FirebaseApp
    private val storage: FirebaseStorage by lazy {
        FirebaseStorage.getInstance(selectedApp).also { service ->
            if (BuildConfig.DEBUG) service.useEmulator(ANDROID_EMULATOR_HOST, 9199)
        }
    }
    lateinit var auth: FirebaseAuth
        private set
    lateinit var firestore: FirebaseFirestore
        private set
    lateinit var authRepository: AuthRepository
        private set
    lateinit var sessionCoordinator: SessionCoordinator
        private set
    lateinit var courseRepository: CourseRepository
        private set
    lateinit var semesterRepository: SemesterRepository
        private set

    fun initialize(application: Application) {
        check(!::selectedApp.isInitialized) { "FirebaseServices initialized twice" }
        selectedApp = if (BuildConfig.DEBUG) {
            val options = FirebaseOptions.Builder()
                .setProjectId(DEMO_PROJECT)
                .setStorageBucket(DEMO_STORAGE_BUCKET)
                .setApplicationId("1:1234567890:android:0123456789abcdef")
                .setApiKey("demo-uniflow-local-only")
                .build()
            FirebaseApp.initializeApp(application, options, "uniflow-emulator")
        } else {
            FirebaseApp.getInstance()
        }
        auth = FirebaseAuth.getInstance(selectedApp)
        firestore = FirebaseFirestore.getInstance(selectedApp)
        if (BuildConfig.DEBUG) {
            check(selectedApp.options.projectId == DEMO_PROJECT)
            auth.useEmulator(ANDROID_EMULATOR_HOST, 9099)
            firestore.useEmulator(ANDROID_EMULATOR_HOST, 8080)
        }
        authRepository = FirebaseAuthRepository(auth)
        sessionCoordinator = SessionCoordinator(
            authRepository,
            CoroutineScope(SupervisorJob() + Dispatchers.Default),
        )
        courseRepository = FirestoreCourseRepository(firestore, authRepository)
        semesterRepository = FirestoreSemesterRepository(firestore, authRepository)
    }

    /** The signed-in user's document object under the personal Storage Rules path. */
    fun personalDocumentStorageReference(documentId: String, fileName: String): StorageReference {
        val uid = checkNotNull(authRepository.currentUid()) { "Sign in to access personal documents" }
        require(listOf(uid, documentId, fileName).all { segment ->
            segment.isNotBlank() && segment != "." && segment != ".." &&
                '/' !in segment && '\\' !in segment
        }) { "Storage UID, document ID and file name must be single path segments" }

        return storage.reference.child("users/$uid/documents/$documentId/$fileName")
    }

    val projectId: String get() = selectedApp.options.projectId ?: error("Missing Firebase project ID")
    val usesEmulator: Boolean get() = BuildConfig.DEBUG
}
