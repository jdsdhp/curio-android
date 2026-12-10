package com.jdsdhp.curio.navigation

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import com.jdsdhp.curio.feature.catalog.detail.DetailRoute
import com.jdsdhp.curio.feature.catalog.search.SearchRoute
import kotlinx.serialization.Serializable

/** The search screen, the start of the back stack. */
@Serializable
data object SearchKey : NavKey

/** The detail screen of the object with system number [objectId]. */
@Serializable
data class DetailKey(val objectId: String) : NavKey

/**
 * The app's navigation: search, then the detail of a tapped object, and back.
 *
 * - The back stack is saved (keys are serializable), so it survives configuration changes and
 *   process death.
 * - Each entry gets its own saved state, which keeps the search list's scroll position while the
 *   detail screen is on top, and its own ViewModel store, so a detail ViewModel (and any load in
 *   flight) is cleared when its entry is popped while the search ViewModel lives on.
 * - System back, including the predictive back gesture, is handled by [NavDisplay]; on the search
 *   screen it leaves the app.
 */
@Composable
fun CurioNavDisplay(modifier: Modifier = Modifier) {
    val backStack = rememberNavBackStack(SearchKey)
    NavDisplay(
        backStack = backStack,
        modifier = modifier,
        onBack = { backStack.pop() },
        entryDecorators = listOf(
            rememberSaveableStateHolderNavEntryDecorator(),
            rememberViewModelStoreNavEntryDecorator(),
        ),
        entryProvider = entryProvider {
            entry<SearchKey> {
                SearchRoute(
                    onObjectClick = { objectId ->
                        // A second tap that lands before the detail screen appears opens nothing more.
                        if (backStack.lastOrNull() == SearchKey) backStack.add(DetailKey(objectId))
                    },
                )
            }
            entry<DetailKey> { key ->
                DetailRoute(objectId = key.objectId, onBack = { backStack.pop() })
            }
        },
    )
}

/** Removes the top screen, never the start one: repeated back taps cannot empty the stack. */
private fun NavBackStack<NavKey>.pop() {
    if (size > 1) removeAt(lastIndex)
}
