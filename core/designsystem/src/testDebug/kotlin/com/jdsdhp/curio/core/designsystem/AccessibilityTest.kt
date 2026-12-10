package com.jdsdhp.curio.core.designsystem

import androidx.activity.ComponentActivity
import androidx.compose.runtime.Composable
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isHeading
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.RoborazziATFAccessibilityCheckOptions
import com.github.takahirom.roborazzi.RoborazziATFAccessibilityChecker
import com.github.takahirom.roborazzi.checkRoboAccessibility
import com.google.android.apps.common.testing.accessibility.framework.AccessibilityCheckPreset
import com.jdsdhp.curio.core.designsystem.component.DetailHeader
import com.jdsdhp.curio.core.designsystem.component.SkeletonList
import com.jdsdhp.curio.core.designsystem.preview.CurioPreviewSurface
import com.jdsdhp.curio.core.designsystem.preview.DetailHeaderPreview
import com.jdsdhp.curio.core.designsystem.preview.MetadataSectionPreview
import com.jdsdhp.curio.core.designsystem.preview.ObjectCardDefaultPreview
import com.jdsdhp.curio.core.designsystem.preview.ObjectCardNoImagePreview
import com.jdsdhp.curio.core.designsystem.preview.PreviewImages
import com.jdsdhp.curio.core.designsystem.preview.SearchFieldTypingPreview
import com.jdsdhp.curio.core.designsystem.preview.SkeletonListPreview
import com.jdsdhp.curio.core.designsystem.preview.StatusMessageErrorPreview
import com.jdsdhp.curio.core.designsystem.preview.TopAppBarWithBackPreview
import kotlin.test.Test
import kotlin.test.assertTrue
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Accessibility of every component on the JVM. Each test runs Google's Accessibility Test
 * Framework (touch target size, labels, text and image contrast, duplicate descriptions) over the
 * rendered component and fails on any warning, then asserts with Compose semantics what ATF
 * cannot see: headings, merged nodes, live regions and hidden decorative content.
 *
 * Roborazzi still marks its accessibility checker API as experimental; it is test code only.
 */
@OptIn(ExperimentalRoborazziApi::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = DEVICE_QUALIFIERS)
class AccessibilityTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private fun show(content: @Composable () -> Unit) {
        composeRule.setContent { ScreenshotHost(content) }
        composeRule.onRoot().checkRoboAccessibility(
            roborazziATFAccessibilityCheckOptions =
                RoborazziATFAccessibilityCheckOptions(
                    checker = RoborazziATFAccessibilityChecker(preset = AccessibilityCheckPreset.LATEST),
                    failureLevel = RoborazziATFAccessibilityChecker.CheckLevel.Warning,
                ),
        )
    }

    private val minimumTouchTarget = 48.dp

    @Test
    fun `search field clear button is labelled and large enough`() {
        show { SearchFieldTypingPreview() }
        composeRule
            .onNodeWithContentDescription("Clear search")
            .assertTouchTargetAtLeast(minimumTouchTarget)
        // The leading search glyph is decorative.
        composeRule.onAllNodes(hasContentDescription("Search", substring = true)).assertCountEquals(0)
    }

    @Test
    fun `object card is one merged clickable node that reads every line`() {
        show { ObjectCardDefaultPreview() }
        composeRule.onAllNodes(hasClickAction()).assertCountEquals(1)
        composeRule
            .onNode(hasClickAction())
            .assert(hasText("Dragon robe") and hasText("Unknown maker, China") and hasText("1875–1908"))
            .assert(SemanticsMatcher("click label") { it.config[SemanticsActions.OnClick].label == "open details" })
            .assertTouchTargetAtLeast(minimumTouchTarget)
        // The thumbnail is decorative: no image node, no description of its own.
        composeRule.onAllNodes(hasRole(Role.Image), useUnmergedTree = true).assertCountEquals(0)
    }

    @Test
    fun `object card without image passes checks`() {
        show { ObjectCardNoImagePreview() }
        composeRule.onAllNodes(hasClickAction()).assertCountEquals(1)
    }

    @Test
    fun `skeleton list is a single polite progress announcement`() {
        show { SkeletonListPreview() }
        composeRule.onAllNodes(hasContentDescription("Loading results")).assertCountEquals(1)
        composeRule
            .onNode(hasContentDescription("Loading results"))
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.LiveRegion, LiveRegionMode.Polite))
            .assert(SemanticsMatcher.keyIsDefined(SemanticsProperties.ProgressBarRangeInfo))
    }

    @Test
    fun `skeleton list announces the description it is given instead of the default`() {
        show { CurioPreviewSurface { SkeletonList(itemCount = 1, contentDescription = "Loading more results") } }
        composeRule.onAllNodes(hasContentDescription("Loading results")).assertCountEquals(0)
        composeRule
            .onNode(hasContentDescription("Loading more results"))
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.LiveRegion, LiveRegionMode.Polite))
            .assert(SemanticsMatcher.keyIsDefined(SemanticsProperties.ProgressBarRangeInfo))
    }

    @Test
    fun `status message title is a heading announced politely, retry is a large button`() {
        show { StatusMessageErrorPreview() }
        composeRule
            .onNode(isHeading())
            .assert(hasText("Something went wrong") and hasText("Try again in a moment.", substring = true))
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.LiveRegion, LiveRegionMode.Polite))
        composeRule
            .onNode(hasClickAction() and hasText("Try again"))
            .assertTouchTargetAtLeast(minimumTouchTarget)
    }

    @Test
    fun `detail header title is a heading and the informative image is described`() {
        show { DetailHeaderPreview() }
        composeRule.onNode(isHeading() and hasText("Dragon robe")).assertExists()
        composeRule
            .onNodeWithContentDescription("Photograph of the dragon robe laid flat")
            .assert(hasRole(Role.Image))
    }

    @Test
    fun `informative image that fails to load says so`() {
        show {
            CurioPreviewSurface {
                DetailHeader(
                    title = "Teapot",
                    imageUrl = PreviewImages.ERROR,
                    imageContentDescription = "Teapot photograph",
                )
            }
        }
        composeRule
            .onNodeWithContentDescription("Teapot photograph")
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "Image unavailable"))
    }

    @Test
    fun `metadata section has a heading, merges each row and hides missing values`() {
        show { MetadataSectionPreview() }
        composeRule.onNode(isHeading() and hasText("Details")).assertExists()
        composeRule.onNode(hasText("Materials") and hasText("Silk, gold thread")).assertExists()
        composeRule.onAllNodesWithText("Place of origin").assertCountEquals(0)
    }

    @Test
    fun `top app bar title is a heading and back is labelled and large enough`() {
        show { TopAppBarWithBackPreview() }
        composeRule.onNode(isHeading() and hasText("Dragon robe")).assertExists()
        composeRule
            .onNodeWithContentDescription("Navigate back")
            .assertTouchTargetAtLeast(minimumTouchTarget)
    }

    /**
     * Material 3 draws icon buttons at 40 dp and extends their touch bounds to 48 dp without
     * growing the layout, so the size that matters is the touch bounds, not the node bounds.
     */
    private fun SemanticsNodeInteraction.assertTouchTargetAtLeast(minimum: Dp): SemanticsNodeInteraction {
        val node = fetchSemanticsNode()
        val bounds = node.touchBoundsInRoot
        val minimumPx = with(node.layoutInfo.density) { minimum.toPx() }
        assertTrue(
            bounds.width >= minimumPx && bounds.height >= minimumPx,
            "Touch target ${bounds.width} x ${bounds.height} px is below $minimum ($minimumPx px)",
        )
        return this
    }

    private fun hasRole(role: Role) = SemanticsMatcher.expectValue(SemanticsProperties.Role, role)
}
