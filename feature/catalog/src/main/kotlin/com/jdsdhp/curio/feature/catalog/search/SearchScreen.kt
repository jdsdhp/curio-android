package com.jdsdhp.curio.feature.catalog.search

import android.icu.text.NumberFormat
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.jdsdhp.curio.core.designsystem.component.CurioSearchField
import com.jdsdhp.curio.core.designsystem.component.CurioTopAppBar
import com.jdsdhp.curio.core.designsystem.component.ObjectCard
import com.jdsdhp.curio.core.designsystem.component.SkeletonList
import com.jdsdhp.curio.core.designsystem.component.StatusMessage
import com.jdsdhp.curio.core.designsystem.icon.CurioIcons
import com.jdsdhp.curio.core.designsystem.theme.CurioTheme
import com.jdsdhp.curio.core.domain.model.ArtObjectSummary
import com.jdsdhp.curio.feature.catalog.R
import com.jdsdhp.curio.feature.catalog.common.ErrorStatus
import com.jdsdhp.curio.feature.catalog.common.displayTitle
import com.jdsdhp.curio.feature.catalog.common.makerAndPlaceLine
import kotlinx.coroutines.flow.filter
import org.koin.compose.viewmodel.koinViewModel

/**
 * The search screen wired to its [SearchViewModel], which Koin scopes to the current navigation
 * entry. [onObjectClick] receives the id of the tapped object.
 */
@Composable
fun SearchRoute(
    onObjectClick: (objectId: String) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: SearchViewModel = koinViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    SearchScreen(
        query = viewModel.query,
        uiState = uiState,
        onQueryChange = viewModel::onQueryChange,
        onSearchAction = viewModel::onSearchAction,
        onRetry = viewModel::onRetry,
        onEndReached = viewModel::onEndReached,
        onRetryNextPage = viewModel::onRetryNextPage,
        onObjectClick = onObjectClick,
        modifier = modifier,
    )
}

/**
 * The search screen: a search field above the outcome of the search. Stateless, so every state
 * can be previewed and tested on its own.
 *
 * Paging is not decided here: the screen only reports [onEndReached] when the user scrolls near
 * the end of results that have more to load, and [onRetryNextPage] when they retry a page that
 * failed.
 */
@Composable
internal fun SearchScreen(
    query: String,
    uiState: SearchUiState,
    onQueryChange: (String) -> Unit,
    onSearchAction: () -> Unit,
    onRetry: () -> Unit,
    onEndReached: () -> Unit,
    onRetryNextPage: () -> Unit,
    onObjectClick: (objectId: String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = CurioTheme.spacing
    Scaffold(
        modifier = modifier,
        topBar = { CurioTopAppBar(title = stringResource(R.string.catalog_search_title)) },
        containerColor = CurioTheme.colorScheme.background,
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding)
                .imePadding(),
        ) {
            CurioSearchField(
                query = query,
                onQueryChange = onQueryChange,
                onSearch = { onSearchAction() },
                modifier = Modifier.padding(horizontal = spacing.m, vertical = spacing.s),
            )
            val contentModifier = Modifier.fillMaxWidth().weight(1f)
            when (uiState) {
                SearchUiState.Idle -> ScrollableStatus(contentModifier) {
                    StatusMessage(
                        title = stringResource(R.string.catalog_search_idle_title),
                        body = stringResource(R.string.catalog_search_idle_body),
                        icon = CurioIcons.Search,
                    )
                }

                SearchUiState.Loading -> SkeletonList(
                    modifier = contentModifier.padding(horizontal = spacing.m, vertical = spacing.s),
                )

                is SearchUiState.Results -> key(uiState.query) {
                    ResultList(
                        results = uiState,
                        onEndReached = onEndReached,
                        onRetryNextPage = onRetryNextPage,
                        onObjectClick = onObjectClick,
                        modifier = contentModifier,
                    )
                }

                is SearchUiState.Empty -> ScrollableStatus(contentModifier) {
                    StatusMessage(
                        title = stringResource(R.string.catalog_search_empty_title),
                        body = stringResource(R.string.catalog_search_empty_body, bidiIsolated(uiState.query)),
                        icon = CurioIcons.SearchOff,
                    )
                }

                is SearchUiState.Error -> ScrollableStatus(contentModifier) {
                    ErrorStatus(error = uiState.error, onRetry = onRetry)
                }
            }
        }
    }
}

/**
 * The results, headed by the total number of matches and ended by the state of the next page.
 * The list state is remembered (and saved) per query, so a new search starts at the top while
 * appending a page, rotating or coming back from the detail screen keeps the scroll position.
 */
@Composable
private fun ResultList(
    results: SearchUiState.Results,
    onEndReached: () -> Unit,
    onRetryNextPage: () -> Unit,
    onObjectClick: (objectId: String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = CurioTheme.spacing
    val untitled = stringResource(R.string.catalog_untitled_object)
    val listState = rememberLazyListState()
    if (results.nextPage == NextPageState.Available) {
        // Only composed while a page can be requested: when the state comes back to Available
        // after a load, the effect starts again and re-checks the position, so a page that added
        // little (or nothing) is followed by the next one while the end is still in view.
        ReportEndReached(listState, onEndReached)
    }
    LazyColumn(
        modifier = modifier,
        state = listState,
        contentPadding = PaddingValues(start = spacing.m, end = spacing.m, top = spacing.s, bottom = spacing.l),
        verticalArrangement = Arrangement.spacedBy(spacing.s),
    ) {
        item(key = RESULT_COUNT_KEY, contentType = RESULT_COUNT_KEY) {
            Text(
                text = pluralStringResource(
                    R.plurals.catalog_search_result_count,
                    results.totalCount,
                    formatCount(results.totalCount),
                    bidiIsolated(results.query),
                ),
                // Announced politely each time a search completes, and a heading to jump to the
                // list. Appending a page does not change it, so it is not announced again.
                modifier = Modifier.semantics {
                    heading()
                    liveRegion = LiveRegionMode.Polite
                },
                style = CurioTheme.typography.labelLarge,
                color = CurioTheme.colorScheme.onSurfaceVariant,
            )
        }
        items(items = results.items, key = { it.id }, contentType = { OBJECT_CONTENT_TYPE }) { item ->
            ResultCard(item = item, untitled = untitled, onClick = { onObjectClick(item.id) })
        }
        when (val nextPage = results.nextPage) {
            NextPageState.Loading -> item(key = NEXT_PAGE_KEY, contentType = LOADING_MORE_CONTENT_TYPE) {
                // One placeholder card, announced once as "Loading more results".
                SkeletonList(
                    itemCount = 1,
                    contentDescription = stringResource(R.string.catalog_search_loading_more),
                )
            }

            is NextPageState.Error -> item(key = NEXT_PAGE_KEY, contentType = NEXT_PAGE_ERROR_CONTENT_TYPE) {
                ErrorStatus(
                    error = nextPage.error,
                    onRetry = onRetryNextPage,
                    title = stringResource(R.string.catalog_search_next_page_error_title),
                )
            }

            NextPageState.Available, NextPageState.AllLoaded -> Unit
        }
    }
}

/**
 * Calls [onEndReached] each time the last visible item comes within [LOAD_MORE_THRESHOLD] items
 * of the end of the list, and once on start if it already is.
 */
@Composable
private fun ReportEndReached(listState: LazyListState, onEndReached: () -> Unit) {
    val currentOnEndReached by rememberUpdatedState(onEndReached)
    LaunchedEffect(listState) {
        snapshotFlow { listState.isNearEnd() }
            .filter { nearEnd -> nearEnd }
            .collect { currentOnEndReached() }
    }
}

private fun LazyListState.isNearEnd(): Boolean {
    val layout = layoutInfo
    val lastVisible = layout.visibleItemsInfo.lastOrNull()?.index ?: return false
    return lastVisible >= layout.totalItemsCount - 1 - LOAD_MORE_THRESHOLD
}

@Composable
private fun ResultCard(item: ArtObjectSummary, untitled: String, onClick: () -> Unit) {
    ObjectCard(
        title = displayTitle(item.title, item.objectType, untitled),
        onClick = onClick,
        imageUrl = item.thumbnailUrl,
        maker = item.makerAndPlaceLine(),
        date = item.date,
    )
}

/** A status message that scrolls when large text makes it taller than the space left. */
@Composable
private fun ScrollableStatus(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Column(modifier = modifier.verticalScroll(rememberScrollState())) { content() }
}

private const val RESULT_COUNT_KEY = "result-count"
private const val OBJECT_CONTENT_TYPE = "object"
private const val NEXT_PAGE_KEY = "next-page"
private const val LOADING_MORE_CONTENT_TYPE = "loading-more"
private const val NEXT_PAGE_ERROR_CONTENT_TYPE = "next-page-error"

/** How many items before the end of the list the next page is requested: about a screenful. */
private const val LOAD_MORE_THRESHOLD = 5

/**
 * Formats [count] with Android's ICU for the current locale (digits, grouping) instead of leaving
 * `%d` to `String.format`. On a device both agree, but in Robolectric screenshot tests
 * `String.format` uses the host JDK's locale data, so the digits in a locale such as ar-XB would
 * depend on which JDK records or verifies the goldens; android.icu always comes from the Android
 * runtime under test.
 */
@Composable
private fun formatCount(count: Int): String {
    val locale = LocalConfiguration.current.locales[0]
    return remember(locale, count) { NumberFormat.getIntegerInstance(locale).format(count.toLong()) }
}

/**
 * Wraps text the user typed in Unicode first-strong isolates (FSI … PDI), so a query in another
 * script direction ("تنين 2" in an English sentence, or "dragon" in an Arabic one) is laid out on
 * its own and cannot reorder the quotes and words around it. The marks are invisible.
 */
private fun bidiIsolated(text: String): String = "\u2068$text\u2069"
