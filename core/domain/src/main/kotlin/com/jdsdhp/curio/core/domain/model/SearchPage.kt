package com.jdsdhp.curio.core.domain.model

/**
 * One page of search results, and what is needed to ask for the next one.
 *
 * Pages are numbered from [FIRST_PAGE]. Whether more results exist is decided by the source of
 * the page, which knows how many pages it can serve: [nextPage] is the number to ask for next,
 * or `null` when this page is the last one.
 */
data class SearchPage(
    /** The objects on this page, in the order the museum ranks them. */
    val items: List<ArtObjectSummary>,
    /** How many objects match the query across all pages, as reported by the collection. */
    val totalCount: Int,
    /** The number of the page that follows this one, or `null` when there are no more results. */
    val nextPage: Int?,
) {
    init {
        require(totalCount >= 0) { "totalCount must not be negative, was $totalCount" }
        require(nextPage == null || nextPage > FIRST_PAGE) { "nextPage must come after the first page, was $nextPage" }
    }

    /** First page number and the page with nothing on it. */
    companion object {
        /** Number of the first page of results. */
        const val FIRST_PAGE = 1

        /** A search that matched nothing: no items and no further pages. */
        val EMPTY = SearchPage(items = emptyList(), totalCount = 0, nextPage = null)
    }
}
