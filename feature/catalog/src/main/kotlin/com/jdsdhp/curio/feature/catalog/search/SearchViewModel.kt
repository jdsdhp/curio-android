package com.jdsdhp.curio.feature.catalog.search

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.jdsdhp.curio.core.domain.model.SearchPage
import com.jdsdhp.curio.core.domain.model.SearchQuery
import com.jdsdhp.curio.core.domain.model.fold
import com.jdsdhp.curio.core.domain.usecase.SearchObjectsUseCase
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * State holder of the search screen.
 *
 * Two pieces of state are kept apart on purpose:
 * - [query] is the value of the text field. It is Compose snapshot state written synchronously on
 *   every keystroke, so the field never lags behind the keyboard (a `StateFlow` collected by the
 *   UI would apply each character asynchronously and can make the cursor jump). It is saved in
 *   the [SavedStateHandle] so it survives process death.
 * - [uiState] is the outcome of the search for that text, with every page loaded so far.
 *   Pages are not saved: after process death the saved query is searched again from the first
 *   page.
 *
 * ## Strict cancellation
 * A new query must never let a previous search publish its results. A `debounce` followed by
 * `flatMapLatest` is not enough: during the debounce window the previous request is still running
 * and could still complete. Instead, every change of the normalised query, in the same call that
 * receives the keystroke:
 * 1. cancels the in-flight request, whether it loads a first page or a next page, and
 * 2. replaces the state with [SearchUiState.Loading] (or [SearchUiState.Idle] for blank input),
 *
 * and only then starts a new job that waits [DEBOUNCE_MILLIS] before calling the use case. All of
 * this runs on the main thread (`viewModelScope`). Before writing its outcome, a request checks
 * that its job is still active and that its query is still the active one, so a superseded
 * request can never write [uiState], even if the use case returns normally after being
 * cancelled. The screen therefore never shows results for a query other than the current one,
 * not even for a single frame, and a page of a previous query is never appended to the current
 * list.
 *
 * ## Pagination
 * There is a single request slot, [requestJob]: at most one request, first page or next page, is
 * in flight at any time. The screen reports [onEndReached] as the user scrolls near the end of
 * the list; the next page is requested only when [NextPageState.Available], so repeated reports
 * never start a second request. A failed next page keeps the loaded results and waits for
 * [onRetryNextPage], which asks for the same page again. Appended items whose id is already in
 * the list are dropped, so ids stay unique even if the museum repeats an object across pages.
 *
 * Inputs that normalise to the same query (case and spacing, see [SearchQuery]) do not start a
 * new search.
 */
class SearchViewModel(
    private val searchObjects: SearchObjectsUseCase,
    private val savedStateHandle: SavedStateHandle,
) : ViewModel() {

    /** Current text of the search field, exactly as typed. */
    var query: String by mutableStateOf(savedStateHandle[QUERY_KEY] ?: "")
        private set

    private val mutableUiState = MutableStateFlow<SearchUiState>(SearchUiState.Idle)

    /** Outcome of the search for the current query. */
    val uiState: StateFlow<SearchUiState> = mutableUiState.asStateFlow()

    /** The query the current [uiState] belongs to, or `null` when there is nothing to search. */
    private var activeQuery: SearchQuery? = SearchQuery.from(query)

    /** The one request in flight, for a first page or a next page; replaced, never doubled. */
    private var requestJob: Job? = null
    private var awaitingDebounce = false

    /** Number of the page to append next for [activeQuery], or `null` when there is none. */
    private var nextPage: Int? = null

    init {
        // A query restored from saved state was already settled: search for it straight away.
        startSearch(debounce = false)
    }

    /** The user edited the search field. */
    fun onQueryChange(text: String) {
        query = text
        savedStateHandle[QUERY_KEY] = text
        val normalised = SearchQuery.from(text)
        if (normalised?.cacheKey == activeQuery?.cacheKey) return
        activeQuery = normalised
        startSearch(debounce = true)
    }

    /**
     * The user pressed the keyboard's search action: a search waiting for the debounce starts now,
     * and a failed one is retried. Results already on screen are kept as they are.
     */
    fun onSearchAction() {
        if (awaitingDebounce || mutableUiState.value is SearchUiState.Error) {
            startSearch(debounce = false)
        }
    }

    /** Runs the search for the current query again from the first page, even though the query did not change. */
    fun onRetry() {
        startSearch(debounce = false)
    }

    /**
     * The user scrolled near the end of the results: the next page is loaded if there is one and
     * nothing is loading. Safe to call repeatedly; a failed page is only retried by [onRetryNextPage].
     */
    fun onEndReached() {
        val results = mutableUiState.value as? SearchUiState.Results ?: return
        if (results.nextPage == NextPageState.Available) loadNextPage(results)
    }

    /** Asks again for the next page that failed, keeping the results already loaded. */
    fun onRetryNextPage() {
        val results = mutableUiState.value as? SearchUiState.Results ?: return
        if (results.nextPage is NextPageState.Error) loadNextPage(results)
    }

    private fun startSearch(debounce: Boolean) {
        requestJob?.cancel()
        requestJob = null
        nextPage = null
        val target = activeQuery
        if (target == null) {
            awaitingDebounce = false
            mutableUiState.value = SearchUiState.Idle
            return
        }
        mutableUiState.value = SearchUiState.Loading
        awaitingDebounce = debounce
        requestJob = viewModelScope.launch {
            if (debounce) {
                delay(DEBOUNCE_MILLIS)
                awaitingDebounce = false
            }
            val result = searchObjects(target.text)
            // Do not rely on the callee honouring cancellation: a call that ignores it (for
            // example one that suspends in a NonCancellable block) still returns normally after
            // its caller was cancelled. A superseded search stops here instead of publishing.
            ensureActive()
            if (target.cacheKey != activeQuery?.cacheKey) return@launch
            mutableUiState.value = result.fold(
                onSuccess = { page ->
                    nextPage = page.nextPage
                    if (page.items.isEmpty()) {
                        SearchUiState.Empty(target.text)
                    } else {
                        SearchUiState.Results(
                            query = target.text,
                            items = page.items.distinctBy { it.id },
                            totalCount = page.totalCount,
                            nextPage = page.nextPageState(),
                        )
                    }
                },
                onFailure = { error -> SearchUiState.Error(error) },
            )
        }
    }

    private fun loadNextPage(results: SearchUiState.Results) {
        val target = activeQuery ?: return
        val page = nextPage ?: return
        // Available and Error both mean no request is running; this only guards the invariant.
        if (requestJob?.isActive == true) return
        mutableUiState.value = results.copy(nextPage = NextPageState.Loading)
        requestJob = viewModelScope.launch {
            val result = searchObjects(target.text, page)
            // Same guard as the first page: a page of a superseded query is never appended.
            ensureActive()
            if (target.cacheKey != activeQuery?.cacheKey) return@launch
            val current = mutableUiState.value as? SearchUiState.Results ?: return@launch
            mutableUiState.value = result.fold(
                onSuccess = { next ->
                    nextPage = next.nextPage
                    current.copy(
                        // The total is kept from the first page, so the header does not change
                        // (or get announced again) while the list grows.
                        items = (current.items + next.items).distinctBy { it.id },
                        nextPage = next.nextPageState(),
                    )
                },
                onFailure = { error -> current.copy(nextPage = NextPageState.Error(error)) },
            )
        }
    }

    private fun SearchPage.nextPageState(): NextPageState =
        if (nextPage == null) NextPageState.AllLoaded else NextPageState.Available

    internal companion object {
        /** Pause after the last keystroke before a search is sent. */
        const val DEBOUNCE_MILLIS = 300L

        /** [SavedStateHandle] key of the search field text. */
        const val QUERY_KEY = "query"
    }
}
