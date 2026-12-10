package com.jdsdhp.curio.feature.catalog.search

import androidx.activity.ComponentActivity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotDisplayed
import androidx.compose.ui.test.assertTouchHeightIsEqualTo
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isHeading
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.unit.dp
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.RoborazziATFAccessibilityCheckOptions
import com.github.takahirom.roborazzi.RoborazziATFAccessibilityChecker
import com.github.takahirom.roborazzi.checkRoboAccessibility
import com.google.android.apps.common.testing.accessibility.framework.AccessibilityCheckPreset
import com.google.android.apps.common.testing.accessibility.framework.AccessibilityViewCheckResult
import com.google.android.apps.common.testing.accessibility.framework.checks.TextContrastCheck
import com.jdsdhp.curio.core.domain.model.ArtObjectSummary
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
        composeRule.setContent { Screen(uiState, query) }
    }

    @Composable
    private fun Screen(uiState: SearchUiState, query: String = PreviewObjects.QUERY) {
        ScreenshotHost {
            CatalogPreviewTheme {
                SearchScreen(
                    query = query,
                    uiState = uiState,
                    onQueryChange = { events += "query:$it" },
                    onSearchAction = { events += "search" },
                    onRetry = { events += "retry" },
                    onEndReached = { events += "end-reached" },
                    onRetryNextPage = { events += "retry-next-page" },
                    onObjectClick = { events += "open:$it" },
                )
            }
        }
    }

    /** Results of [query] holding [items], all of them by default. */
    private fun results(
        items: List<ArtObjectSummary> = PreviewObjects.results,
        totalCount: Int = items.size,
        nextPage: NextPageState = NextPageState.AllLoaded,
        query: String = PreviewObjects.QUERY,
    ) = SearchUiState.Results(query, items, totalCount, nextPage)

    /** [count] objects named "Object 0", "Object 1"…, more than fit on the screen. */
    private fun manyObjects(count: Int, from: Int = 0) = (from until from + count).map { index ->
        ArtObjectSummary(
            id = "O$index",
            title = "Object $index",
            objectType = null,
            maker = null,
            date = null,
            place = null,
            thumbnailUrl = null,
        )
    }

    private val resultList get() = composeRule.onNode(hasScrollToIndexAction())

    /** List index of the object at [objectIndex]: the header comes first. */
    private fun listIndexOf(objectIndex: Int) = objectIndex + 1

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
        show(results())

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
        show(results(PreviewObjects.results.take(1)))

        composeRule.onNodeWithText("1 result for “\u2068dragon\u2069”").assertExists()
    }

    @Test
    fun `the query is isolated so its direction cannot reorder the sentence around it`() {
        // An Arabic query followed by a number: without isolation the number and the closing
        // quote would join the right-to-left run and be drawn out of order.
        show(results(PreviewObjects.results.take(1), query = "تنين 2"), query = "تنين 2")

        composeRule.onNodeWithText("1 result for “\u2068تنين 2\u2069”").assertExists()
    }

    @Test
    fun `an object without title is named by its type and opens by id`() {
        show(results())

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
        show(results())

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

    // Pagination

    @Test
    fun `the header counts every match, not only the loaded results`() {
        show(results(totalCount = 3418, nextPage = NextPageState.Available))

        composeRule
            .onNode(hasText("3,418 results for “\u2068dragon\u2069”"))
            .assert(isHeading())
            .assert(politeLiveRegion)
    }

    @Test
    fun `loading more is one polite announcement after the results`() {
        show(results(totalCount = 120, nextPage = NextPageState.Loading))

        composeRule.onAllNodes(hasContentDescription("Loading more results")).assertCountEquals(1)
        composeRule
            .onNode(hasContentDescription("Loading more results"))
            .assert(politeLiveRegion)
            .assert(SemanticsMatcher.keyIsDefined(SemanticsProperties.ProgressBarRangeInfo))
        composeRule.onAllNodes(hasContentDescription("Loading results")).assertCountEquals(0)
        composeRule.onNode(hasText("Dragon robe", substring = true) and hasClickAction()).assertExists()
    }

    @Test
    fun `a failed next page keeps the results and retries that page`() {
        show(results(totalCount = 120, nextPage = NextPageState.Error(DomainError.Network)))

        composeRule
            .onNode(isHeading() and hasText("Couldn't load more results"))
            .assert(hasText("Check your connection and try again."))
            .assert(politeLiveRegion)
        val cards = hasClickAction() and SemanticsMatcher.keyIsDefined(SemanticsProperties.Text) and
            !hasSetTextAction() and !hasText("Try again")
        composeRule.onAllNodes(cards).assertCountEquals(3)
        composeRule.onNode(hasClickAction() and hasText("Try again"))
            .assertTouchHeightIsEqualTo(48.dp)
            .performClick()

        assertEquals(listOf("retry-next-page"), events)
    }

    @Test
    fun `a failed next page explains a server error`() {
        show(results(totalCount = 120, nextPage = NextPageState.Error(DomainError.Server(503))))

        composeRule
            .onNode(isHeading() and hasText("Couldn't load more results"))
            .assert(hasText("The collection could not be reached. Try again in a moment."))
    }

    @Test
    fun `results that fit on screen and have more pages report the end at once`() {
        show(results(totalCount = 120, nextPage = NextPageState.Available))
        composeRule.waitForIdle()

        assertEquals(listOf("end-reached"), events)
    }

    @Test
    fun `the end is not reported when every page is loaded, loading or failed`() {
        var state by mutableStateOf<SearchUiState>(results(nextPage = NextPageState.AllLoaded))
        composeRule.setContent { Screen(state) }
        composeRule.waitForIdle()
        state = results(totalCount = 120, nextPage = NextPageState.Loading)
        composeRule.waitForIdle()
        state = results(totalCount = 120, nextPage = NextPageState.Error(DomainError.Network))
        composeRule.waitForIdle()

        assertEquals(emptyList(), events)
    }

    @Test
    fun `the end is reported only once the user scrolls near it`() {
        show(results(manyObjects(30), totalCount = 120, nextPage = NextPageState.Available))
        composeRule.waitForIdle()
        assertEquals(emptyList(), events, "the first rows are far from the end")

        resultList.performScrollToIndex(listIndexOf(20))
        composeRule.waitForIdle()

        assertEquals(listOf("end-reached"), events)
    }

    @Test
    fun `the end is reported again when a page finishes loading and the end is still in view`() {
        val items = PreviewObjects.results
        var state by mutableStateOf<SearchUiState>(results(items, 120, NextPageState.Available))
        composeRule.setContent { Screen(state) }
        composeRule.waitForIdle()

        state = results(items, 120, NextPageState.Loading)
        composeRule.waitForIdle()
        // The page added nothing new: the end is still on screen, so the next one is asked for.
        state = results(items, 120, NextPageState.Available)
        composeRule.waitForIdle()

        assertEquals(listOf("end-reached", "end-reached"), events)
    }

    @Test
    fun `appending a page keeps the scroll position`() {
        val firstPage = manyObjects(30)
        var state by mutableStateOf<SearchUiState>(results(firstPage, 120, NextPageState.Loading))
        composeRule.setContent { Screen(state) }
        resultList.performScrollToIndex(listIndexOf(12))
        composeRule.onNodeWithText("Object 12").assertIsDisplayed()

        state = results(firstPage + manyObjects(30, from = 30), 120, NextPageState.Available)
        composeRule.waitForIdle()

        composeRule.onNodeWithText("Object 12").assertIsDisplayed()
        composeRule.onNodeWithText("Object 0").assertIsNotDisplayed()
    }

    @Test
    fun `the scroll position survives recreation, such as a rotation`() {
        val restorationTester = StateRestorationTester(composeRule)
        restorationTester.setContent { Screen(results(manyObjects(30), 120, NextPageState.AllLoaded)) }
        resultList.performScrollToIndex(listIndexOf(20))
        composeRule.onNodeWithText("Object 20").assertIsDisplayed()

        restorationTester.emulateSavedInstanceStateRestore()

        composeRule.onNodeWithText("Object 20").assertIsDisplayed()
        composeRule.onNodeWithText("Object 0").assertIsNotDisplayed()
    }

    @Test
    fun `a failed next page passes the accessibility checks`() {
        show(results(PreviewObjects.results.take(2), 120, NextPageState.Error(DomainError.Network)))
        resultList.performScrollToIndex(listIndexOf(2))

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
