package vn.hcmus.uniflow.core.firebase

import android.app.Application
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.functions.FirebaseFunctions
import vn.hcmus.uniflow.core.model.ProjectSummaryRepository
import com.google.firebase.storage.FirebaseStorage
import com.google.firebase.storage.StorageReference
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import vn.hcmus.uniflow.BuildConfig
import vn.hcmus.uniflow.core.auth.AuthRepository
import vn.hcmus.uniflow.core.auth.FirebaseAuthRepository
import vn.hcmus.uniflow.core.auth.GoogleSignInClient
import vn.hcmus.uniflow.core.auth.SessionCoordinator
import vn.hcmus.uniflow.core.model.CourseRepository
import vn.hcmus.uniflow.core.model.SemesterRepository

/** Emulator is the debug default; cloud debug is an explicit Gradle opt-in. Release always uses cloud. */
object FirebaseServices {
    fun projectFiles(projectId: String, uid: String): vn.hcmus.uniflow.core.model.ProjectFileRepository {
        val supabaseBase = "${BuildConfig.SUPABASE_URL}/functions/v1/project-api"
        val endpoint = if (BuildConfig.USE_SUPABASE_PROJECT_BACKEND) "$supabaseBase/projectFileDownload"
            else if (usesEmulator) "http://${BuildConfig.FIREBASE_EMULATOR_HOST}:5001/demo-uniflow/us-central1/projectFileDownload"
            else "https://${BuildConfig.FIREBASE_FUNCTIONS_REGION}-${selectedApp.options.projectId}.cloudfunctions.net/projectFileDownload"
        return FirebaseProjectFiles(projectId, uid, firestore, functions, storage, auth, endpoint, selectedApp.applicationContext.cacheDir,
            if (BuildConfig.USE_SUPABASE_PROJECT_BACKEND) "$supabaseBase/projectFileUpload" else null)
    }
    private const val DEMO_PROJECT = "demo-uniflow"
    private const val DEMO_STORAGE_BUCKET = "$DEMO_PROJECT.appspot.com"
    private lateinit var selectedApp: FirebaseApp
    private val storage: FirebaseStorage by lazy {
        FirebaseStorage.getInstance(selectedApp).also { service ->
            if (usesEmulator) service.useEmulator(BuildConfig.FIREBASE_EMULATOR_HOST, 9199)
        }
    }
    lateinit var auth: FirebaseAuth
        private set
    lateinit var firestore: FirebaseFirestore
        private set
    lateinit var functions: FirebaseFunctions
        private set
    lateinit var projectSummaryRepository: ProjectSummaryRepository
        private set
    lateinit var authRepository: AuthRepository
        private set
    lateinit var googleSignIn: GoogleSignInClient
        private set
    lateinit var sessionCoordinator: SessionCoordinator
        private set
    lateinit var courseRepository: CourseRepository
        private set
    lateinit var semesterRepository: SemesterRepository
        private set

    fun initialize(application: Application) {
        check(!::selectedApp.isInitialized) { "FirebaseServices initialized twice" }
        selectedApp = if (usesEmulator) {
            val options = FirebaseOptions.Builder()
                .setProjectId(DEMO_PROJECT)
                .setStorageBucket(DEMO_STORAGE_BUCKET)
                .setApplicationId("1:1234567890:android:0123456789abcdef")
                // Legacy IID, pulled by Functions, validates the key shape even for Emulator calls.
                // Deliberately fake: this is not a usable Cloud credential.
                .setApiKey("AIza" + "0".repeat(35))
                .build()
            FirebaseApp.initializeApp(application, options, "uniflow-emulator")
        } else {
            FirebaseApp.getApps(application).firstOrNull { it.name == FirebaseApp.DEFAULT_APP_NAME }
                ?: requireNotNull(FirebaseApp.initializeApp(application)) { "Missing Firebase Cloud configuration" }
        }
        if (!usesEmulator) check(!selectedApp.options.projectId.orEmpty().startsWith("demo-")) {
            "Cloud mode requires a real Firebase project configuration, not the demo fixture"
        }
        auth = FirebaseAuth.getInstance(selectedApp)
        firestore = FirebaseFirestore.getInstance(selectedApp)
        functions = FirebaseFunctions.getInstance(selectedApp, BuildConfig.FIREBASE_FUNCTIONS_REGION)
        if (usesEmulator) {
            check(selectedApp.options.projectId == DEMO_PROJECT)
            auth.useEmulator(BuildConfig.FIREBASE_EMULATOR_HOST, 9099)
            firestore.useEmulator(BuildConfig.FIREBASE_EMULATOR_HOST, 8080)
            functions.useEmulator(BuildConfig.FIREBASE_EMULATOR_HOST, 5001)
        }
        googleSignIn = GoogleSignInClient(application)
        authRepository = FirebaseAuthRepository(auth)
        sessionCoordinator = SessionCoordinator(
            authRepository,
            CoroutineScope(SupervisorJob() + Dispatchers.Default),
        )
        courseRepository = FirestoreCourseRepository(firestore, authRepository)
        semesterRepository = FirestoreSemesterRepository(firestore, authRepository)
        projectSummaryRepository = FirestoreProjectSummaries(firestore)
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

    fun currentUserAvatarStorageReference(): StorageReference {
        val uid = checkNotNull(authRepository.currentUid()) { "Sign in to update your avatar" }
        require(uid.isNotBlank() && '/' !in uid && '\\' !in uid) { "Invalid user ID" }
        return storage.reference.child("users/$uid/profile/avatar")
    }

    val projectId: String get() = selectedApp.options.projectId ?: error("Missing Firebase project ID")
    val usesEmulator: Boolean get() = BuildConfig.USE_FIREBASE_EMULATORS
}
