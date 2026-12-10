package com.jdsdhp.curio.feature.catalog.preview

import androidx.compose.runtime.Composable
import com.jdsdhp.curio.core.designsystem.preview.CurioPreviews
import com.jdsdhp.curio.core.domain.model.DomainError
import com.jdsdhp.curio.feature.catalog.search.NextPageState
import com.jdsdhp.curio.feature.catalog.search.SearchScreen
import com.jdsdhp.curio.feature.catalog.search.SearchUiState

@Composable
private fun SearchScreenPreview(query: String, uiState: SearchUiState) = CatalogPreviewTheme {
    SearchScreen(
        query = query,
        uiState = uiState,
        onQueryChange = {},
        onSearchAction = {},
        onRetry = {},
        onEndReached = {},
        onRetryNextPage = {},
        onObjectClick = {},
    )
}

@CurioPreviews
@Composable
internal fun SearchIdlePreview() = SearchScreenPreview(query = "", uiState = SearchUiState.Idle)

@CurioPreviews
@Composable
internal fun SearchLoadingPreview() = SearchScreenPreview(query = PreviewObjects.QUERY, uiState = SearchUiState.Loading)

@CurioPreviews
@Composable
internal fun SearchResultsPreview() = SearchScreenPreview(
    query = PreviewObjects.QUERY,
    uiState = SearchUiState.Results(
        query = PreviewObjects.QUERY,
        items = PreviewObjects.results,
        totalCount = PreviewObjects.results.size,
        nextPage = NextPageState.AllLoaded,
    ),
)

/**
 * Two results of many, with the next page loading below them. The total stays under 1000 so the
 * count has no grouping separator, whose glyph would depend on the locale's number format.
 */
@CurioPreviews
@Composable
internal fun SearchLoadingMorePreview() = SearchScreenPreview(
    query = PreviewObjects.QUERY,
    uiState = SearchUiState.Results(
        query = PreviewObjects.QUERY,
        items = PreviewObjects.results.take(2),
        totalCount = PreviewObjects.PAGED_TOTAL,
        nextPage = NextPageState.Loading,
    ),
)

/** Two results of many, and the next page failed because the device went offline. */
@CurioPreviews
@Composable
internal fun SearchNextPageErrorPreview() = SearchScreenPreview(
    query = PreviewObjects.QUERY,
    uiState = SearchUiState.Results(
        query = PreviewObjects.QUERY,
        items = PreviewObjects.results.take(2),
        totalCount = PreviewObjects.PAGED_TOTAL,
        nextPage = NextPageState.Error(DomainError.Network),
    ),
)

@CurioPreviews
@Composable
internal fun SearchEmptyPreview() = SearchScreenPreview(query = "zzxq", uiState = SearchUiState.Empty("zzxq"))

@CurioPreviews
@Composable
internal fun SearchOfflinePreview() = SearchScreenPreview(
    query = PreviewObjects.QUERY,
    uiState = SearchUiState.Error(DomainError.Network),
)
