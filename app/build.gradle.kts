plugins {
    alias(libs.plugins.curio.android.application)
    alias(libs.plugins.curio.android.compose)
    alias(libs.plugins.curio.koin)
    alias(libs.plugins.kotlin.serialization)
}

android {
    namespace = "com.jdsdhp.curio"

    defaultConfig {
        applicationId = "com.jdsdhp.curio"
        versionCode = 1
        versionName = "0.1.0"
    }

    testOptions {
        unitTests {
            // Robolectric needs the merged resources (strings, fonts) to run the app's screens.
            isIncludeAndroidResources = true
        }
    }

    buildFeatures {
        // BuildConfig.DEBUG sets the Koin log level.
        buildConfig = true
    }
}

// The app module is the composition root: the only module that sees :core:data.
dependencies {
    implementation(projects.core.data)
    implementation(projects.core.designsystem)
    implementation(projects.core.domain)
    implementation(projects.feature.catalog)

    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.viewmodel.navigation3)
    implementation(libs.androidx.navigation3.runtime)
    implementation(libs.androidx.navigation3.ui)
    implementation(libs.koin.android)

    // Images: Coil over the same HTTP stack as the API (Ktor with the CIO engine).
    implementation(libs.coil.compose)
    implementation(libs.coil.network.ktor3)
    implementation(libs.ktor.client.cio)
    implementation(libs.ktor.client.core)

    testImplementation(testFixtures(projects.core.domain))
    testImplementation(libs.compose.ui.test.junit4)
    testImplementation(libs.koin.test)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.ktor.client.mock)
    testImplementation(libs.robolectric)
    // Types named in AppModuleTest's Koin graph verification.
    testImplementation(libs.ktor.client.core)
}
