package com.jdsdhp.curio.feature.catalog.search

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onRoot
import com.github.takahirom.roborazzi.captureRoboImage
import com.jdsdhp.curio.feature.catalog.preview.SearchEmptyPreview
import com.jdsdhp.curio.feature.catalog.preview.SearchIdlePreview
import com.jdsdhp.curio.feature.catalog.preview.SearchLoadingMorePreview
import com.jdsdhp.curio.feature.catalog.preview.SearchLoadingPreview
import com.jdsdhp.curio.feature.catalog.preview.SearchNextPageErrorPreview
import com.jdsdhp.curio.feature.catalog.preview.SearchOfflinePreview
import com.jdsdhp.curio.feature.catalog.preview.SearchResultsPreview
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
 * Renders every state of the search screen in every preview configuration and compares it with
 * the committed golden. Record with `./gradlew :feature:catalog:recordRoborazziDebug`, verify
 * with `./gradlew :feature:catalog:verifyRoborazziDebug`.
 */
@RunWith(ParameterizedRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = DEVICE_QUALIFIERS)
class SearchScreenScreenshotTest(private val state: ScreenState, config: PreviewConfig) {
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
            ScreenState("Search_Idle") { SearchIdlePreview() },
            ScreenState("Search_Loading") { SearchLoadingPreview() },
            ScreenState("Search_Results") { SearchResultsPreview() },
            ScreenState("Search_LoadingMore") { SearchLoadingMorePreview() },
            ScreenState("Search_NextPageError") { SearchNextPageErrorPreview() },
            ScreenState("Search_Empty") { SearchEmptyPreview() },
            ScreenState("Search_Offline") { SearchOfflinePreview() },
        )

        @JvmStatic
        @ParameterizedRobolectricTestRunner.Parameters(name = "{0}_{1}")
        fun parameters(): List<Array<Any>> = states.flatMap { state ->
            PreviewConfig.entries.map { config -> arrayOf(state, config) }
        }
    }
}
