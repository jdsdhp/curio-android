package com.jdsdhp.curio.core.designsystem

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import com.github.takahirom.roborazzi.captureRoboImage
import kotlin.test.Test
import org.junit.Rule
import org.junit.rules.RuleChain
import org.junit.runner.RunWith
import org.robolectric.ParameterizedRobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Renders every component state in every preview configuration on the JVM and compares it with
 * the committed golden. Record with `./gradlew :core:designsystem:recordRoborazziDebug`, verify
 * with `./gradlew :core:designsystem:verifyRoborazziDebug`.
 */
@RunWith(ParameterizedRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = DEVICE_QUALIFIERS)
class ComponentScreenshotTest(private val state: ComponentState, config: PreviewConfig) {
    private val composeRule = createAndroidComposeRule<ComponentActivity>()

    @get:Rule
    val rules: RuleChain = RuleChain.outerRule(PreviewConfigRule(config)).around(composeRule)

    private val fileName = "${state.name}_${config.name}.png"

    @Test
    fun screenshot() {
        composeRule.setContent { ScreenshotHost(state.content) }
        composeRule
            .onNodeWithTag(CAPTURE_TAG)
            .captureRoboImage(filePath = "$SCREENSHOT_DIR/$fileName", roborazziOptions = ScreenshotOptions)
    }

    companion object {
        @JvmStatic
        @ParameterizedRobolectricTestRunner.Parameters(name = "{0}_{1}")
        fun parameters(): List<Array<Any>> = ComponentStates.flatMap { state ->
            PreviewConfig.entries.map { config -> arrayOf(state, config) }
        }
    }
}
