plugins {
    alias(libs.plugins.curio.android.library)
    alias(libs.plugins.curio.koin)
}

android {
    namespace = "com.jdsdhp.curio.core.data"
}

dependencies {
    implementation(projects.core.domain)

    testImplementation(testFixtures(projects.core.domain))
}

kover {
    reports {
        verify {
            rule("Line coverage") {
                // Target: 80% line coverage once this layer has real code. The bound starts at
                // 0 because the module is still empty; raise it with the first production code.
                minBound(0)
            }
        }
    }
}
