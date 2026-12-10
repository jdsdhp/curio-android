package com.jdsdhp.curio.feature.catalog.detail

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onRoot
import com.github.takahirom.roborazzi.captureRoboImage
import com.jdsdhp.curio.feature.catalog.preview.DetailContentPreview
import com.jdsdhp.curio.feature.catalog.preview.DetailErrorPreview
import com.jdsdhp.curio.feature.catalog.preview.DetailLoadingPreview
import com.jdsdhp.curio.feature.catalog.preview.DetailNotFoundPreview
import com.jdsdhp.curio.feature.catalog.preview.DetailSparseContentPreview
import com.jdsdhp.curio.feature.catalog.testing.DEVICE_QUALIFIERS
import com.jdsdhp.curio.feature.catalog.testing.PreviewConfig
import com.jdsdhp.curio.feature.catalog.testing.PreviewConfigRule
import com.jdsdhp.curio.feature.catalog.testing.SCREENSHOT_DIR
import com.jdsdhp.curio.feature.catalog.testing.ScreenState
import com.jdsdhp.curio.feature.catalog.testing.ScreenshotHost
import com.jdsdhp.curio.feature.catalog.testing.ScreenshotOptions
import kotlin.test.Test
import org.junit.Rule
import org.junit.rules.RuleChain
import org.junit.runner.RunWith
import org.robolectric.ParameterizedRobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Renders every state of the detail screen in every preview configuration and compares it with
 * the committed golden. Record with `./gradlew :feature:catalog:recordRoborazziDebug`, verify
 * with `./gradlew :feature:catalog:verifyRoborazziDebug`.
 */
@RunWith(ParameterizedRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = DEVICE_QUALIFIERS)
class DetailScreenScreenshotTest(private val state: ScreenState, config: PreviewConfig) {
    private val composeRule = createAndroidComposeRule<ComponentActivity>()

    @get:Rule
    val rules: RuleChain = RuleChain.outerRule(PreviewConfigRule(config)).around(composeRule)

    private val fileName = "${state.name}_${config.name}.png"

    @Test
    fun screenshot() {
        composeRule.setContent { ScreenshotHost(state.content) }
        composeRule.onRoot().captureRoboImage(
            filePath = "$SCREENSHOT_DIR/$fileName",
            roborazziOptions = ScreenshotOptions,
        )
    }

    companion object {
        private val states = listOf(
            ScreenState("Detail_Loading") { DetailLoadingPreview() },
            ScreenState("Detail_Content") { DetailContentPreview() },
            ScreenState("Detail_SparseContent") { DetailSparseContentPreview() },
            ScreenState("Detail_NotFound") { DetailNotFoundPreview() },
            ScreenState("Detail_Error") { DetailErrorPreview() },
        )

        @JvmStatic
        @ParameterizedRobolectricTestRunner.Parameters(name = "{0}_{1}")
        fun parameters(): List<Array<Any>> = states.flatMap { state ->
            PreviewConfig.entries.map { config -> arrayOf(state, config) }
        }
    }
}
