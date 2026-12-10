package com.jdsdhp.curio.core.domain.testing

import com.jdsdhp.curio.core.domain.model.ArtObjectDetail
import com.jdsdhp.curio.core.domain.model.ArtObjectSummary
import com.jdsdhp.curio.core.domain.model.DomainError
import com.jdsdhp.curio.core.domain.model.DomainResult
import com.jdsdhp.curio.core.domain.model.SearchPage
import com.jdsdhp.curio.core.domain.model.SearchQuery
import com.jdsdhp.curio.core.domain.repository.CatalogRepository

/**
 * In-memory [CatalogRepository] for tests of the layers above the domain.
 *
 * - Results are configured per query and page ([setSearchResult], [setSearchPages]; queries are
 *   matched by [SearchQuery.cacheKey], so any spelling of a query hits the same entry) or per id
 *   ([setDetailResult]); anything else gets [defaultSearchResult] / [defaultDetailResult].
 * - Every call is recorded in [searchCalls] / [detailCalls], and the pages asked for per query in
 *   [searchedPages].
 * - [holdSearch] / [holdDetail] keep calls suspended until the test releases them; the result is
 *   looked up only after the gate opens, so it can still be configured while the call is held.
 *
 * Not thread-safe: meant for single-threaded tests such as `runTest`.
 */
class FakeCatalogRepository : CatalogRepository {
    /** Returned by [search] for queries with no configured result. */
    var defaultSearchResult: DomainResult<SearchPage> = DomainResult.Success(SearchPage.EMPTY)

    /** Returned by [getObjectDetail] for ids with no configured result. */
    var defaultDetailResult: DomainResult<ArtObjectDetail> = DomainResult.Failure(DomainError.NotFound)

    private val searchResults = mutableMapOf<PageKey, DomainResult<SearchPage>>()
    private val detailResults = mutableMapOf<String, DomainResult<ArtObjectDetail>>()
    private val searchGates = mutableMapOf<PageKey, CallGate>()
    private val detailGates = mutableMapOf<String, CallGate>()
    private val recordedSearchCalls = mutableListOf<PageKey>()
    private val recordedSearchQueries = mutableListOf<SearchQuery>()
    private val recordedDetailCalls = mutableListOf<String>()

    /** Queries [search] was called with (any page), in call order, including calls that were later cancelled. */
    val searchCalls: List<SearchQuery> get() = recordedSearchQueries.toList()

    /** Ids [getObjectDetail] was called with, in call order, including calls that were later cancelled. */
    val detailCalls: List<String> get() = recordedDetailCalls.toList()

    /** Makes [search] return [result] for [page] of [query] and any other spelling with the same cache key. */
    fun setSearchResult(query: String, result: DomainResult<SearchPage>, page: Int = SearchPage.FIRST_PAGE) {
        searchResults[PageKey(keyOf(query), page)] = result
    }

    /**
     * Configures [pages] as the consecutive pages of [query], from the first: each page points to
     * the next one, and the last has no next page. Every page reports [totalCount].
     */
    fun setSearchPages(query: String, pages: List<List<ArtObjectSummary>>, totalCount: Int = pages.sumOf { it.size }) {
        pages.forEachIndexed { index, items ->
            val page = SearchPage.FIRST_PAGE + index
            val nextPage = if (index < pages.lastIndex) page + 1 else null
            setSearchResult(query, DomainResult.Success(SearchPage(items, totalCount, nextPage)), page)
        }
    }

    /** Makes [getObjectDetail] return [result] for [id]. */
    fun setDetailResult(id: String, result: DomainResult<ArtObjectDetail>) {
        detailResults[id] = result
    }

    /** How many times [search] was called, for any page, with a query sharing the cache key of [query]. */
    fun searchCallCount(query: String): Int = recordedSearchCalls.count { it.queryKey == keyOf(query) }

    /** The pages [search] was asked for with a query sharing the cache key of [query], in call order. */
    fun searchedPages(query: String): List<Int> =
        recordedSearchCalls.filter { it.queryKey == keyOf(query) }.map { it.page }

    /** Suspends every [search] for [page] of [query] (any spelling) until the returned gate is released. */
    fun holdSearch(query: String, page: Int = SearchPage.FIRST_PAGE): CallGate =
        searchGates.getOrPut(PageKey(keyOf(query), page)) { CallGate() }

    /** Suspends every [getObjectDetail] for [id] until the returned gate is released. */
    fun holdDetail(id: String): CallGate = detailGates.getOrPut(id) { CallGate() }

    override suspend fun search(query: SearchQuery, page: Int): DomainResult<SearchPage> {
        val key = PageKey(query.cacheKey, page)
        recordedSearchQueries += query
        recordedSearchCalls += key
        searchGates[key]?.pass()
        return searchResults[key] ?: defaultSearchResult
    }

    override suspend fun getObjectDetail(id: String): DomainResult<ArtObjectDetail> {
        recordedDetailCalls += id
        detailGates[id]?.pass()
        return detailResults[id] ?: defaultDetailResult
    }

    private data class PageKey(val queryKey: String, val page: Int)

    private fun keyOf(query: String): String =
        requireNotNull(SearchQuery.from(query)) { "A blank query never reaches the repository" }.cacheKey
}
