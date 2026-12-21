import com.google.gms.googleservices.GoogleServicesTask
import groovy.json.JsonSlurper
import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.compose.compiler)
    alias(libs.plugins.google.services) apply false
}

val firebaseEmulatorHost = providers.gradleProperty("firebaseEmulatorHost").getOrElse("10.0.2.2")
require(firebaseEmulatorHost in setOf("10.0.2.2", "127.0.0.1")) { "Use 10.0.2.2 (AVD) or 127.0.0.1 (USB phone)" }
val firebaseEnvironment = providers.gradleProperty("firebaseEnvironment").getOrElse("emulator")
require(firebaseEnvironment in setOf("emulator", "cloud")) { "firebaseEnvironment must be emulator or cloud" }
val separateLocalApp = providers.gradleProperty("separateLocalApp").orNull == "true"
require(!separateLocalApp || firebaseEnvironment == "emulator") { "The separate local app requires Firebase emulators" }
// The separate debug app initializes Firebase with explicit demo options.
if (!separateLocalApp) apply(plugin = "com.google.gms.google-services")
val supabaseProperties = Properties().apply {
    val file = rootProject.file("supabase.properties")
    if (file.isFile) file.inputStream().use { load(it) }
}
val projectBackend = providers.gradleProperty("projectBackend").orNull
    ?: supabaseProperties.getProperty("projectBackend", "firebase")
require(projectBackend in setOf("firebase", "supabase")) { "projectBackend must be firebase or supabase" }
val supabaseUrl = (providers.gradleProperty("supabaseUrl").orNull
    ?: supabaseProperties.getProperty("supabaseUrl", "")).trimEnd('/')
if (projectBackend == "supabase") {
    require(firebaseEnvironment == "cloud") { "Supabase uses Firebase Cloud Google login. Set -PfirebaseEnvironment=cloud" }
    require(supabaseUrl.matches(Regex("https://[a-z0-9-]+\\.supabase\\.co"))) { "Set your public supabaseUrl in android/supabase.properties" }
}
val firebaseFunctionsRegion = providers.gradleProperty("firebaseFunctionsRegion").getOrElse("us-central1")
require(firebaseFunctionsRegion.matches(Regex("[a-z]+(?:-[a-z]+)+[0-9]+"))) { "Invalid Firebase Functions region" }
val cloudServicesFile = layout.projectDirectory.file("google-services.json").asFile
if (firebaseEnvironment == "cloud") {
    require(cloudServicesFile.isFile) { "Cloud debug requires android/app/google-services.json from your Firebase project" }
}
val cloudMockPassword = if (providers.gradleProperty("enableCloudMockAccounts").orNull == "true") {
    require(firebaseEnvironment == "cloud" && projectBackend == "supabase" &&
        supabaseUrl == "https://qgliufjgjwnldktxftst.supabase.co") {
        "Cloud mock accounts require the TV3 Firebase and Supabase sandbox"
    }
    val firebaseConfig = JsonSlurper().parse(cloudServicesFile) as Map<*, *>
    val projectInfo = firebaseConfig["project_info"] as? Map<*, *>
    require(projectInfo?.get("project_id") == "uniflow-test-c5cb2") {
        "Cloud mock accounts require the TV3 Firebase sandbox"
    }
    val passwordFile = File(System.getProperty("user.home"), ".config/uniflow/p1-cloud-mock-password")
    require(passwordFile.isFile) { "Seed the hosted P1 mock team before enabling cloud mock accounts" }
    passwordFile.readText().trim().also { password ->
        require(password.matches(Regex("[A-Fa-f0-9]{48}"))) { "Invalid P1 mock account password file" }
    }
} else ""

android {
    namespace = "vn.hcmus.uniflow"
    buildFeatures {
        compose = true
        buildConfig = true
    }

    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "vn.hcmus.uniflow"
        minSdk = 24
        // Standardized on Android 16 (API 36) per D-111; compileSdk remains 37 for AndroidX/CI compatibility.
        targetSdk = 36
        versionCode = 1
        versionName = "1.0"
        manifestPlaceholders["appLabel"] = "@string/app_name"
        buildConfigField("String", "FIREBASE_EMULATOR_HOST", "\"$firebaseEmulatorHost\"")
        buildConfigField("String", "FIREBASE_FUNCTIONS_REGION", "\"$firebaseFunctionsRegion\"")
        buildConfigField("boolean", "USE_SUPABASE_PROJECT_BACKEND", (projectBackend == "supabase").toString())
        buildConfigField("String", "SUPABASE_URL", "\"${if (projectBackend == "supabase") supabaseUrl else ""}\"")
        buildConfigField("boolean", "ENABLE_LIVEKIT_MEETINGS", (projectBackend == "supabase" && providers.gradleProperty("enableLiveKitMeetings").orNull == "true").toString())
        buildConfigField("boolean", "ENABLE_GITHUB_AUTH", (providers.gradleProperty("enableGithubAuth").orNull == "true").toString())
        buildConfigField("boolean", "USE_FIREBASE_EMULATORS", "false")
        buildConfigField("String", "CLOUD_MOCK_PASSWORD", "\"\"")

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        debug {
            if (separateLocalApp) {
                applicationIdSuffix = ".local"
                manifestPlaceholders["appLabel"] = "UniFlow Local"
            }
            buildConfigField("boolean", "USE_FIREBASE_EMULATORS", (firebaseEnvironment == "emulator").toString())
            buildConfigField("String", "CLOUD_MOCK_PASSWORD", "\"$cloudMockPassword\"")
        }
        release {
            optimization {
                enable = false
            }
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
}

// Configure after the Google Services plugin's variant callback has assigned its source-set files.
// An ignored CI/local demo fixture must never override an explicit cloud build.
androidComponents.onVariants(androidComponents.selector().withBuildType("debug")) { variant ->
    if (firebaseEnvironment == "cloud") {
        val variantName = variant.name.replaceFirstChar { it.uppercaseChar() }
        tasks.named<GoogleServicesTask>("process${variantName}GoogleServices") {
            googleServicesJsonFiles.set(listOf(cloudServicesFile))
        }
    }
}

dependencies {
    implementation("io.livekit:livekit-android-compose-components:2.4.2")
    implementation("androidx.work:work-runtime:2.11.2")
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.androidx.lifecycle.viewmodel.ktx)
    implementation(libs.androidx.appcompat)
    implementation(libs.androidx.core.ktx)
    implementation(libs.material)
    implementation(platform(libs.firebase.bom))
    implementation(libs.firebase.auth)
    implementation(libs.firebase.firestore)
    implementation(libs.firebase.functions)
    implementation(libs.androidx.credentials)
    implementation(libs.androidx.credentials.play.services.auth)
    implementation(libs.google.identity)
    implementation(libs.androidx.datastore.preferences)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.firebase.storage)
    testImplementation(libs.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
}
