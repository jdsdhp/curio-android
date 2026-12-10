plugins {
    alias(libs.plugins.curio.android.library)
    alias(libs.plugins.curio.android.compose)
    alias(libs.plugins.curio.koin)
    alias(libs.plugins.roborazzi)
}

android {
    namespace = "com.jdsdhp.curio.feature.catalog"

    buildTypes {
        debug {
            // Lets previews and screenshot tests resolve the en-XA and ar-XB pseudolocales.
            isPseudoLocalesEnabled = true
        }
    }

    testOptions {
        unitTests {
            // Robolectric needs the merged resources (strings, fonts) to render screens.
            isIncludeAndroidResources = true
        }
    }
}

// Screen screenshot goldens are committed next to the tests that produce them.
roborazzi {
    outputDir.set(file("src/testDebug/screenshots"))
}

// Presentation layer: depends on the domain and the design system only, never on :core:data.
dependencies {
    implementation(projects.core.designsystem)
    implementation(projects.core.domain)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.koin.compose.viewmodel)

    // Previews serve stand-in images through Coil's preview handler.
    debugImplementation(libs.coil.compose)
    debugImplementation(libs.compose.ui.test.manifest)

    testImplementation(testFixtures(projects.core.domain))
    testImplementation(libs.compose.ui.test.junit4)
    testImplementation(libs.koin.test)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.robolectric)
    testImplementation(libs.roborazzi)
    testImplementation(libs.roborazzi.accessibility.check)
    testImplementation(libs.roborazzi.compose)
    testImplementation(libs.roborazzi.junit.rule)
    testImplementation(libs.turbine)
}

tasks.withType<Test>().configureEach {
    // Screenshot tests start a Robolectric sandbox per case; spread them over half the cores.
    maxParallelForks = (Runtime.getRuntime().availableProcessors() / 2).coerceIn(1, 4)
}
