package com.jdsdhp.curio.feature.catalog.search

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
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
 * - [uiState] is the outcome of the search for that text.
 *
 * ## Strict cancellation
 * A new query must never let a previous search publish its results. A `debounce` followed by
 * `flatMapLatest` is not enough: during the debounce window the previous request is still running
 * and could still complete. Instead, every change of the normalised query, in the same call that
 * receives the keystroke:
 * 1. cancels the in-flight search job, and
 * 2. replaces the state with [SearchUiState.Loading] (or [SearchUiState.Idle] for blank input),
 *
 * and only then starts a new job that waits [DEBOUNCE_MILLIS] before calling the use case. All of
 * this runs on the main thread (`viewModelScope`). Before writing its outcome, a search checks
 * that its job is still active and that its query is still the active one, so a superseded
 * search can never write [uiState], even if the use case returns normally after being
 * cancelled. The screen therefore never shows results for a query other than the current one,
 * not even for a single frame.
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
    private var searchJob: Job? = null
    private var awaitingDebounce = false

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

    /** Runs the search for the current query again, even though the query did not change. */
    fun onRetry() {
        startSearch(debounce = false)
    }

    private fun startSearch(debounce: Boolean) {
        searchJob?.cancel()
        searchJob = null
        val target = activeQuery
        if (target == null) {
            awaitingDebounce = false
            mutableUiState.value = SearchUiState.Idle
            return
        }
        mutableUiState.value = SearchUiState.Loading
        awaitingDebounce = debounce
        searchJob = viewModelScope.launch {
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
                    if (page.items.isEmpty()) {
                        SearchUiState.Empty(target.text)
                    } else {
                        SearchUiState.Results(target.text, page.items)
                    }
                },
                onFailure = { error -> SearchUiState.Error(error) },
            )
        }
    }

    internal companion object {
        /** Pause after the last keystroke before a search is sent. */
        const val DEBOUNCE_MILLIS = 300L

        /** [SavedStateHandle] key of the search field text. */
        const val QUERY_KEY = "query"
    }
}
