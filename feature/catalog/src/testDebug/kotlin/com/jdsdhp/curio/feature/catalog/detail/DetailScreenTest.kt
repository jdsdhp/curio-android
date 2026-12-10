package com.jdsdhp.curio.feature.catalog.detail

import androidx.activity.ComponentActivity
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.UriHandler
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isHeading
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.RoborazziATFAccessibilityCheckOptions
import com.github.takahirom.roborazzi.RoborazziATFAccessibilityChecker
import com.github.takahirom.roborazzi.checkRoboAccessibility
import com.google.android.apps.common.testing.accessibility.framework.AccessibilityCheckPreset
import com.jdsdhp.curio.core.domain.model.ArtObjectDetail
import com.jdsdhp.curio.core.domain.model.DomainError
import com.jdsdhp.curio.feature.catalog.preview.CatalogPreviewTheme
import com.jdsdhp.curio.feature.catalog.preview.PreviewObjects
import com.jdsdhp.curio.feature.catalog.testing.DEVICE_QUALIFIERS
import com.jdsdhp.curio.feature.catalog.testing.ScreenshotHost
import kotlin.test.Test
import kotlin.test.assertEquals
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Every state of the detail screen, asserted through its semantics: what a screen reader gets. */
@OptIn(ExperimentalRoborazziApi::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = DEVICE_QUALIFIERS)
class DetailScreenTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private val events = mutableListOf<String>()

    private val recordingUriHandler = object : UriHandler {
        override fun openUri(uri: String) {
            events += "open:$uri"
        }
    }

    private fun show(uiState: DetailUiState) {
        composeRule.setContent {
            ScreenshotHost {
                CatalogPreviewTheme {
                    CompositionLocalProvider(LocalUriHandler provides recordingUriHandler) {
                        DetailScreen(uiState = uiState, onBack = { events += "back" }, onRetry = { events += "retry" })
                    }
                }
            }
        }
    }

    private fun showContent(detail: ArtObjectDetail = PreviewObjects.dragonRobe) = show(DetailUiState.Content(detail))

    private val politeLiveRegion = SemanticsMatcher.expectValue(SemanticsProperties.LiveRegion, LiveRegionMode.Polite)

    private fun row(label: String, value: String) = composeRule.onNode(hasText(label) and hasText(value))

    @Test
    fun `loading is a polite progress announcement`() {
        show(DetailUiState.Loading)

        composeRule
            .onNode(hasContentDescription("Loading object"))
            .assert(politeLiveRegion)
            .assert(SemanticsMatcher.keyIsDefined(SemanticsProperties.ProgressBarRangeInfo))
    }

    @Test
    fun `the top bar is a heading with a back button`() {
        show(DetailUiState.Loading)

        composeRule.onNode(isHeading() and hasText("Object details")).assertExists()
        composeRule.onNodeWithContentDescription("Navigate back").performClick()

        assertEquals(listOf("back"), events)
    }

    @Test
    fun `content shows the title as a heading and every fact as one row`() {
        showContent()

        composeRule.onNode(isHeading() and hasText("Dragon robe")).assertExists()
        composeRule.onNodeWithText("Robe").assertExists()
        row("Makers", "Unknown maker\nImperial workshops (workshop)").assertExists()
        row("Date", "1862-1874").assertExists()
        row("Place of origin", "China").assertExists()
        row("Materials and techniques", "Silk, embroidered with silk and gold thread").assertExists()
        row("Dimensions", "Length: 142 cm\nWidth: 190 cm").performScrollTo()
        row("Categories", "Textiles, Clothing, Chinese art").performScrollTo()
        row("Credit line", "Given by Mrs Example").performScrollTo()
        row("Museum record", "O94917").performScrollTo()
        composeRule.onNode(isHeading() and hasText("Details")).assertExists()
        composeRule.onNode(isHeading() and hasText("Description")).performScrollTo()
        composeRule.onNode(hasText("Information and images courtesy", substring = true)).performScrollTo()
    }

    @Test
    fun `a single maker uses the singular label`() {
        showContent(PreviewObjects.dragonRobe.copy(makers = PreviewObjects.dragonRobe.makers.take(1)))

        row("Maker", "Unknown maker").assertExists()
    }

    @Test
    fun `rows without a value are not drawn`() {
        showContent(PreviewObjects.sparseTeapot)

        composeRule.onNode(isHeading() and hasText("Teapot")).assertExists()
        row("Date", "about 1775").assertExists()
        listOf(
            "Maker",
            "Makers",
            "Place of origin",
            "Materials and techniques",
            "Dimensions",
            "Categories",
            "Credit line",
        )
            .forEach { label -> composeRule.onAllNodesWithText(label).assertCountEquals(0) }
        composeRule.onAllNodes(isHeading() and hasText("Description")).assertCountEquals(0)
    }

    @Test
    fun `the museum page opens with the platform handler`() {
        showContent()

        composeRule.onNode(
            hasClickAction() and hasText("View on the museum's website"),
        ).performScrollTo().performClick()

        assertEquals(listOf("open:https://collections.vam.ac.uk/item/O94917/"), events)
    }

    @Test
    fun `a link that is not https is not offered`() {
        showContent(PreviewObjects.dragonRobe.copy(collectionPageUrl = "http://collections.vam.ac.uk/item/O94917/"))

        composeRule.onAllNodes(hasText("View on the museum's website")).assertCountEquals(0)
    }

    @Test
    fun `not found offers a way back but no retry`() {
        show(DetailUiState.NotFound)

        composeRule.onNode(isHeading() and hasText("Object not found")).assert(politeLiveRegion)
        composeRule.onAllNodes(hasText("Try again")).assertCountEquals(0)
        composeRule.onNode(hasClickAction() and hasText("Back to search")).performClick()

        assertEquals(listOf("back"), events)
    }

    @Test
    fun `errors explain the failure and can be retried`() {
        show(DetailUiState.Error(DomainError.Network))

        composeRule.onNode(isHeading() and hasText("You're offline")).assert(politeLiveRegion)
        composeRule.onNode(hasClickAction() and hasText("Try again")).performClick()

        assertEquals(listOf("retry"), events)
    }

    /**
     * ATF judges text it finds cut off at the edge of a scrolling viewport by the few pixels that
     * are visible, so the whole page is checked in a window tall enough to show all of it.
     */
    @Test
    @Config(qualifiers = "w360dp-h2000dp-xhdpi")
    fun `content passes the accessibility checks`() {
        showContent()

        composeRule.onRoot().checkRoboAccessibility(
            roborazziATFAccessibilityCheckOptions = RoborazziATFAccessibilityCheckOptions(
                checker = RoborazziATFAccessibilityChecker(preset = AccessibilityCheckPreset.LATEST),
                failureLevel = RoborazziATFAccessibilityChecker.CheckLevel.Warning,
            ),
        )
    }
}
