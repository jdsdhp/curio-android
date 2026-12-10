package com.jdsdhp.curio.core.domain.usecase

import com.jdsdhp.curio.core.domain.model.DomainError
import com.jdsdhp.curio.core.domain.model.DomainResult
import com.jdsdhp.curio.core.domain.model.SearchPage
import com.jdsdhp.curio.core.domain.model.SearchQuery
import com.jdsdhp.curio.core.domain.testing.FakeCatalogRepository
import com.jdsdhp.curio.core.domain.testing.sampleArtObjectSummary
import com.jdsdhp.curio.core.domain.testing.singleSearchPage
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue
import kotlinx.coroutines.test.runTest

class SearchObjectsUseCaseTest {
    private val repository = FakeCatalogRepository()
    private val searchObjects = SearchObjectsUseCase(repository)

    @Test
    fun `returns the page found by the repository`() = runTest {
        val page = singleSearchPage(listOf(sampleArtObjectSummary(id = "O1"), sampleArtObjectSummary(id = "O2")))
        repository.setSearchResult("dragon", DomainResult.Success(page))

        assertEquals(DomainResult.Success(page), searchObjects("dragon"))
    }

    @Test
    fun `asks the repository for the first page by default`() = runTest {
        searchObjects("dragon")

        assertEquals(listOf(SearchPage.FIRST_PAGE), repository.searchedPages("dragon"))
    }

    @Test
    fun `passes the requested page to the repository and returns that page`() = runTest {
        val first = listOf(sampleArtObjectSummary(id = "O1"))
        val second = listOf(sampleArtObjectSummary(id = "O2"))
        repository.setSearchPages("dragon", listOf(first, second), totalCount = 2)

        val result = searchObjects("dragon", page = 2)

        assertEquals(listOf(2), repository.searchedPages("dragon"))
        assertEquals(DomainResult.Success(SearchPage(second, totalCount = 2, nextPage = null)), result)
    }

    @Test
    fun `a page before the first is a programming error and never reaches the repository`() = runTest {
        listOf(0, -1).forEach { page ->
            assertFailsWith<IllegalArgumentException> { searchObjects("dragon", page) }
        }

        assertTrue(repository.searchCalls.isEmpty())
    }

    @Test
    fun `propagates every repository error unchanged`() = runTest {
        val errors =
            listOf(DomainError.Network, DomainError.Server(code = 500), DomainError.NotFound, DomainError.Unknown)

        errors.forEach { error ->
            repository.setSearchResult("dragon", DomainResult.Failure(error), page = 3)

            assertEquals(DomainResult.Failure(error), searchObjects("dragon", page = 3), "for $error")
        }
    }

    @Test
    fun `blank input is an empty page that never reaches the repository`() = runTest {
        listOf("", "   ", "\t\n").forEach { blank ->
            assertEquals(DomainResult.Success(SearchPage.EMPTY), searchObjects(blank), "for '$blank'")
            assertEquals(DomainResult.Success(SearchPage.EMPTY), searchObjects(blank, page = 2), "for '$blank'")
        }

        assertTrue(repository.searchCalls.isEmpty())
    }

    @Test
    fun `normalises the query before delegating`() = runTest {
        searchObjects("  Dragon   Robe ")

        assertEquals(listOf(SearchQuery.from("Dragon Robe")), repository.searchCalls)
    }
}
