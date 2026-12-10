// Plugins are declared here once, without being applied, so every module shares a single
// classloader and plugin version. Declaring the Kotlin plugins also aligns the Kotlin Gradle
// plugin used by AGP's built-in Kotlin support with the version from the catalog.
plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.android.library) apply false
    alias(libs.plugins.hilt) apply false
    alias(libs.plugins.kotlin.compose) apply false
    alias(libs.plugins.kotlin.jvm) apply false
    alias(libs.plugins.kotlin.serialization) apply false
    alias(libs.plugins.ksp) apply false
    alias(libs.plugins.roborazzi) apply false
    alias(libs.plugins.kover)
    alias(libs.plugins.spotless)
}

spotless {
    val ktlintVersion = libs.versions.ktlint.get()
    kotlin {
        target("**/*.kt")
        targetExclude("**/build/**", "**/.gradle/**")
        ktlint(ktlintVersion)
    }
    kotlinGradle {
        target("**/*.kts")
        targetExclude("**/build/**", "**/.gradle/**")
        ktlint(ktlintVersion)
    }
}

// Coverage of every module, aggregated into a single report at the root.
dependencies {
    kover(projects.app)
    kover(projects.core.data)
    kover(projects.core.designsystem)
    kover(projects.core.domain)
    kover(projects.feature.catalog)
}

kover {
    // Merges the "coverage" variant of every module listed above (see build-logic Kover.kt).
    currentProject {
        createVariant("coverage") {}
    }
    reports {
        filters {
            excludes {
                // Generated code: Hilt components and factories, Compose singletons, Android build config.
                classes(
                    "*_Factory",
                    "*_Factory\$*",
                    "*_HiltModules*",
                    "*_MembersInjector",
                    "*Hilt_*",
                    "hilt_aggregated_deps.*",
                    "dagger.hilt.internal.aggregatedroot.codegen.*",
                    "*.ComposableSingletons*",
                    "*.BuildConfig",
                )
                annotatedBy("androidx.compose.ui.tooling.preview.Preview")
            }
        }
    }
}
