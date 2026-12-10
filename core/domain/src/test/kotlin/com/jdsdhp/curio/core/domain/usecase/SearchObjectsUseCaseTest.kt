package com.jdsdhp.curio.core.domain.usecase

import com.jdsdhp.curio.core.domain.model.DomainError
import com.jdsdhp.curio.core.domain.model.DomainResult
import com.jdsdhp.curio.core.domain.model.SearchQuery
import com.jdsdhp.curio.core.domain.testing.FakeCatalogRepository
import com.jdsdhp.curio.core.domain.testing.sampleArtObjectSummary
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlinx.coroutines.test.runTest

class SearchObjectsUseCaseTest {
    private val repository = FakeCatalogRepository()
    private val searchObjects = SearchObjectsUseCase(repository)

    @Test
    fun `returns the objects found by the repository`() = runTest {
        val objects = listOf(sampleArtObjectSummary(id = "O1"), sampleArtObjectSummary(id = "O2"))
        repository.setSearchResult("dragon", DomainResult.Success(objects))

        assertEquals(DomainResult.Success(objects), searchObjects("dragon"))
    }

    @Test
    fun `propagates every repository error unchanged`() = runTest {
        val errors =
            listOf(DomainError.Network, DomainError.Server(code = 500), DomainError.NotFound, DomainError.Unknown)

        errors.forEach { error ->
            repository.setSearchResult("dragon", DomainResult.Failure(error))

            assertEquals(DomainResult.Failure(error), searchObjects("dragon"), "for $error")
        }
    }

    @Test
    fun `blank input is an empty success that never reaches the repository`() = runTest {
        listOf("", "   ", "\t\n").forEach { blank ->
            assertEquals(DomainResult.Success(emptyList()), searchObjects(blank), "for '$blank'")
        }

        assertTrue(repository.searchCalls.isEmpty())
    }

    @Test
    fun `normalises the query before delegating`() = runTest {
        searchObjects("  Dragon   Robe ")

        assertEquals(listOf(SearchQuery.from("Dragon Robe")), repository.searchCalls)
    }
}
