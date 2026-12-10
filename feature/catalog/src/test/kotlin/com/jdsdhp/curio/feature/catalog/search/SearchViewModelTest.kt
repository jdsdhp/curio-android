package com.jdsdhp.curio.feature.catalog.search

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModelStore
import app.cash.turbine.test
import com.jdsdhp.curio.core.domain.model.ArtObjectDetail
import com.jdsdhp.curio.core.domain.model.ArtObjectSummary
import com.jdsdhp.curio.core.domain.model.DomainError
import com.jdsdhp.curio.core.domain.model.DomainResult
import com.jdsdhp.curio.core.domain.model.SearchPage
import com.jdsdhp.curio.core.domain.model.SearchQuery
import com.jdsdhp.curio.core.domain.repository.CatalogRepository
import com.jdsdhp.curio.core.domain.testing.FakeCatalogRepository
import com.jdsdhp.curio.core.domain.testing.sampleArtObjectSummary
import com.jdsdhp.curio.core.domain.testing.singleSearchPage
import com.jdsdhp.curio.core.domain.usecase.SearchObjectsUseCase
import com.jdsdhp.curio.feature.catalog.search.SearchViewModel.Companion.DEBOUNCE_MILLIS
import com.jdsdhp.curio.feature.catalog.search.SearchViewModel.Companion.QUERY_KEY
import com.jdsdhp.curio.feature.catalog.testing.MainDispatcherRule
import com.jdsdhp.curio.feature.catalog.testing.create
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.isActive
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withContext
import org.junit.Rule

@OptIn(ExperimentalCoroutinesApi::class)
class SearchViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val repository = FakeCatalogRepository()
    private val resultsA = listOf(sampleArtObjectSummary(id = "O1", title = "A"))
    private val resultsAb = listOf(sampleArtObjectSummary(id = "O2", title = "AB"))
    private val dragons = listOf(sampleArtObjectSummary(id = "O3"), sampleArtObjectSummary(id = "O4"))

    init {
        repository.setSearchResult("a", DomainResult.Success(singleSearchPage(resultsA)))
        repository.setSearchResult("ab", DomainResult.Success(singleSearchPage(resultsAb)))
        repository.setSearchResult("dragon", DomainResult.Success(singleSearchPage(dragons)))
    }

    /** Results of a search whose every match is loaded, as a single page answers. */
    private fun allResults(query: String, items: List<ArtObjectSummary>) =
        SearchUiState.Results(query, items, totalCount = items.size, nextPage = NextPageState.AllLoaded)

    private fun createViewModel(savedStateHandle: SavedStateHandle = SavedStateHandle()) =
        SearchViewModel(SearchObjectsUseCase(repository), savedStateHandle)

    /** Lets the debounce elapse and every coroutine that became ready run. */
    private fun TestScope.passDebounce() {
        advanceTimeBy(DEBOUNCE_MILLIS)
        runCurrent()
    }

    @Test
    fun `starts idle without searching`() = runTest {
        val viewModel = createViewModel()
        advanceUntilIdle()

        assertEquals("", viewModel.query)
        assertEquals(SearchUiState.Idle, viewModel.uiState.value)
        assertTrue(repository.searchCalls.isEmpty())
    }

    @Test
    fun `results of a superseded query are never shown`() = runTest {
        val gateA = repository.holdSearch("a")
        val viewModel = createViewModel()

        viewModel.uiState.test {
            assertEquals(SearchUiState.Idle, awaitItem())

            viewModel.onQueryChange("a")
            assertEquals(SearchUiState.Loading, awaitItem())
            passDebounce()
            assertTrue(gateA.isWaiting, "the search for \"a\" is in flight")

            viewModel.onQueryChange("ab")
            passDebounce()
            assertEquals(allResults("ab", resultsAb), awaitItem())

            gateA.release()
            advanceUntilIdle()
            expectNoEvents()
        }

        assertTrue(gateA.wasCancelled, "the search for \"a\" was cancelled")
        assertEquals(1, repository.searchCallCount("a"))
        assertEquals(allResults("ab", resultsAb), viewModel.uiState.value)
        assertEquals("ab", viewModel.query)
    }

    @Test
    fun `a search that ignores cancellation still cannot publish stale results`() = runTest {
        val repository = CancellationIgnoringRepository()
        val viewModel = SearchViewModel(SearchObjectsUseCase(repository), SavedStateHandle())
        viewModel.onQueryChange("a")
        passDebounce()
        assertEquals(listOf("a"), repository.calls)

        viewModel.onQueryChange("ab")
        passDebounce()
        repository.release("ab")
        runCurrent()
        assertEquals(allResults("ab", resultsAb), viewModel.uiState.value)

        // The call for "a" was cancelled, yet it returns its results normally.
        repository.release("a")
        advanceUntilIdle()

        assertEquals(listOf("a"), repository.completedAfterCancellation)
        assertEquals(allResults("ab", resultsAb), viewModel.uiState.value)
    }

    @Test
    fun `a query change cancels the in-flight search before the debounce elapses`() = runTest {
        val gateA = repository.holdSearch("a")
        val viewModel = createViewModel()
        viewModel.onQueryChange("a")
        passDebounce()
        assertTrue(gateA.isWaiting)
        val changedAt = currentTime

        viewModel.onQueryChange("ab")
        runCurrent()

        assertEquals(changedAt, currentTime, "no virtual time has passed")
        assertTrue(gateA.wasCancelled)
        assertFalse(gateA.isWaiting)
        assertEquals(SearchUiState.Loading, viewModel.uiState.value)
        assertEquals(0, repository.searchCallCount("ab"), "the new search still waits for the debounce")
    }

    @Test
    fun `a query change leaves the previous results immediately`() = runTest {
        val viewModel = createViewModel()
        viewModel.onQueryChange("a")
        passDebounce()
        assertEquals(allResults("a", resultsA), viewModel.uiState.value)

        viewModel.onQueryChange("ab")

        // Same call, no coroutine has run yet: the old results are already gone.
        assertEquals(SearchUiState.Loading, viewModel.uiState.value)
    }

    @Test
    fun `fast typing sends a single search for the final query`() = runTest {
        val viewModel = createViewModel()

        listOf("d", "dr", "dra", "drag", "drago", "dragon").forEach { text ->
            viewModel.onQueryChange(text)
            advanceTimeBy(DEBOUNCE_MILLIS - 1)
        }
        advanceUntilIdle()

        assertEquals(listOf("dragon"), repository.searchCalls.map { it.text })
        assertEquals(allResults("dragon", dragons), viewModel.uiState.value)
    }

    @Test
    fun `blank input is idle and never searches`() = runTest {
        val viewModel = createViewModel()

        viewModel.onQueryChange("   ")
        assertEquals(SearchUiState.Idle, viewModel.uiState.value)
        advanceUntilIdle()

        assertEquals(SearchUiState.Idle, viewModel.uiState.value)
        assertTrue(repository.searchCalls.isEmpty())
    }

    @Test
    fun `clearing the field goes back to idle and cancels the pending search`() = runTest {
        val gate = repository.holdSearch("dragon")
        val viewModel = createViewModel()
        viewModel.onQueryChange("dragon")
        passDebounce()

        viewModel.onQueryChange("")

        assertEquals(SearchUiState.Idle, viewModel.uiState.value)
        gate.release()
        advanceUntilIdle()
        assertTrue(gate.wasCancelled)
        assertEquals(SearchUiState.Idle, viewModel.uiState.value)
    }

    @Test
    fun `equivalent queries do not search again`() = runTest {
        val viewModel = createViewModel()
        viewModel.onQueryChange("dragon")
        passDebounce()

        viewModel.onQueryChange("  Dragon ")
        viewModel.onQueryChange("DRAGON")
        advanceUntilIdle()

        assertEquals(1, repository.searchCalls.size)
        assertEquals(allResults("dragon", dragons), viewModel.uiState.value)
        assertEquals("DRAGON", viewModel.query, "the field keeps exactly what was typed")
    }

    @Test
    fun `a search with no matches is empty`() = runTest {
        val viewModel = createViewModel()

        viewModel.onQueryChange("zzz")
        passDebounce()

        assertEquals(SearchUiState.Empty("zzz"), viewModel.uiState.value)
    }

    @Test
    fun `every domain error becomes an error state`() = runTest {
        val errors = listOf(DomainError.Network, DomainError.Server(503), DomainError.NotFound, DomainError.Unknown)
        errors.forEachIndexed { index, error ->
            val text = "query $index"
            repository.setSearchResult(text, DomainResult.Failure(error))
            val viewModel = createViewModel()

            viewModel.onQueryChange(text)
            passDebounce()

            assertEquals(SearchUiState.Error(error), viewModel.uiState.value)
        }
    }

    @Test
    fun `retry runs the same query again without waiting`() = runTest {
        repository.setSearchResult("dragon", DomainResult.Failure(DomainError.Network))
        val viewModel = createViewModel()
        viewModel.onQueryChange("dragon")
        passDebounce()
        assertIs<SearchUiState.Error>(viewModel.uiState.value)
        repository.setSearchResult("dragon", DomainResult.Success(singleSearchPage(dragons)))
        val retriedAt = currentTime

        viewModel.onRetry()
        assertEquals(SearchUiState.Loading, viewModel.uiState.value)
        runCurrent()

        assertEquals(retriedAt, currentTime)
        assertEquals(2, repository.searchCallCount("dragon"))
        assertEquals(allResults("dragon", dragons), viewModel.uiState.value)
    }

    @Test
    fun `the keyboard search action skips the debounce`() = runTest {
        val viewModel = createViewModel()
        viewModel.onQueryChange("dragon")

        viewModel.onSearchAction()
        runCurrent()

        assertEquals(0L, currentTime)
        assertEquals(allResults("dragon", dragons), viewModel.uiState.value)
        advanceUntilIdle()
        assertEquals(1, repository.searchCalls.size, "the debounced search was replaced, not added")
    }

    @Test
    fun `the keyboard search action keeps results already shown`() = runTest {
        val viewModel = createViewModel()
        viewModel.onQueryChange("dragon")
        passDebounce()

        viewModel.onSearchAction()
        advanceUntilIdle()

        assertEquals(1, repository.searchCalls.size)
        assertEquals(allResults("dragon", dragons), viewModel.uiState.value)
    }

    @Test
    fun `the keyboard search action retries a failed search`() = runTest {
        repository.setSearchResult("dragon", DomainResult.Failure(DomainError.Network))
        val viewModel = createViewModel()
        viewModel.onQueryChange("dragon")
        passDebounce()
        repository.setSearchResult("dragon", DomainResult.Success(singleSearchPage(dragons)))

        viewModel.onSearchAction()
        runCurrent()

        assertEquals(allResults("dragon", dragons), viewModel.uiState.value)
    }

    @Test
    fun `loading is emitted before the results`() = runTest {
        val viewModel = createViewModel()

        viewModel.uiState.test {
            assertEquals(SearchUiState.Idle, awaitItem())
            viewModel.onQueryChange("dragon")
            assertEquals(SearchUiState.Loading, awaitItem())
            passDebounce()
            assertEquals(allResults("dragon", dragons), awaitItem())
        }
    }

    @Test
    fun `the query is saved and restored after process death`() = runTest {
        val savedState = SavedStateHandle()
        createViewModel(savedState).onQueryChange("dragon")
        assertEquals("dragon", savedState[QUERY_KEY])

        val restored = createViewModel(SavedStateHandle(mapOf(QUERY_KEY to "dragon")))
        runCurrent()

        assertEquals("dragon", restored.query)
        assertEquals(0L, currentTime, "a restored query is searched without the debounce")
        assertEquals(allResults("dragon", dragons), restored.uiState.value)
    }

    @Test
    fun `clearing the view model cancels the in-flight search`() = runTest {
        val gate = repository.holdSearch("dragon")
        val store = ViewModelStore()
        val viewModel = store.create { createViewModel() }
        viewModel.onQueryChange("dragon")
        passDebounce()
        assertTrue(gate.isWaiting)

        store.clear()
        runCurrent()

        assertTrue(gate.wasCancelled)
    }

    // Pagination

    private val page1 = listOf(sampleArtObjectSummary(id = "P1"), sampleArtObjectSummary(id = "P2"))
    private val page2 = listOf(sampleArtObjectSummary(id = "P3"), sampleArtObjectSummary(id = "P4"))
    private val page3 = listOf(sampleArtObjectSummary(id = "P5"))

    /** Shows the first page of "vase", which has [pages] in all and reports [totalCount] matches. */
    private fun TestScope.showFirstPage(
        pages: List<List<ArtObjectSummary>> = listOf(page1, page2, page3),
        totalCount: Int = 1234,
    ): SearchViewModel {
        repository.setSearchPages("vase", pages, totalCount)
        val viewModel = createViewModel()
        viewModel.onQueryChange("vase")
        passDebounce()
        return viewModel
    }

    private fun SearchViewModel.results() = assertIs<SearchUiState.Results>(uiState.value)

    @Test
    fun `the first page shows the total number of matches and that more can be loaded`() = runTest {
        val viewModel = showFirstPage()

        assertEquals(
            SearchUiState.Results("vase", page1, totalCount = 1234, nextPage = NextPageState.Available),
            viewModel.uiState.value,
        )
        assertEquals(listOf(1), repository.searchedPages("vase"))
    }

    @Test
    fun `reaching the end appends the next page until every page is loaded`() = runTest {
        val viewModel = showFirstPage()

        viewModel.onEndReached()
        assertEquals(NextPageState.Loading, viewModel.results().nextPage, "set in the same call")
        runCurrent()
        assertEquals(page1 + page2, viewModel.results().items)
        assertEquals(NextPageState.Available, viewModel.results().nextPage)

        viewModel.onEndReached()
        runCurrent()

        assertEquals(
            SearchUiState.Results("vase", page1 + page2 + page3, totalCount = 1234, nextPage = NextPageState.AllLoaded),
            viewModel.uiState.value,
        )
        assertEquals(listOf(1, 2, 3), repository.searchedPages("vase"))
    }

    @Test
    fun `reaching the end after the last page requests nothing`() = runTest {
        val viewModel = showFirstPage(pages = listOf(page1))
        assertEquals(NextPageState.AllLoaded, viewModel.results().nextPage)

        viewModel.onEndReached()
        advanceUntilIdle()

        assertEquals(listOf(1), repository.searchedPages("vase"))
        assertEquals(NextPageState.AllLoaded, viewModel.results().nextPage)
    }

    @Test
    fun `repeated end reports while a page loads start a single request`() = runTest {
        val gate = repository.holdSearch("vase", page = 2)
        val viewModel = showFirstPage()

        repeat(5) {
            viewModel.onEndReached()
            runCurrent()
        }
        gate.release()
        advanceUntilIdle()

        assertEquals(listOf(1, 2), repository.searchedPages("vase"))
        assertEquals(page1 + page2, viewModel.results().items)
    }

    @Test
    fun `objects repeated across pages are listed once`() = runTest {
        val repeated = listOf(sampleArtObjectSummary(id = "P2", title = "again"), sampleArtObjectSummary(id = "P3"))
        val viewModel = showFirstPage(pages = listOf(page1, repeated))

        viewModel.onEndReached()
        runCurrent()

        assertEquals(listOf("P1", "P2", "P3"), viewModel.results().items.map { it.id })
        assertEquals(page1[1], viewModel.results().items[1], "the first occurrence is kept")
    }

    @Test
    fun `an empty next page keeps the list and still offers the page after it`() = runTest {
        val viewModel = showFirstPage(pages = listOf(page1, emptyList(), page3))

        viewModel.onEndReached()
        runCurrent()
        assertEquals(page1, viewModel.results().items)
        assertEquals(NextPageState.Available, viewModel.results().nextPage)

        viewModel.onEndReached()
        runCurrent()
        assertEquals(page1 + page3, viewModel.results().items)
    }

    @Test
    fun `the header total is the first page's and does not change while pages are appended`() = runTest {
        val viewModel = showFirstPage(totalCount = 1234)
        repository.setSearchResult("vase", DomainResult.Success(SearchPage(page2, totalCount = 1240, nextPage = 3)), 2)

        viewModel.onEndReached()
        runCurrent()

        assertEquals(1234, viewModel.results().totalCount)
    }

    @Test
    fun `a failed next page keeps the loaded results and ends with an error`() = runTest {
        val viewModel = showFirstPage()
        repository.setSearchResult("vase", DomainResult.Failure(DomainError.Network), page = 2)

        viewModel.onEndReached()
        runCurrent()

        assertEquals(
            SearchUiState.Results(
                "vase",
                page1,
                totalCount = 1234,
                nextPage = NextPageState.Error(DomainError.Network),
            ),
            viewModel.uiState.value,
        )
    }

    @Test
    fun `reaching the end again does not retry a failed page`() = runTest {
        val viewModel = showFirstPage()
        repository.setSearchResult("vase", DomainResult.Failure(DomainError.Server(503)), page = 2)
        viewModel.onEndReached()
        runCurrent()

        repeat(3) { viewModel.onEndReached() }
        advanceUntilIdle()

        assertEquals(listOf(1, 2), repository.searchedPages("vase"))
        assertEquals(NextPageState.Error(DomainError.Server(503)), viewModel.results().nextPage)
    }

    @Test
    fun `retrying a failed next page asks for the same page and appends it`() = runTest {
        val viewModel = showFirstPage()
        repository.setSearchResult("vase", DomainResult.Failure(DomainError.Network), page = 2)
        viewModel.onEndReached()
        runCurrent()
        repository.setSearchPages("vase", listOf(page1, page2, page3), totalCount = 1234)

        viewModel.onRetryNextPage()
        assertEquals(NextPageState.Loading, viewModel.results().nextPage)
        runCurrent()

        assertEquals(listOf(1, 2, 2), repository.searchedPages("vase"))
        assertEquals(page1 + page2, viewModel.results().items)
        assertEquals(NextPageState.Available, viewModel.results().nextPage)
    }

    @Test
    fun `retrying the next page does nothing unless it failed`() = runTest {
        val viewModel = showFirstPage()

        viewModel.onRetryNextPage()
        advanceUntilIdle()

        assertEquals(listOf(1), repository.searchedPages("vase"))
        assertEquals(NextPageState.Available, viewModel.results().nextPage)
    }

    @Test
    fun `a new query cancels an in-flight next page and never appends it`() = runTest {
        val gate = repository.holdSearch("vase", page = 2)
        val viewModel = showFirstPage()
        viewModel.onEndReached()
        runCurrent()
        assertTrue(gate.isWaiting)

        viewModel.uiState.test {
            assertEquals(NextPageState.Loading, assertIs<SearchUiState.Results>(awaitItem()).nextPage)

            viewModel.onQueryChange("dragon")
            assertEquals(SearchUiState.Loading, awaitItem())
            runCurrent()
            assertTrue(gate.wasCancelled, "cancelled before the new search's debounce elapses")
            passDebounce()
            assertEquals(allResults("dragon", dragons), awaitItem())

            gate.release()
            advanceUntilIdle()
            expectNoEvents()
        }
        assertEquals(listOf(1, 2), repository.searchedPages("vase"))
    }

    @Test
    fun `a next page that ignores cancellation is never appended to a newer query`() = runTest {
        val repository = CancellationIgnoringRepository()
        val viewModel = SearchViewModel(SearchObjectsUseCase(repository), SavedStateHandle())
        viewModel.onQueryChange("a")
        passDebounce()
        repository.release("a")
        runCurrent()
        viewModel.onEndReached()
        runCurrent()
        assertEquals(listOf("a", "a#2"), repository.calls)

        viewModel.onQueryChange("ab")
        passDebounce()
        repository.release("ab")
        runCurrent()
        // The page for "a" was cancelled, yet it returns normally.
        repository.release("a#2")
        advanceUntilIdle()

        assertEquals(listOf("a#2"), repository.completedAfterCancellation)
        assertEquals(allResults("ab", resultsAb), viewModel.uiState.value)
    }

    @Test
    fun `returning to the same query after a change starts again from the first page`() = runTest {
        val gate = repository.holdSearch("vase", page = 2)
        val viewModel = showFirstPage()
        viewModel.onEndReached()
        runCurrent()

        viewModel.onQueryChange("vases")
        viewModel.onQueryChange("vase")
        gate.release()
        passDebounce()

        assertTrue(gate.wasCancelled)
        assertEquals(
            SearchUiState.Results("vase", page1, totalCount = 1234, nextPage = NextPageState.Available),
            viewModel.uiState.value,
        )
        assertEquals(listOf(1, 2, 1), repository.searchedPages("vase"))
    }

    @Test
    fun `clearing the field cancels an in-flight next page`() = runTest {
        val gate = repository.holdSearch("vase", page = 2)
        val viewModel = showFirstPage()
        viewModel.onEndReached()
        runCurrent()

        viewModel.onQueryChange("")
        gate.release()
        advanceUntilIdle()

        assertTrue(gate.wasCancelled)
        assertEquals(SearchUiState.Idle, viewModel.uiState.value)
        viewModel.onEndReached()
        viewModel.onRetryNextPage()
        advanceUntilIdle()
        assertEquals(listOf(1, 2), repository.searchedPages("vase"), "nothing to load while idle")
    }

    @Test
    fun `retrying the search during a next page load starts again from the first page`() = runTest {
        val gate = repository.holdSearch("vase", page = 2)
        val viewModel = showFirstPage()
        viewModel.onEndReached()
        runCurrent()

        viewModel.onRetry()
        runCurrent()
        gate.release()
        advanceUntilIdle()

        assertTrue(gate.wasCancelled)
        assertEquals(page1, viewModel.results().items)
        assertEquals(NextPageState.Available, viewModel.results().nextPage)
        assertEquals(listOf(1, 2, 1), repository.searchedPages("vase"))
    }

    @Test
    fun `after process death the saved query is searched again from the first page only`() = runTest {
        repository.setSearchPages("vase", listOf(page1, page2, page3), totalCount = 1234)

        val restored = createViewModel(SavedStateHandle(mapOf(QUERY_KEY to "vase")))
        runCurrent()

        assertEquals(
            SearchUiState.Results("vase", page1, totalCount = 1234, nextPage = NextPageState.Available),
            restored.uiState.value,
        )
        assertEquals(listOf(1), repository.searchedPages("vase"))
    }

    @Test
    fun `clearing the view model cancels an in-flight next page`() = runTest {
        repository.setSearchPages("vase", listOf(page1, page2), totalCount = 4)
        val gate = repository.holdSearch("vase", page = 2)
        val store = ViewModelStore()
        val viewModel = store.create { createViewModel() }
        viewModel.onQueryChange("vase")
        passDebounce()
        viewModel.onEndReached()
        runCurrent()
        assertTrue(gate.isWaiting)

        store.clear()
        runCurrent()

        assertTrue(gate.wasCancelled)
    }

    /**
     * A repository that breaks the cancellation contract on purpose: each call (named by its
     * query, plus "#page" after the first page) waits in a NonCancellable block until released, then returns its results normally even when its
     * caller was cancelled in the meantime.
     */
    private inner class CancellationIgnoringRepository : CatalogRepository {
        private val gates = mutableMapOf<String, CompletableDeferred<Unit>>()
        val calls = mutableListOf<String>()
        val completedAfterCancellation = mutableListOf<String>()

        fun release(query: String) {
            gates.getOrPut(query) { CompletableDeferred() }.complete(Unit)
        }

        override suspend fun search(query: SearchQuery, page: Int): DomainResult<SearchPage> {
            val call = if (page == SearchPage.FIRST_PAGE) query.text else "${query.text}#$page"
            calls += call
            withContext(NonCancellable) { gates.getOrPut(call) { CompletableDeferred() }.await() }
            if (!currentCoroutineContext().isActive) completedAfterCancellation += call
            val items = when (query.text) {
                "a" -> if (page == SearchPage.FIRST_PAGE) resultsA else listOf(sampleArtObjectSummary(id = "O9"))
                else -> resultsAb
            }
            // "a" has a second page, so a next-page request can be left in flight.
            val nextPage = if (query.text == "a" && page == SearchPage.FIRST_PAGE) 2 else null
            val totalCount = if (query.text == "a") 2 else items.size
            return DomainResult.Success(SearchPage(items, totalCount, nextPage))
        }

        override suspend fun getObjectDetail(id: String): DomainResult<ArtObjectDetail> = error("Not used")
    }
}
