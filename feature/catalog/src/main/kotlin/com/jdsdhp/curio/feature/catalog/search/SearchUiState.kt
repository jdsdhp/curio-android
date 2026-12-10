package com.jdsdhp.curio.feature.catalog.search

import com.jdsdhp.curio.core.domain.model.ArtObjectSummary
import com.jdsdhp.curio.core.domain.model.DomainError

/**
 * What the results area of the search screen shows.
 *
 * The text typed in the search field is not part of this state: it lives in
 * [SearchViewModel.query] so that typing is never held back by the search pipeline.
 */
sealed interface SearchUiState {
    /** Nothing to search for: the field is empty or blank. */
    data object Idle : SearchUiState

    /** A search for the current query is waiting for the debounce or for the response. */
    data object Loading : SearchUiState

    /** The objects matching [query], never empty. */
    data class Results(
        /** The normalised query these results belong to. */
        val query: String,
        /** Matching objects, in the order the museum ranks them. */
        val items: List<ArtObjectSummary>,
    ) : SearchUiState

    /** The search for [query] completed and matched nothing. */
    data class Empty(
        /** The normalised query that matched nothing. */
        val query: String,
    ) : SearchUiState

    /** The search failed because of [error]; it can be retried. */
    data class Error(
        /** Why the search failed, used to pick the message shown to the user. */
        val error: DomainError,
    ) : SearchUiState
}
