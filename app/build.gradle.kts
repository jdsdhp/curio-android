plugins {
    alias(libs.plugins.curio.android.application)
    alias(libs.plugins.curio.android.compose)
    alias(libs.plugins.curio.koin)
}

android {
    namespace = "com.jdsdhp.curio"

    defaultConfig {
        applicationId = "com.jdsdhp.curio"
        versionCode = 1
        versionName = "0.1.0"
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
    implementation(libs.compose.material3)
    implementation(libs.koin.android)

    testImplementation(libs.koin.test)
    // Types named in AppModuleTest's Koin graph verification.
    testImplementation(libs.ktor.client.core)
}
