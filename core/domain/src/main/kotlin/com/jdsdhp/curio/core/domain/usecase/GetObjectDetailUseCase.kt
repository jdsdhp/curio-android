package com.jdsdhp.curio.core.domain.usecase

import com.jdsdhp.curio.core.domain.model.ArtObjectDetail
import com.jdsdhp.curio.core.domain.model.DomainError
import com.jdsdhp.curio.core.domain.model.DomainResult
import com.jdsdhp.curio.core.domain.repository.CatalogRepository

/**
 * Loads the full description of one object.
 *
 * The id is trimmed; a blank id cannot identify any object, so it fails with
 * [DomainError.NotFound] without calling the repository. Main-safe and cancellable, as the
 * [CatalogRepository] contract requires.
 */
class GetObjectDetailUseCase(private val repository: CatalogRepository) {
    /** Returns the object with system number [id], or the reason it could not be loaded. */
    suspend operator fun invoke(id: String): DomainResult<ArtObjectDetail> {
        val trimmedId = id.trim()
        if (trimmedId.isEmpty()) return DomainResult.Failure(DomainError.NotFound)
        return repository.getObjectDetail(trimmedId)
    }
}
