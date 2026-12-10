package com.jdsdhp.curio.core.domain.usecase

import com.jdsdhp.curio.core.domain.model.DomainResult
import com.jdsdhp.curio.core.domain.model.SearchPage
import com.jdsdhp.curio.core.domain.model.SearchQuery
import com.jdsdhp.curio.core.domain.repository.CatalogRepository

/**
 * Searches the collection for free text typed by the user, one page at a time.
 *
 * The text is normalised through [SearchQuery] before reaching the repository, so equivalent
 * inputs ("  Dragon   Robe ", "Dragon Robe") produce the same request and the same cache entries.
 * Blank input has nothing to search for: it is [SearchPage.EMPTY] and the repository is not
 * called. Main-safe and cancellable, as the [CatalogRepository] contract requires.
 */
class SearchObjectsUseCase(private val repository: CatalogRepository) {
    /**
     * Returns page [page] of the objects matching [rawQuery], an empty page for blank input, or
     * the repository's failure.
     *
     * @throws IllegalArgumentException if [page] is before [SearchPage.FIRST_PAGE]: asking for it
     *   is a programming error, not a failure to report.
     */
    suspend operator fun invoke(rawQuery: String, page: Int = SearchPage.FIRST_PAGE): DomainResult<SearchPage> {
        require(page >= SearchPage.FIRST_PAGE) { "Pages start at ${SearchPage.FIRST_PAGE}, was $page" }
        val query = SearchQuery.from(rawQuery) ?: return DomainResult.Success(SearchPage.EMPTY)
        return repository.search(query, page)
    }
}
