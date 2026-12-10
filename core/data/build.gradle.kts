plugins {
    alias(libs.plugins.curio.android.library)
}

android {
    namespace = "com.jdsdhp.curio.core.data"
}

dependencies {
    implementation(projects.core.domain)

    testImplementation(testFixtures(projects.core.domain))
}
