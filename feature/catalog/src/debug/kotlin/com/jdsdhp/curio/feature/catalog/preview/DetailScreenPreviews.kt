package com.jdsdhp.curio.feature.catalog.preview

import androidx.compose.runtime.Composable
import com.jdsdhp.curio.core.designsystem.preview.CurioPreviews
import com.jdsdhp.curio.core.domain.model.DomainError
import com.jdsdhp.curio.feature.catalog.detail.DetailScreen
import com.jdsdhp.curio.feature.catalog.detail.DetailUiState

@Composable
private fun DetailScreenPreview(uiState: DetailUiState) = CatalogPreviewTheme {
    DetailScreen(uiState = uiState, onBack = {}, onRetry = {})
}

@CurioPreviews
@Composable
internal fun DetailLoadingPreview() = DetailScreenPreview(DetailUiState.Loading)

@CurioPreviews
@Composable
internal fun DetailContentPreview() = DetailScreenPreview(DetailUiState.Content(PreviewObjects.dragonRobe))

@CurioPreviews
@Composable
internal fun DetailSparseContentPreview() = DetailScreenPreview(DetailUiState.Content(PreviewObjects.sparseTeapot))

@CurioPreviews
@Composable
internal fun DetailNotFoundPreview() = DetailScreenPreview(DetailUiState.NotFound)

@CurioPreviews
@Composable
internal fun DetailErrorPreview() = DetailScreenPreview(DetailUiState.Error(DomainError.Server(503)))
