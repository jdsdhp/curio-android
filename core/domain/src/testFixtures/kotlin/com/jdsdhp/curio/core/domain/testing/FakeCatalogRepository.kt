package com.jdsdhp.curio.core.domain.testing

import com.jdsdhp.curio.core.domain.model.ArtObjectDetail
import com.jdsdhp.curio.core.domain.model.ArtObjectSummary
import com.jdsdhp.curio.core.domain.model.DomainError
import com.jdsdhp.curio.core.domain.model.DomainResult
import com.jdsdhp.curio.core.domain.model.SearchQuery
import com.jdsdhp.curio.core.domain.repository.CatalogRepository

/**
 * In-memory [CatalogRepository] for tests of the layers above the domain.
 *
 * - Results are configured per query ([setSearchResult], matched by [SearchQuery.cacheKey], so any
 *   spelling of a query hits the same entry) or per id ([setDetailResult]); anything else gets
 *   [defaultSearchResult] / [defaultDetailResult].
 * - Every call is recorded in [searchCalls] / [detailCalls].
 * - [holdSearch] / [holdDetail] keep calls suspended until the test releases them; the result is
 *   looked up only after the gate opens, so it can still be configured while the call is held.
 *
 * Not thread-safe: meant for single-threaded tests such as `runTest`.
 */
class FakeCatalogRepository : CatalogRepository {
    /** Returned by [search] for queries with no configured result. */
    var defaultSearchResult: DomainResult<List<ArtObjectSummary>> = DomainResult.Success(emptyList())

    /** Returned by [getObjectDetail] for ids with no configured result. */
    var defaultDetailResult: DomainResult<ArtObjectDetail> = DomainResult.Failure(DomainError.NotFound)

    private val searchResults = mutableMapOf<String, DomainResult<List<ArtObjectSummary>>>()
    private val detailResults = mutableMapOf<String, DomainResult<ArtObjectDetail>>()
    private val searchGates = mutableMapOf<String, CallGate>()
    private val detailGates = mutableMapOf<String, CallGate>()
    private val recordedSearchCalls = mutableListOf<SearchQuery>()
    private val recordedDetailCalls = mutableListOf<String>()

    /** Queries [search] was called with, in call order, including calls that were later cancelled. */
    val searchCalls: List<SearchQuery> get() = recordedSearchCalls.toList()

    /** Ids [getObjectDetail] was called with, in call order, including calls that were later cancelled. */
    val detailCalls: List<String> get() = recordedDetailCalls.toList()

    /** Makes [search] return [result] for [query] and any other spelling with the same cache key. */
    fun setSearchResult(query: String, result: DomainResult<List<ArtObjectSummary>>) {
        searchResults[keyOf(query)] = result
    }

    /** Makes [getObjectDetail] return [result] for [id]. */
    fun setDetailResult(id: String, result: DomainResult<ArtObjectDetail>) {
        detailResults[id] = result
    }

    /** How many times [search] was called with a query sharing the cache key of [query]. */
    fun searchCallCount(query: String): Int = recordedSearchCalls.count { it.cacheKey == keyOf(query) }

    /** Suspends every [search] for [query] (any spelling) until the returned gate is released. */
    fun holdSearch(query: String): CallGate = searchGates.getOrPut(keyOf(query)) { CallGate() }

    /** Suspends every [getObjectDetail] for [id] until the returned gate is released. */
    fun holdDetail(id: String): CallGate = detailGates.getOrPut(id) { CallGate() }

    override suspend fun search(query: SearchQuery): DomainResult<List<ArtObjectSummary>> {
        recordedSearchCalls += query
        searchGates[query.cacheKey]?.pass()
        return searchResults[query.cacheKey] ?: defaultSearchResult
    }

    override suspend fun getObjectDetail(id: String): DomainResult<ArtObjectDetail> {
        recordedDetailCalls += id
        detailGates[id]?.pass()
        return detailResults[id] ?: defaultDetailResult
    }

    private fun keyOf(query: String): String =
        requireNotNull(SearchQuery.from(query)) { "A blank query never reaches the repository" }.cacheKey
}
