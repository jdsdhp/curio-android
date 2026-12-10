package com.jdsdhp.curio.feature.catalog.preview

import androidx.compose.runtime.Composable
import com.jdsdhp.curio.core.designsystem.preview.CurioPreviews
import com.jdsdhp.curio.core.domain.model.DomainError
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
    uiState = SearchUiState.Results(PreviewObjects.QUERY, PreviewObjects.results),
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
