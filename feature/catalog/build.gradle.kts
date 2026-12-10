plugins {
    alias(libs.plugins.curio.android.library)
    alias(libs.plugins.curio.android.compose)
    alias(libs.plugins.curio.koin)
}

android {
    namespace = "com.jdsdhp.curio.feature.catalog"
}

// Presentation layer: depends on the domain and the design system only, never on :core:data.
dependencies {
    implementation(projects.core.designsystem)
    implementation(projects.core.domain)
    implementation(libs.koin.compose.viewmodel)

    testImplementation(testFixtures(projects.core.domain))
    testImplementation(libs.koin.test)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.turbine)
}
