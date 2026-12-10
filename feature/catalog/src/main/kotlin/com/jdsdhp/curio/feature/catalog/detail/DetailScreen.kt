package com.jdsdhp.curio.feature.catalog.detail

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.jdsdhp.curio.core.designsystem.component.CurioTopAppBar
import com.jdsdhp.curio.core.designsystem.component.DetailHeader
import com.jdsdhp.curio.core.designsystem.component.MetadataRow
import com.jdsdhp.curio.core.designsystem.component.MetadataSection
import com.jdsdhp.curio.core.designsystem.component.StatusMessage
import com.jdsdhp.curio.core.designsystem.icon.CurioIcons
import com.jdsdhp.curio.core.designsystem.theme.CurioTheme
import com.jdsdhp.curio.core.domain.model.ArtObjectDetail
import com.jdsdhp.curio.feature.catalog.R
import com.jdsdhp.curio.feature.catalog.common.ErrorStatus
import com.jdsdhp.curio.feature.catalog.common.categoriesLine
import com.jdsdhp.curio.feature.catalog.common.dimensionsLines
import com.jdsdhp.curio.feature.catalog.common.displayTitle
import com.jdsdhp.curio.feature.catalog.common.headerSubtitle
import com.jdsdhp.curio.feature.catalog.common.isOpenableLink
import com.jdsdhp.curio.feature.catalog.common.makersLines
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

/**
 * The detail screen of the object [objectId], wired to its [DetailViewModel]. The ViewModel is
 * scoped to the current navigation entry, so it is created when the screen is opened and cleared,
 * cancelling any pending load, when the screen leaves the back stack.
 */
@Composable
fun DetailRoute(
    objectId: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: DetailViewModel = koinViewModel(key = objectId) { parametersOf(objectId) },
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    DetailScreen(uiState = uiState, onBack = onBack, onRetry = viewModel::onRetry, modifier = modifier)
}

/** The detail screen of one object. Stateless, so every state can be previewed and tested on its own. */
@Composable
internal fun DetailScreen(
    uiState: DetailUiState,
    onBack: () -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier,
        topBar = { CurioTopAppBar(title = stringResource(R.string.catalog_detail_title), onBack = onBack) },
        containerColor = CurioTheme.colorScheme.background,
    ) { innerPadding ->
        val contentModifier = Modifier
            .fillMaxSize()
            .padding(innerPadding)
        when (uiState) {
            DetailUiState.Loading -> Loading(contentModifier)

            is DetailUiState.Content -> DetailContent(uiState.detail, contentModifier)

            DetailUiState.NotFound -> Column(contentModifier.verticalScroll(rememberScrollState())) {
                StatusMessage(
                    title = stringResource(R.string.catalog_detail_not_found_title),
                    body = stringResource(R.string.catalog_detail_not_found_body),
                    icon = CurioIcons.SearchOff,
                    actionLabel = stringResource(R.string.catalog_detail_back_to_search),
                    onAction = onBack,
                )
            }

            is DetailUiState.Error -> Column(contentModifier.verticalScroll(rememberScrollState())) {
                ErrorStatus(error = uiState.error, onRetry = onRetry)
            }
        }
    }
}

@Composable
private fun Loading(modifier: Modifier = Modifier) {
    val description = stringResource(R.string.catalog_detail_loading)
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        CircularProgressIndicator(
            modifier = Modifier.semantics {
                contentDescription = description
                liveRegion = LiveRegionMode.Polite
            },
        )
    }
}

/**
 * Everything known about the object, in reading order: image and title, the facts as label and
 * value rows (rows without a value are not drawn), the description, the link to the museum's
 * page and the attribution the museum asks for.
 */
@Composable
private fun DetailContent(detail: ArtObjectDetail, modifier: Modifier = Modifier) {
    val spacing = CurioTheme.spacing
    Column(
        modifier = modifier.verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(spacing.l),
    ) {
        DetailHeader(
            title = displayTitle(detail.title, detail.objectType, stringResource(R.string.catalog_untitled_object)),
            // The photograph shows the titled object and nothing more, so it is decorative.
            imageUrl = detail.imageUrl,
            subtitle = detail.headerSubtitle(),
        )
        MetadataSection(title = stringResource(R.string.catalog_detail_section_details)) {
            MetadataRow(
                label = pluralStringResource(R.plurals.catalog_detail_label_makers, detail.makers.size),
                value = makersLines(detail.makers),
            )
            MetadataRow(stringResource(R.string.catalog_detail_label_date), detail.productionDate)
            MetadataRow(stringResource(R.string.catalog_detail_label_place), detail.placeOfOrigin)
            MetadataRow(stringResource(R.string.catalog_detail_label_materials), detail.materialsAndTechniques)
            MetadataRow(stringResource(R.string.catalog_detail_label_dimensions), dimensionsLines(detail.dimensions))
            MetadataRow(stringResource(R.string.catalog_detail_label_categories), categoriesLine(detail.categories))
            MetadataRow(stringResource(R.string.catalog_detail_label_credit), detail.creditLine)
            MetadataRow(stringResource(R.string.catalog_detail_label_number), detail.id)
        }
        detail.description?.takeIf { it.isNotBlank() }?.let { description ->
            MetadataSection(title = stringResource(R.string.catalog_detail_section_description)) {
                Text(
                    text = description,
                    modifier = Modifier.padding(vertical = spacing.s),
                    style = CurioTheme.typography.bodyLarge,
                    color = CurioTheme.colorScheme.onSurface,
                )
            }
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = spacing.m, end = spacing.m, bottom = spacing.l),
            verticalArrangement = Arrangement.spacedBy(spacing.m),
        ) {
            if (isOpenableLink(detail.collectionPageUrl)) {
                MuseumPageButton(detail.collectionPageUrl)
            }
            Text(
                text = stringResource(R.string.catalog_detail_attribution),
                style = CurioTheme.typography.bodySmall,
                color = CurioTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/** Opens the object's page in the browser. Nothing happens when no app can open web links. */
@Composable
private fun MuseumPageButton(url: String) {
    val uriHandler = LocalUriHandler.current
    OutlinedButton(
        onClick = {
            try {
                uriHandler.openUri(url)
            } catch (_: IllegalArgumentException) {
                // No browser installed: there is nothing else the app could open the page with.
            }
        },
    ) {
        Text(text = stringResource(R.string.catalog_detail_open_website))
    }
}
