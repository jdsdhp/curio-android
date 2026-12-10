plugins {
    alias(libs.plugins.curio.android.library)
    alias(libs.plugins.curio.android.compose)
}

android {
    namespace = "com.jdsdhp.curio.feature.catalog"
}

// Presentation layer: depends on the domain and the design system only, never on :core:data.
dependencies {
    implementation(projects.core.designsystem)
    implementation(projects.core.domain)

    testImplementation(testFixtures(projects.core.domain))
}
