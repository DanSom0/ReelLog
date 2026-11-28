// Build file for the ReelLog app module.
// Applies the Android, Compose, serialization, KSP and Room plugins, sets the SDK levels,
// exposes the TMDB API key through BuildConfig, and lists the app's dependencies
// (all versions come from gradle/libs.versions.toml).
// P13: generateLocaleConfig turns on Android 13's per-app language setting (English / Gaeilge).
// Reference: GenAI see prompt (P1, P13) in report
import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)       // Compose compiler
    alias(libs.plugins.kotlin.serialization) // @Serializable for nav routes + TMDB JSON
    alias(libs.plugins.ksp)                  // runs Room's code generator
    alias(libs.plugins.room)                 // Room schema export settings
}

// Read the TMDB key from local.properties (git-ignored, so the key never reaches GitHub).
// If the file or key is missing, the key is an empty string and the app still builds;
// TMDB search will then fail and the form falls back to manual entry.
val localProperties = Properties().apply {
    val file = rootProject.file("local.properties")
    if (file.exists()) file.inputStream().use { load(it) }
}
val tmdbApiKey: String = localProperties.getProperty("TMDB_API_KEY", "")

android {
    namespace = "com.example.reellog"
    compileSdk {
        version = release(37) {
        }
    }

    defaultConfig {
        applicationId = "com.example.reellog"
        minSdk = 33
        targetSdk = 36
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        // Generates BuildConfig.TMDB_API_KEY at build time.
        buildConfigField("String", "TMDB_API_KEY", "\"$tmdbApiKey\"")
    }

    buildTypes {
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
    buildFeatures {
        compose = true
        buildConfig = true // needed for BuildConfig.TMDB_API_KEY (off by default)
    }

    // Per-app language (P13): AGP lists the languages the app has (values = English from
    // res/resources.properties, values-ga = Irish) in a generated locale_config.xml and adds
    // android:localeConfig to the manifest. Android then shows Settings > Apps > ReelLog > Language,
    // so ReelLog can be in Irish while the rest of the phone stays in English. A new values-xx
    // folder is picked up automatically.
    androidResources {
        generateLocaleConfig = true
    }
}

// Room writes a JSON copy of the database schema here on each build, so schema changes
// are visible in version control and future migrations can be tested.
room {
    schemaDirectory("$projectDir/schemas")
}

dependencies {
    // Compose UI (BOM keeps all Compose versions in step)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.core.ktx)

    // Lifecycle + ViewModel for Compose
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)

    // Navigation (type-safe routes)
    implementation(libs.androidx.navigation.compose)

    // Room database; room-compiler generates the DAO implementations via KSP
    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)

    // JSON serialization
    implementation(libs.kotlinx.serialization.json)

    // Networking: Retrofit with a kotlinx.serialization converter, on OkHttp
    implementation(libs.retrofit)
    implementation(libs.retrofit.converter.kotlinx.serialization)
    implementation(libs.okhttp)

    // Coil 3 poster loading (memory + disk cache), using OkHttp for downloads
    implementation(libs.coil.compose)
    implementation(libs.coil.network.okhttp)

    testImplementation(libs.junit)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
    debugImplementation(libs.androidx.compose.ui.tooling)
}
