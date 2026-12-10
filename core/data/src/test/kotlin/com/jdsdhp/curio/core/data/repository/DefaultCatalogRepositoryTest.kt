package com.jdsdhp.curio.core.data.repository

import com.jdsdhp.curio.core.data.cache.InMemoryTtlCache
import com.jdsdhp.curio.core.data.testing.FakeCatalogRemoteDataSource
import com.jdsdhp.curio.core.data.testing.Fixtures
import com.jdsdhp.curio.core.data.testing.searchResponseOf
import com.jdsdhp.curio.core.domain.model.ArtObjectDetail
import com.jdsdhp.curio.core.domain.model.ArtObjectSummary
import com.jdsdhp.curio.core.domain.model.DomainError
import com.jdsdhp.curio.core.domain.model.DomainResult
import com.jdsdhp.curio.core.domain.model.SearchQuery
import java.io.IOException
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.nanoseconds
import kotlin.time.TestTimeSource
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest

/** Cache behaviour of [DefaultCatalogRepository], against a counting fake data source. */
@OptIn(ExperimentalCoroutinesApi::class)
class DefaultCatalogRepositoryTest {
    private val remote = FakeCatalogRemoteDataSource()
    private val time = TestTimeSource()
    private val dragon = query("dragon")

    private fun TestScope.repository(maxEntries: Int = 50) = DefaultCatalogRepository(
        remote = remote,
        searchCache = InMemoryTtlCache(ttl = 3.minutes, maxEntries = maxEntries, timeSource = time),
        ioDispatcher = StandardTestDispatcher(testScheduler),
    )

    @Test
    fun `first search fetches and maps the remote response`() = runTest {
        remote.onSearch = { Fixtures.search(Fixtures.SEARCH_DRAGON) }

        val result = repository().search(dragon)

        assertEquals(listOf("dragon"), remote.searchCalls)
        assertEquals(4, assertIs<DomainResult.Success<List<ArtObjectSummary>>>(result).value.size)
    }

    @Test
    fun `repeated search within the ttl is served from the cache without a remote call`() = runTest {
        val repository = repository()
        val first = repository.search(dragon)
        time += 1.minutes

        val second = repository.search(dragon)

        assertEquals(1, remote.searchCalls.size)
        assertEquals(first, second)
    }

    @Test
    fun `search just before the ttl is still a cache hit`() = runTest {
        val repository = repository()
        repository.search(dragon)
        time += 3.minutes - 1.nanoseconds

        repository.search(dragon)

        assertEquals(1, remote.searchCalls.size)
    }

    @Test
    fun `expired entry is refetched, replaced, and then served from the cache again`() = runTest {
        val repository = repository()
        repository.search(dragon)
        time += 3.minutes
        remote.onSearch = { searchResponseOf("O2") }

        val refreshed = repository.search(dragon)
        val next = repository.search(dragon)

        assertEquals(2, remote.searchCalls.size)
        assertEquals(listOf("O2"), ids(refreshed))
        assertEquals(refreshed, next)
    }

    @Test
    fun `queries differing only in case and spacing share one cache entry`() = runTest {
        val repository = repository()

        repository.search(query("Dragon  Robe"))
        repository.search(query(" dragon robe "))
        repository.search(query("DRAGON ROBE"))

        assertEquals(listOf("Dragon Robe"), remote.searchCalls)
    }

    @Test
    fun `different queries are cached separately`() = runTest {
        val repository = repository()
        remote.onSearch = { searchResponseOf(it) }

        val dragonResult = repository.search(dragon)
        val teapotResult = repository.search(query("teapot"))

        assertEquals(listOf("dragon"), ids(dragonResult))
        assertEquals(listOf("teapot"), ids(teapotResult))
        assertEquals(listOf("dragon"), ids(repository.search(dragon)))
        assertEquals(2, remote.searchCalls.size)
    }

    @Test
    fun `least recently used query is evicted when the cache is full`() = runTest {
        val repository = repository(maxEntries = 2)
        repository.search(query("a"))
        repository.search(query("b"))
        repository.search(query("a"))
        repository.search(query("c"))

        repository.search(query("a"))
        repository.search(query("b"))

        assertEquals(listOf("a", "b", "c", "b"), remote.searchCalls)
    }

    @Test
    fun `failures are returned and not cached`() = runTest {
        val repository = repository()
        remote.onSearch = { throw IOException("offline") }

        val failure = repository.search(dragon)
        remote.onSearch = { searchResponseOf("O1") }
        val retry = repository.search(dragon)

        assertEquals(DomainResult.Failure(DomainError.Network), failure)
        assertEquals(listOf("O1"), ids(retry))
        assertEquals(2, remote.searchCalls.size)
    }

    @Test
    fun `cancelled fetch stores nothing and the next search fetches again`() = runTest {
        val repository = repository()
        val neverAnswered = CompletableDeferred<Nothing>()
        remote.onSearch = { neverAnswered.await() }
        var result: DomainResult<List<ArtObjectSummary>>? = null
        val job = launch { result = repository.search(dragon) }
        runCurrent()

        job.cancel()
        job.join()
        remote.onSearch = { searchResponseOf("O1") }
        val next = repository.search(dragon)

        assertTrue(job.isCancelled)
        assertNull(result)
        assertEquals(listOf("O1"), ids(next))
        assertEquals(2, remote.searchCalls.size)
    }

    @Test
    fun `concurrent searches all succeed and leave one valid entry`() = runTest {
        val repository = repository()

        val results = (1..20).map { async { repository.search(dragon) } }.awaitAll()
        val callsAfterBurst = remote.searchCalls.size
        repository.search(dragon)

        assertTrue(results.all { ids(it) == listOf("O1") })
        assertEquals(callsAfterBurst, remote.searchCalls.size)
    }

    @Test
    fun `object detail is fetched for a valid id and not cached`() = runTest {
        val repository = repository()
        remote.onGetObject = { Fixtures.objectResponse(Fixtures.OBJECT_O16236) }

        val first = repository.getObjectDetail("O16236")
        repository.getObjectDetail("O16236")

        assertEquals("St. George and the Dragon", assertIs<DomainResult.Success<ArtObjectDetail>>(first).value.title)
        assertEquals(listOf("O16236", "O16236"), remote.objectCalls)
    }

    @Test
    fun `malformed ids are not found and never reach the remote source`() = runTest {
        val repository = repository()

        listOf("", "o16236", "O", "O12/../objects", "../object/O1", "O1?q=x", "O1 ", "X123").forEach { id ->
            assertEquals(DomainResult.Failure(DomainError.NotFound), repository.getObjectDetail(id), "for '$id'")
        }
        assertEquals(emptyList(), remote.objectCalls)
    }

    private fun query(raw: String) = checkNotNull(SearchQuery.from(raw))

    private fun ids(result: DomainResult<List<ArtObjectSummary>>) =
        assertIs<DomainResult.Success<List<ArtObjectSummary>>>(result).value.map {
            it.id
        }
}
