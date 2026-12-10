package com.jdsdhp.curio.core.domain.testing

import com.jdsdhp.curio.core.domain.model.DomainError
import com.jdsdhp.curio.core.domain.model.DomainResult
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
        val result = DomainResult.Success(listOf(sampleArtObjectSummary(id = "O1")))
        repository.setSearchResult("Dragon Robe", result)

        assertEquals(result, repository.search(query("  dragon   ROBE")))
    }

    @Test
    fun `search falls back to the default result for unconfigured queries`() = runTest {
        repository.defaultSearchResult = DomainResult.Failure(DomainError.Network)

        assertEquals(DomainResult.Failure(DomainError.Network), repository.search(query("teapot")))
    }

    @Test
    fun `records search calls in order and counts them per query`() = runTest {
        repository.search(query("dragon"))
        repository.search(query("teapot"))
        repository.search(query("Dragon"))

        assertEquals(listOf("dragon", "teapot", "Dragon"), repository.searchCalls.map(SearchQuery::text))
        assertEquals(2, repository.searchCallCount("DRAGON"))
        assertEquals(0, repository.searchCallCount("vase"))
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
        val call = async { repository.search(query("dragon")) }
        runCurrent()

        assertTrue(gate.isWaiting)
        assertFalse(call.isCompleted)

        repository.setSearchResult("dragon", DomainResult.Success(emptyList()))
        gate.release()
        runCurrent()

        assertEquals(DomainResult.Success(emptyList()), call.await())
        assertFalse(gate.isWaiting)
        assertFalse(gate.wasCancelled)
    }

    @Test
    fun `cancelling the caller of a held search is observed as cancellation`() = runTest {
        val gate = repository.holdSearch("dragon")
        val job = launch { repository.search(query("dragon")) }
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
        val held = async { repository.search(query("dragon")) }
        val free = async { repository.search(query("teapot")) }
        runCurrent()

        assertTrue(free.isCompleted)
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
