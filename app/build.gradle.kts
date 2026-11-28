import java.util.Properties

plugins {
    alias(libs.plugins.androidApplication)
    alias(libs.plugins.jetbrainsKotlinAndroid)
    alias(libs.plugins.kotlinCompose)
    alias(libs.plugins.google.dagger.hilt.android)
    alias(libs.plugins.ksp)
}

val localProperties = Properties()
val localPropertiesFile = project.rootProject.file("local.properties")
if (localPropertiesFile.exists()) {
    localPropertiesFile.inputStream().use { localProperties.load(it) }
}

android {
    compileSdk = 37
    namespace = "info.firozansari.movieapp"

    defaultConfig {
        applicationId = "info.firozansari.movieapp"
        targetSdk = 37
        minSdk = 26

        versionCode = 2
        versionName = "1.1"
        buildConfigField(
            "String",
            "TMDB_API_KEY",
            "\"${localProperties.getProperty("tmdb_api_key") ?: ""}\""
        )

        testInstrumentationRunner = libs.versions.androidTestInstrumentation.get()
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_21
        targetCompatibility = JavaVersion.VERSION_21
    }

    kotlinOptions {
        jvmTarget = "21"
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    testOptions {
        unitTests {
            isReturnDefaultValues = true
        }
    }

    lint {
        abortOnError = false
        xmlReport = true
        htmlReport = true
        checkReleaseBuilds = false
        ignoreWarnings = true
        lintConfig = file("lint.xml")
    }
}

dependencies {
    implementation(fileTree(mapOf("dir" to "libs", "include" to listOf("*.jar"))))
    implementation(libs.androidx.core.ktx)

    // Jetpack Compose
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons.extended)
    debugImplementation(libs.androidx.compose.ui.tooling)

    // Compose Navigation & Hilt Integration
    implementation(libs.androidx.navigation.compose)
    implementation(libs.androidx.hilt.navigation.compose)

    // Lifecycle components
    implementation(libs.androidx.lifecycle)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.lifecycle)

    // Room components
    implementation(libs.roomRuntime)
    ksp(libs.roomCompiler)
    implementation(libs.roomKotlinExt)

    // Networking
    implementation(libs.retrofit)
    implementation(libs.retrofit.coroutines.adapter)
    implementation(libs.httpLog)
    implementation(libs.retrofit.converter.gson)
    implementation(libs.google.code.gson)

    implementation(libs.retrofit.moshi)
    api(libs.moshi)
    ksp(libs.moshiCodeGen)

    // Coroutines
    implementation(libs.coroutines.core)
    implementation(libs.coroutines.android)

    // Hilt
    implementation(libs.hilt.android)
    ksp(libs.hilt.android.compiler)
    androidTestImplementation(libs.google.dagger.hilt.android.testing)
    kspAndroidTest(libs.hilt.android.compiler)
    testImplementation(libs.google.dagger.hilt.android.testing)
    kspTest(libs.hilt.android.compiler)

    // Coil for Compose image loading
    implementation(libs.coil)
    implementation(libs.coil.compose)

    // Jetpack Paging 3 + Compose
    implementation(libs.androidx.paging.runtime.ktx)
    implementation(libs.androidx.paging.compose)

    // Jetpack DataStore
    implementation(libs.androidx.datastore.preferences)

    // Android Youtube Player
    implementation(libs.pierfrancescosoffritti.androidyoutubeplayer.core)

    // Chrome Custom Tab
    implementation(libs.androidx.browser)

    // Debugging
    implementation(libs.jakewharton.timber)
    implementation(libs.facebook.stetho)
    implementation(libs.facebook.stetho.okhttp3)

    testImplementation(libs.junit)
    testImplementation(libs.google.truth)
    testImplementation(libs.androidx.core.testing)
    testImplementation(libs.mockitoCore)
    testImplementation(libs.mockitoKotlin)
    testImplementation(libs.kotlinxCoroutinesTest)
    testImplementation(libs.robolectric)
    testImplementation(libs.mockwebserver)

    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.test.rules)
    androidTestImplementation(libs.google.truth)
}
