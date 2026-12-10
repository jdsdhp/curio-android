plugins {
    alias(libs.plugins.curio.android.library)
    alias(libs.plugins.curio.android.compose)
    alias(libs.plugins.roborazzi)
}

android {
    namespace = "com.jdsdhp.curio.core.designsystem"

    buildTypes {
        debug {
            // Lets previews and screenshot tests resolve the en-XA and ar-XB pseudolocales.
            isPseudoLocalesEnabled = true
        }
    }

    testOptions {
        unitTests {
            // Robolectric needs the merged resources (strings, fonts) to render components.
            isIncludeAndroidResources = true
        }
    }
}

// Screenshot goldens are committed next to the tests that produce them.
roborazzi {
    outputDir.set(file("src/testDebug/screenshots"))
}

dependencies {
    api(libs.compose.foundation)
    api(libs.compose.material3)
    api(libs.compose.ui)

    implementation(libs.coil.compose)
    // Lets RemoteImage load http(s) URLs out of the box through Coil's singleton image loader.
    runtimeOnly(libs.coil.network.okhttp)

    debugImplementation(libs.compose.ui.test.manifest)

    testImplementation(libs.compose.ui.test.junit4)
    testImplementation(libs.robolectric)
    testImplementation(libs.roborazzi)
    testImplementation(libs.roborazzi.accessibility.check)
    testImplementation(libs.roborazzi.compose)
    testImplementation(libs.roborazzi.junit.rule)
}

tasks.withType<Test>().configureEach {
    // Screenshot tests start a Robolectric sandbox per case; spread them over half the cores.
    maxParallelForks = (Runtime.getRuntime().availableProcessors() / 2).coerceIn(1, 4)
}
