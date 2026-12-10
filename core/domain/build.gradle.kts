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
        verify {
            rule("Line coverage") {
                // Target: 80% line coverage once this layer has real code. The bound starts at
                // 0 because the module is still empty; raise it with the first production code.
                minBound(0)
            }
        }
    }
}
