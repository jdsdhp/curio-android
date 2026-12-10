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
            assertEquals(SearchUiState.Results("ab", resultsAb), awaitItem())

            gateA.release()
            advanceUntilIdle()
            expectNoEvents()
        }

        assertTrue(gateA.wasCancelled, "the search for \"a\" was cancelled")
        assertEquals(1, repository.searchCallCount("a"))
        assertEquals(SearchUiState.Results("ab", resultsAb), viewModel.uiState.value)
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
        assertEquals(SearchUiState.Results("ab", resultsAb), viewModel.uiState.value)

        // The call for "a" was cancelled, yet it returns its results normally.
        repository.release("a")
        advanceUntilIdle()

        assertEquals(listOf("a"), repository.completedAfterCancellation)
        assertEquals(SearchUiState.Results("ab", resultsAb), viewModel.uiState.value)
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
        assertEquals(SearchUiState.Results("a", resultsA), viewModel.uiState.value)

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
        assertEquals(SearchUiState.Results("dragon", dragons), viewModel.uiState.value)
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
        assertEquals(SearchUiState.Results("dragon", dragons), viewModel.uiState.value)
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
        assertEquals(SearchUiState.Results("dragon", dragons), viewModel.uiState.value)
    }

    @Test
    fun `the keyboard search action skips the debounce`() = runTest {
        val viewModel = createViewModel()
        viewModel.onQueryChange("dragon")

        viewModel.onSearchAction()
        runCurrent()

        assertEquals(0L, currentTime)
        assertEquals(SearchUiState.Results("dragon", dragons), viewModel.uiState.value)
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
        assertEquals(SearchUiState.Results("dragon", dragons), viewModel.uiState.value)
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

        assertEquals(SearchUiState.Results("dragon", dragons), viewModel.uiState.value)
    }

    @Test
    fun `loading is emitted before the results`() = runTest {
        val viewModel = createViewModel()

        viewModel.uiState.test {
            assertEquals(SearchUiState.Idle, awaitItem())
            viewModel.onQueryChange("dragon")
            assertEquals(SearchUiState.Loading, awaitItem())
            passDebounce()
            assertEquals(SearchUiState.Results("dragon", dragons), awaitItem())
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
        assertEquals(SearchUiState.Results("dragon", dragons), restored.uiState.value)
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

    /**
     * A repository that breaks the cancellation contract on purpose: each call waits in a
     * NonCancellable block until released, then returns its results normally even when its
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
            calls += query.text
            withContext(NonCancellable) { gates.getOrPut(query.text) { CompletableDeferred() }.await() }
            if (!currentCoroutineContext().isActive) completedAfterCancellation += query.text
            return DomainResult.Success(singleSearchPage(if (query.text == "a") resultsA else resultsAb))
        }

        override suspend fun getObjectDetail(id: String): DomainResult<ArtObjectDetail> = error("Not used")
    }
}
