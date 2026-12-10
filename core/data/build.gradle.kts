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
    implementation(libs.ktor.serialization.kotlinx.json)

    testImplementation(testFixtures(projects.core.domain))
    testImplementation(libs.koin.test)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.ktor.client.mock)
    testImplementation(libs.robolectric)
}

kover {
    reports {
        verify {
            rule("Line coverage") {
                minBound(80)
            }
        }
    }
}
