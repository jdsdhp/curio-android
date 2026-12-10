package com.jdsdhp.curio.core.domain.usecase

import com.jdsdhp.curio.core.domain.model.ArtObjectSummary
import com.jdsdhp.curio.core.domain.model.DomainResult
import com.jdsdhp.curio.core.domain.model.SearchQuery
import com.jdsdhp.curio.core.domain.repository.CatalogRepository

/**
 * Searches the collection for free text typed by the user.
 *
 * The text is normalised through [SearchQuery] before reaching the repository, so equivalent
 * inputs ("  Dragon   Robe ", "Dragon Robe") produce the same request and the same cache entry.
 * Blank input has nothing to search for: it is an empty success and the repository is not called.
 * Main-safe and cancellable, as the [CatalogRepository] contract requires.
 */
class SearchObjectsUseCase(private val repository: CatalogRepository) {
    /** Returns the objects matching [rawQuery], an empty list for blank input, or the repository's failure. */
    suspend operator fun invoke(rawQuery: String): DomainResult<List<ArtObjectSummary>> {
        val query = SearchQuery.from(rawQuery) ?: return DomainResult.Success(emptyList())
        return repository.search(query)
    }
}
