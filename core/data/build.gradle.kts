plugins {
    alias(libs.plugins.curio.android.library)
    alias(libs.plugins.curio.koin)
    alias(libs.plugins.kotlin.serialization)
}

android {
    namespace = "com.jdsdhp.curio.core.data"
}

dependencies {
    implementation(projects.core.domain)

    implementation(libs.ktor.client.cio)
    implementation(libs.ktor.client.content.negotiation)
    implementation(libs.ktor.client.core)
    implementation(libs.ktor.client.logging)
    implementation(libs.ktor.serialization.kotlinx.json)

    testImplementation(testFixtures(projects.core.domain))
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.ktor.client.mock)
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
