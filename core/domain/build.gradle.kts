plugins {
    alias(libs.plugins.curio.jvm.library)
    // Shared fakes for the layers that depend on the domain (consumed with testFixtures(...)).
    `java-test-fixtures`
}

dependencies {
    // The fake repository suspends calls on a CompletableDeferred; its public API exposes no coroutine types.
    testFixturesImplementation(libs.kotlinx.coroutines.core)

    testImplementation(libs.kotlinx.coroutines.test)
}

kover {
    reports {
        filters {
            excludes {
                // Test fixtures are test code; measure production classes only.
                packages("com.jdsdhp.curio.core.domain.testing")
            }
        }
        verify {
            rule("Line coverage") {
                minBound(80)
            }
        }
    }
}
