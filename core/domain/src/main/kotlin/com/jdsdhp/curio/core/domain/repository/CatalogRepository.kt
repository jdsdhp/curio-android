package com.jdsdhp.curio.core.domain.repository

import com.jdsdhp.curio.core.domain.model.ArtObjectDetail
import com.jdsdhp.curio.core.domain.model.DomainResult
import com.jdsdhp.curio.core.domain.model.SearchPage
import com.jdsdhp.curio.core.domain.model.SearchQuery

/**
 * Source of the museum's collection objects.
 *
 * Contract for every implementation:
 * - **Main-safe**: callers may invoke the functions from any dispatcher, including the main thread;
 *   implementations move blocking work off it themselves.
 * - **Cancellable**: when the calling coroutine is cancelled the call stops promptly and the
 *   `CancellationException` propagates. It is never caught and turned into a [DomainResult.Failure].
 * - **No exceptions for expected failures**: network, HTTP and parsing problems are returned as
 *   [DomainResult.Failure] with the matching [com.jdsdhp.curio.core.domain.model.DomainError].
 */
interface CatalogRepository {
    /**
     * Returns page number [page] (from [SearchPage.FIRST_PAGE]) of the objects matching [query],
     * in the order the museum ranks them. No match is a success with an empty page; a page past
     * the last one is an empty page with no [SearchPage.nextPage].
     *
     * Pages may be served from a time-limited in-memory cache keyed by [SearchQuery.cacheKey] and
     * [page], so repeating a recent request does not necessarily hit the network.
     */
    suspend fun search(query: SearchQuery, page: Int): DomainResult<SearchPage>

    /**
     * Returns the full description of the object with system number [id], or a failure with
     * [com.jdsdhp.curio.core.domain.model.DomainError.NotFound] when no such object exists.
     */
    suspend fun getObjectDetail(id: String): DomainResult<ArtObjectDetail>
}
