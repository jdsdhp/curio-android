package com.jdsdhp.curio.core.domain.testing

import com.jdsdhp.curio.core.domain.model.DomainError
import com.jdsdhp.curio.core.domain.model.DomainResult
import com.jdsdhp.curio.core.domain.model.SearchPage
import com.jdsdhp.curio.core.domain.model.SearchQuery
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest

@OptIn(ExperimentalCoroutinesApi::class) // runCurrent
class FakeCatalogRepositoryTest {
    private val repository = FakeCatalogRepository()

    @Test
    fun `search returns the result configured for any spelling of the query`() = runTest {
        val result = DomainResult.Success(singleSearchPage(listOf(sampleArtObjectSummary(id = "O1"))))
        repository.setSearchResult("Dragon Robe", result)

        assertEquals(result, repository.search(query("  dragon   ROBE"), page = 1))
    }

    @Test
    fun `search results are configured per page`() = runTest {
        val first = listOf(sampleArtObjectSummary(id = "O1"))
        val second = listOf(sampleArtObjectSummary(id = "O2"))
        repository.setSearchPages("dragon", listOf(first, second), totalCount = 30)

        assertEquals(DomainResult.Success(SearchPage(first, 30, nextPage = 2)), repository.search(query("dragon"), 1))
        assertEquals(
            DomainResult.Success(SearchPage(second, 30, nextPage = null)),
            repository.search(query("dragon"), 2),
        )
        assertEquals(DomainResult.Success(SearchPage.EMPTY), repository.search(query("dragon"), 3))
        assertEquals(listOf(1, 2, 3), repository.searchedPages("Dragon"))
    }

    @Test
    fun `search falls back to the default result for unconfigured queries`() = runTest {
        repository.defaultSearchResult = DomainResult.Failure(DomainError.Network)

        assertEquals(DomainResult.Failure(DomainError.Network), repository.search(query("teapot"), page = 1))
    }

    @Test
    fun `records search calls in order and counts them per query`() = runTest {
        repository.search(query("dragon"), page = 1)
        repository.search(query("teapot"), page = 1)
        repository.search(query("Dragon"), page = 2)

        assertEquals(listOf("dragon", "teapot", "Dragon"), repository.searchCalls.map(SearchQuery::text))
        assertEquals(2, repository.searchCallCount("DRAGON"))
        assertEquals(0, repository.searchCallCount("vase"))
        assertEquals(listOf(1, 2), repository.searchedPages("dragon"))
    }

    @Test
    fun `getObjectDetail returns the configured result and records the id`() = runTest {
        val detail = DomainResult.Success(sampleArtObjectDetail(id = "O42"))
        repository.setDetailResult("O42", detail)

        assertEquals(detail, repository.getObjectDetail("O42"))
        assertEquals(DomainResult.Failure(DomainError.NotFound), repository.getObjectDetail("O1"))
        assertEquals(listOf("O42", "O1"), repository.detailCalls)
    }

    @Test
    fun `a held search stays suspended until the gate is released`() = runTest {
        val gate = repository.holdSearch("dragon")
        val call = async { repository.search(query("dragon"), page = 1) }
        runCurrent()

        assertTrue(gate.isWaiting)
        assertFalse(call.isCompleted)

        val page = singleSearchPage(listOf(sampleArtObjectSummary(id = "O1")))
        repository.setSearchResult("dragon", DomainResult.Success(page))
        gate.release()
        runCurrent()

        assertEquals(DomainResult.Success(page), call.await())
        assertFalse(gate.isWaiting)
        assertFalse(gate.wasCancelled)
    }

    @Test
    fun `cancelling the caller of a held search is observed as cancellation`() = runTest {
        val gate = repository.holdSearch("dragon")
        val job = launch { repository.search(query("dragon"), page = 1) }
        runCurrent()

        job.cancel()
        runCurrent()

        assertTrue(gate.wasCancelled)
        assertFalse(gate.isWaiting)
        assertTrue(job.isCancelled)
    }

    @Test
    fun `holding one query does not block another`() = runTest {
        repository.holdSearch("dragon")
        val held = async { repository.search(query("dragon"), page = 1) }
        val free = async { repository.search(query("teapot"), page = 1) }
        runCurrent()

        assertTrue(free.isCompleted)
        assertFalse(held.isCompleted)
        held.cancel()
    }

    @Test
    fun `holding one page does not block another page of the same query`() = runTest {
        val gate = repository.holdSearch("dragon", page = 2)
        val held = async { repository.search(query("dragon"), page = 2) }
        val first = async { repository.search(query("dragon"), page = 1) }
        runCurrent()

        assertTrue(first.isCompleted)
        assertTrue(gate.isWaiting)
        assertFalse(held.isCompleted)
        held.cancel()
    }

    @Test
    fun `a held detail call stays suspended until the gate is released`() = runTest {
        val gate = repository.holdDetail("O1")
        val call = async { repository.getObjectDetail("O1") }
        runCurrent()

        assertTrue(gate.isWaiting)

        gate.release()

        assertEquals(DomainResult.Failure(DomainError.NotFound), call.await())
    }

    private fun query(raw: String) = checkNotNull(SearchQuery.from(raw))
}
