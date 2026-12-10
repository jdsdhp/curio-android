package com.jdsdhp.curio.buildlogic

import kotlinx.kover.gradle.plugin.dsl.KoverProjectExtension
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure

/**
 * Name of the Kover variant every module contributes to. The root project declares a variant
 * with the same name, which merges them into one report (`koverHtmlReportCoverage`,
 * `koverXmlReportCoverage`) and one verification task (`koverVerifyCoverage`).
 */
internal const val COVERAGE_VARIANT = "coverage"

/**
 * Applies Kover and measures only [measuredVariant] ("debug" for Android, "jvm" for Kotlin/JVM),
 * so release classes, which no unit test runs against, do not dilute the numbers.
 */
internal fun Project.applyKover(measuredVariant: String) {
    pluginManager.apply(libs.pluginId("kover"))
    extensions.configure<KoverProjectExtension> {
        currentProject {
            createVariant(COVERAGE_VARIANT) {
                add(measuredVariant)
            }
        }
    }
}
