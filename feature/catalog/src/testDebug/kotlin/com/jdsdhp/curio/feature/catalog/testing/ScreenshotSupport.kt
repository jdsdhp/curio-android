package com.jdsdhp.curio.feature.catalog.testing

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalInspectionMode
import com.github.takahirom.roborazzi.RoborazziOptions
import org.junit.rules.TestRule
import org.junit.runner.Description
import org.junit.runners.model.Statement
import org.robolectric.RuntimeEnvironment

/*
 * Screen-level counterpart of the design system's screenshot support (which is test code of that
 * module and cannot be shared): the same window, configurations and tolerance.
 */

/** A phone-sized window at 2x density, so goldens are sharp but small. */
internal const val DEVICE_QUALIFIERS = "w360dp-h800dp-xhdpi"

/** Where goldens are recorded and verified, relative to the module directory. */
internal const val SCREENSHOT_DIR = "src/testDebug/screenshots"

/** The CurioPreviews configurations; [qualifiers] are added to [DEVICE_QUALIFIERS]. */
enum class PreviewConfig(val qualifiers: String?, val fontScale: Float = 1f) {
    Light(qualifiers = null),
    Dark(qualifiers = "+night"),
    FontScale200(qualifiers = null, fontScale = 2f),
    RtlArXB(qualifiers = "+ar-rXB"),
    PseudoEnXA(qualifiers = "+en-rXA"),
}

/** One screen state, rendered by its preview function. */
class ScreenState(val name: String, val content: @Composable () -> Unit) {
    override fun toString() = name
}

/**
 * A golden fails when more than 1% of its pixels differ. A getter: RoborazziOptions may only be
 * built inside the Robolectric sandbox, and this file is also loaded outside it.
 */
internal val ScreenshotOptions: RoborazziOptions
    get() = RoborazziOptions(compareOptions = RoborazziOptions.CompareOptions(changeThreshold = 0.01f))

/** Applies a [PreviewConfig] before the activity under test starts. */
class PreviewConfigRule(private val config: PreviewConfig) : TestRule {
    override fun apply(base: Statement, description: Description) = object : Statement() {
        override fun evaluate() {
            config.qualifiers?.let(RuntimeEnvironment::setQualifiers)
            RuntimeEnvironment.setFontScale(config.fontScale)
            base.evaluate()
        }
    }
}

/** Hosts a preview the way Android Studio does: in inspection mode, so images come from the preview handler. */
@Composable
internal fun ScreenshotHost(content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalInspectionMode provides true, content = content)
}
