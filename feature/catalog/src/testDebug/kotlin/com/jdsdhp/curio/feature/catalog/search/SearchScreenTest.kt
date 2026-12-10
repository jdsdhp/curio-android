package com.jdsdhp.curio.feature.catalog.search

import androidx.activity.ComponentActivity
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isHeading
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performTextInput
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.RoborazziATFAccessibilityCheckOptions
import com.github.takahirom.roborazzi.RoborazziATFAccessibilityChecker
import com.github.takahirom.roborazzi.checkRoboAccessibility
import com.google.android.apps.common.testing.accessibility.framework.AccessibilityCheckPreset
import com.google.android.apps.common.testing.accessibility.framework.AccessibilityViewCheckResult
import com.google.android.apps.common.testing.accessibility.framework.checks.TextContrastCheck
import com.jdsdhp.curio.core.domain.model.DomainError
import com.jdsdhp.curio.feature.catalog.preview.CatalogPreviewTheme
import com.jdsdhp.curio.feature.catalog.preview.PreviewObjects
import com.jdsdhp.curio.feature.catalog.testing.DEVICE_QUALIFIERS
import com.jdsdhp.curio.feature.catalog.testing.ScreenshotHost
import kotlin.test.Test
import kotlin.test.assertEquals
import org.hamcrest.Description
import org.hamcrest.TypeSafeMatcher
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Every state of the search screen, asserted through its semantics: what a screen reader gets. */
@OptIn(ExperimentalRoborazziApi::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = DEVICE_QUALIFIERS)
class SearchScreenTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private val events = mutableListOf<String>()

    private fun show(uiState: SearchUiState, query: String = PreviewObjects.QUERY) {
        composeRule.setContent {
            ScreenshotHost {
                CatalogPreviewTheme {
                    SearchScreen(
                        query = query,
                        uiState = uiState,
                        onQueryChange = { events += "query:$it" },
                        onSearchAction = { events += "search" },
                        onRetry = { events += "retry" },
                        onObjectClick = { events += "open:$it" },
                    )
                }
            }
        }
    }

    private val politeLiveRegion = SemanticsMatcher.expectValue(SemanticsProperties.LiveRegion, LiveRegionMode.Polite)

    @Test
    fun `idle invites a search`() {
        show(SearchUiState.Idle, query = "")

        composeRule.onNode(isHeading() and hasText("Explore the collection")).assert(politeLiveRegion)
        composeRule.onAllNodes(hasText("results for", substring = true)).assertCountEquals(0)
    }

    @Test
    fun `loading is one polite progress announcement`() {
        show(SearchUiState.Loading)

        composeRule.onAllNodes(hasContentDescription("Loading results")).assertCountEquals(1)
        composeRule
            .onNode(hasContentDescription("Loading results"))
            .assert(politeLiveRegion)
            .assert(SemanticsMatcher.keyIsDefined(SemanticsProperties.ProgressBarRangeInfo))
    }

    @Test
    fun `results announce their count and show one card per object`() {
        show(SearchUiState.Results(PreviewObjects.QUERY, PreviewObjects.results))

        composeRule
            .onNode(hasText("3 results for “\u2068dragon\u2069”"))
            .assert(isHeading())
            .assert(politeLiveRegion)
        val cards = hasClickAction() and SemanticsMatcher.keyIsDefined(SemanticsProperties.Text) and !hasSetTextAction()
        composeRule.onAllNodes(cards).assertCountEquals(3)
        composeRule.onNode(
            cards and hasText("Dragon robe") and hasText("Unknown maker · China") and hasText("1875-1908"),
        )
            .assertExists()
    }

    @Test
    fun `a single result uses the singular`() {
        show(SearchUiState.Results(PreviewObjects.QUERY, PreviewObjects.results.take(1)))

        composeRule.onNodeWithText("1 result for “\u2068dragon\u2069”").assertExists()
    }

    @Test
    fun `the query is isolated so its direction cannot reorder the sentence around it`() {
        // An Arabic query followed by a number: without isolation the number and the closing
        // quote would join the right-to-left run and be drawn out of order.
        show(SearchUiState.Results("تنين 2", PreviewObjects.results.take(1)), query = "تنين 2")

        composeRule.onNodeWithText("1 result for “\u2068تنين 2\u2069”").assertExists()
    }

    @Test
    fun `an object without title is named by its type and opens by id`() {
        show(SearchUiState.Results(PreviewObjects.QUERY, PreviewObjects.results))

        composeRule.onNode(
            hasClickAction() and hasText("Teapot") and hasText("Wedgwood · Staffordshire"),
        ).performClick()

        assertEquals(listOf("open:O1281443"), events)
    }

    @Test
    fun `no matches says so for the query`() {
        show(SearchUiState.Empty("zzxq"), query = "zzxq")

        composeRule
            .onNode(isHeading() and hasText("No results"))
            .assert(hasText("Nothing matches “\u2068zzxq\u2069”. Try a different keyword."))
            .assert(politeLiveRegion)
    }

    @Test
    fun `network errors suggest checking the connection and can be retried`() {
        show(SearchUiState.Error(DomainError.Network))

        composeRule.onNode(isHeading() and hasText("You're offline")).assert(politeLiveRegion)
        composeRule.onNode(hasClickAction() and hasText("Try again")).performClick()

        assertEquals(listOf("retry"), events)
    }

    @Test
    fun `server errors say the museum is not responding`() {
        show(SearchUiState.Error(DomainError.Server(503)))

        composeRule.onNode(isHeading() and hasText("The museum isn't responding")).assertExists()
        composeRule.onNode(hasClickAction() and hasText("Try again")).assertExists()
    }

    @Test
    fun `unreadable answers are unexpected errors`() {
        show(SearchUiState.Error(DomainError.Unknown))

        composeRule.onNode(isHeading() and hasText("Something went wrong")).assertExists()
    }

    @Test
    fun `typing and the keyboard search action reach the view model`() {
        show(SearchUiState.Idle, query = "")

        composeRule.onNode(hasSetTextAction()).performTextInput("silk")
        composeRule.onNode(hasSetTextAction()).performImeAction()

        assertEquals(listOf("query:silk", "search"), events)
    }

    @Test
    fun `the screen title is the first heading`() {
        show(SearchUiState.Idle, query = "")

        composeRule.onNode(isHeading() and hasText("Curio")).assertExists()
    }

    @Test
    fun `results pass the accessibility checks`() {
        show(SearchUiState.Results(PreviewObjects.QUERY, PreviewObjects.results))

        composeRule.onRoot().checkRoboAccessibility(
            roborazziATFAccessibilityCheckOptions = RoborazziATFAccessibilityCheckOptions(
                checker = RoborazziATFAccessibilityChecker(
                    preset = AccessibilityCheckPreset.LATEST,
                    suppressions = TextContrastOfTextFields,
                ),
                failureLevel = RoborazziATFAccessibilityChecker.CheckLevel.Warning,
            ),
        )
    }

    private companion object {
        /**
         * ATF estimates text contrast from the rendered pixels. On the full-width search field it
         * takes the field's outline (#8C877E, a non-text border that meets 3:1) for the text color
         * and reports 3.57:1. The field's real colors are asserted by the design system's
         * contrast tests, so only that check, and only on text fields, is suppressed here.
         */
        val TextContrastOfTextFields = object : TypeSafeMatcher<AccessibilityViewCheckResult>() {
            override fun matchesSafely(result: AccessibilityViewCheckResult): Boolean =
                result.sourceCheckClass == TextContrastCheck::class.java &&
                    result.element?.className?.toString() == "android.widget.EditText"

            override fun describeTo(description: Description) {
                description.appendText("text contrast estimated on a text field")
            }
        }
    }
}
