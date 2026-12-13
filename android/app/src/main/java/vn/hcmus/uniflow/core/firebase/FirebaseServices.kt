package vn.hcmus.uniflow.core.firebase

import android.app.Application
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import vn.hcmus.uniflow.BuildConfig
import vn.hcmus.uniflow.core.auth.AuthRepository
import vn.hcmus.uniflow.core.auth.FirebaseAuthRepository
import vn.hcmus.uniflow.core.model.CourseRepository
import vn.hcmus.uniflow.core.model.SemesterRepository

/** Shared dependency provider. Debug is always a demo project on local emulators; release uses the configured cloud app. */
object FirebaseServices {
    private const val DEMO_PROJECT = "demo-uniflow"
    private const val ANDROID_EMULATOR_HOST = "10.0.2.2"
    private lateinit var selectedApp: FirebaseApp
    lateinit var auth: FirebaseAuth
        private set
    lateinit var firestore: FirebaseFirestore
        private set
    lateinit var authRepository: AuthRepository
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
        courseRepository = FirestoreCourseRepository(firestore)
        semesterRepository = FirestoreSemesterRepository(firestore)
    }

    val projectId: String get() = selectedApp.options.projectId ?: error("Missing Firebase project ID")
    val usesEmulator: Boolean get() = BuildConfig.DEBUG
}
