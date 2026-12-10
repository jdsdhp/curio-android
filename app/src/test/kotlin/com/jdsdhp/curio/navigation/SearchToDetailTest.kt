package com.jdsdhp.curio.navigation

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isHeading
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performTextInput
import com.jdsdhp.curio.MainActivity
import com.jdsdhp.curio.core.domain.model.DomainResult
import com.jdsdhp.curio.core.domain.repository.CatalogRepository
import com.jdsdhp.curio.core.domain.testing.FakeCatalogRepository
import com.jdsdhp.curio.core.domain.testing.sampleArtObjectDetail
import com.jdsdhp.curio.core.domain.testing.sampleArtObjectSummary
import com.jdsdhp.curio.core.domain.testing.singleSearchPage
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import org.junit.Rule
import org.junit.rules.ExternalResource
import org.junit.rules.RuleChain
import org.junit.runner.RunWith
import org.koin.core.context.loadKoinModules
import org.koin.core.context.stopKoin
import org.koin.dsl.module
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * The whole app, from the activity down to the use cases, with only the repository replaced by a
 * fake: search, scroll to load more, open a result, come back. The real Koin graph is started by the application; the
 * fake repository overrides the data layer's definition before the activity starts.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h800dp-xhdpi")
class SearchToDetailTest {
    private val repository = FakeCatalogRepository().apply {
        setSearchResult(
            "dragon",
            DomainResult.Success(
                singleSearchPage(
                    listOf(
                        // No images: nothing in this test may reach the network.
                        sampleArtObjectSummary(id = "O1", title = "Dragon robe", thumbnailUrl = null),
                        sampleArtObjectSummary(id = "O2", title = "Dragon dish", thumbnailUrl = null),
                    ),
                ),
            ),
        )
        // Two pages of vases, more than fit on the screen.
        setSearchPages(
            "vase",
            pages = listOf(vases(from = 0), vases(from = PAGE_SIZE)),
            totalCount = 2 * PAGE_SIZE,
        )
        setDetailResult(
            "V25",
            DomainResult.Success(sampleArtObjectDetail(id = "V25", title = "Vase 25", imageUrl = null)),
        )
        setDetailResult(
            "O1",
            DomainResult.Success(sampleArtObjectDetail(id = "O1", title = "Dragon robe", imageUrl = null)),
        )
    }

    private val composeRule = createAndroidComposeRule<MainActivity>()

    @get:Rule
    val rules: RuleChain = RuleChain.outerRule(FakeRepositoryRule(repository)).around(composeRule)

    private val resultCount = hasText("2 results for “\u2068dragon\u2069”")
    private val searchField = hasSetTextAction()
    private val detailTitle = isHeading() and hasText("Dragon robe")

    private fun searchForDragons() {
        composeRule.onNode(searchField).performTextInput("dragon")
        composeRule.onNode(searchField).performImeAction()
        composeRule.waitUntilExactlyOneExists(resultCount)
    }

    private fun openDragonRobe() {
        composeRule.onNode(hasClickAction() and hasText("Dragon robe") and !isHeading()).performClick()
        composeRule.waitUntilExactlyOneExists(detailTitle)
    }

    @Test
    fun `search, open a result and come back with system back`() {
        searchForDragons()
        openDragonRobe()
        composeRule.onNode(hasText("Date") and hasText("1850-1875")).assertExists()

        composeRule.runOnUiThread { composeRule.activity.onBackPressedDispatcher.onBackPressed() }

        composeRule.waitUntilExactlyOneExists(resultCount)
        composeRule.onNode(searchField and hasText("dragon")).assertExists()
        composeRule.onNode(hasClickAction() and hasText("Dragon dish")).assertExists()
        assertEquals(1, repository.searchCalls.size, "coming back shows the same results without searching again")
        assertEquals(listOf("O1"), repository.detailCalls)
    }

    @Test
    fun `the top bar back button returns to the results`() {
        searchForDragons()
        openDragonRobe()

        composeRule.onNodeWithContentDescription("Navigate back").performClick()

        composeRule.waitUntilExactlyOneExists(resultCount)
        composeRule.onNode(searchField and hasText("dragon")).assertExists()
    }

    @Test
    fun `leaving the detail screen cancels its pending load`() {
        val gate = repository.holdDetail("O1")
        searchForDragons()
        composeRule.onNode(hasClickAction() and hasText("Dragon robe")).performClick()
        composeRule.waitUntil { gate.isWaiting }

        composeRule.runOnUiThread { composeRule.activity.onBackPressedDispatcher.onBackPressed() }
        composeRule.waitUntilExactlyOneExists(resultCount)
        composeRule.waitForIdle()

        assertTrue(gate.wasCancelled, "the detail ViewModel was cleared with its navigation entry")
    }

    @Test
    fun `scrolling to the end appends the next page, which is kept after opening a result`() {
        composeRule.onNode(searchField).performTextInput("vase")
        composeRule.onNode(searchField).performImeAction()
        composeRule.waitUntilExactlyOneExists(hasText("30 results for “\u2068vase\u2069”"))
        assertEquals(listOf(1), repository.searchedPages("vase"), "the first page fills the screen")

        // Header first, then one row per vase: the last row of the first page.
        composeRule.onNode(hasScrollToIndexAction()).performScrollToIndex(PAGE_SIZE)
        composeRule.waitUntil { repository.searchedPages("vase") == listOf(1, 2) }
        composeRule.onNode(hasScrollToIndexAction()).performScrollToIndex(2 * PAGE_SIZE)
        composeRule.onNode(hasClickAction() and hasText("Vase 29")).assertIsDisplayed()

        composeRule.onNode(hasClickAction() and hasText("Vase 25")).performClick()
        composeRule.waitUntilExactlyOneExists(isHeading() and hasText("Vase 25"))
        composeRule.runOnUiThread { composeRule.activity.onBackPressedDispatcher.onBackPressed() }

        composeRule.waitUntilExactlyOneExists(hasClickAction() and hasText("Vase 25"))
        composeRule.onNode(hasClickAction() and hasText("Vase 25")).assertIsDisplayed()
        assertEquals(listOf(1, 2), repository.searchedPages("vase"), "coming back keeps both pages")
    }

    @Test
    fun `back on the search screen leaves the app`() {
        composeRule.runOnUiThread { composeRule.activity.onBackPressedDispatcher.onBackPressed() }

        assertTrue(composeRule.activity.isFinishing)
    }

    private companion object {
        const val PAGE_SIZE = 15

        /** [PAGE_SIZE] vases without images, named "Vase n" from [from]. */
        fun vases(from: Int) = (from until from + PAGE_SIZE).map { index ->
            sampleArtObjectSummary(id = "V$index", title = "Vase $index", thumbnailUrl = null)
        }
    }

    /** Replaces the data layer's repository with [repository] in the graph the application started. */
    private class FakeRepositoryRule(private val repository: CatalogRepository) : ExternalResource() {
        override fun before() {
            loadKoinModules(module { single<CatalogRepository> { repository } })
        }

        override fun after() {
            // The next test starts a new application, which starts Koin again.
            stopKoin()
        }
    }
}
