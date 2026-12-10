package com.jdsdhp.curio.core.data.repository

import com.jdsdhp.curio.core.data.cache.InMemoryTtlCache
import com.jdsdhp.curio.core.data.mapper.toDetail
import com.jdsdhp.curio.core.data.mapper.toSearchPage
import com.jdsdhp.curio.core.data.remote.CatalogRemoteDataSource
import com.jdsdhp.curio.core.data.remote.SystemNumber
import com.jdsdhp.curio.core.data.remote.apiCall
import com.jdsdhp.curio.core.domain.model.ArtObjectDetail
import com.jdsdhp.curio.core.domain.model.DomainError
import com.jdsdhp.curio.core.domain.model.DomainResult
import com.jdsdhp.curio.core.domain.model.SearchPage
import com.jdsdhp.curio.core.domain.model.SearchQuery
import com.jdsdhp.curio.core.domain.repository.CatalogRepository
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext

/**
 * [CatalogRepository] backed by the collections API, with search pages cached in memory.
 *
 * - **search**: every page is cached on its own, keyed by [SearchQuery.cacheKey] and page number
 *   ([SearchPageKey]). A valid entry is returned without any network call. On a miss (or an
 *   expired entry) the API is called and only a success is stored; failures and cancelled calls
 *   leave the cache untouched, so the next call tries again. Pages of one query expire
 *   independently: a refetched first page does not invalidate later pages that are still valid
 *   (see ADR 0007). Two identical requests running at the same moment may both reach the
 *   network; the UI runs at most one search request at a time, so this is not worth extra
 *   machinery.
 * - **getObjectDetail** is not cached: the requirement targets search queries, and a detail is
 *   opened once per tap, so a second cache would add state without a visible benefit.
 *
 * Network calls and JSON mapping run on [ioDispatcher], which makes both functions main-safe.
 */
internal class DefaultCatalogRepository(
    private val remote: CatalogRemoteDataSource,
    private val searchCache: InMemoryTtlCache<SearchPageKey, SearchPage>,
    private val ioDispatcher: CoroutineDispatcher,
) : CatalogRepository {
    override suspend fun search(query: SearchQuery, page: Int): DomainResult<SearchPage> {
        val key = SearchPageKey(query.cacheKey, page)
        searchCache.get(key)?.let { cached -> return DomainResult.Success(cached) }

        val result = apiCall {
            withContext(ioDispatcher) { remote.search(query.text, page).toSearchPage(page) }
        }
        if (result is DomainResult.Success) searchCache.put(key, result.value)
        return result
    }

    override suspend fun getObjectDetail(id: String): DomainResult<ArtObjectDetail> {
        // An id of the wrong shape cannot identify an object, and is never sent to the server.
        if (!SystemNumber.isValid(id)) return DomainResult.Failure(DomainError.NotFound)

        return apiCall {
            withContext(ioDispatcher) { remote.getObject(id).toDetail(id) }
        }
    }
}

/** Cache key of one page of search results: the query's [SearchQuery.cacheKey] and the page number. */
internal data class SearchPageKey(val query: String, val page: Int)
