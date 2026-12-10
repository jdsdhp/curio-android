package com.jdsdhp.curio.core.data.repository

import com.jdsdhp.curio.core.data.cache.InMemoryTtlCache
import com.jdsdhp.curio.core.data.mapper.toSearchPage
import com.jdsdhp.curio.core.data.testing.FakeCatalogRemoteDataSource
import com.jdsdhp.curio.core.data.testing.Fixtures
import com.jdsdhp.curio.core.data.testing.searchResponseOf
import com.jdsdhp.curio.core.domain.model.ArtObjectDetail
import com.jdsdhp.curio.core.domain.model.DomainError
import com.jdsdhp.curio.core.domain.model.DomainResult
import com.jdsdhp.curio.core.domain.model.SearchPage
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

/** Per-page cache behaviour of [DefaultCatalogRepository], against a counting fake data source. */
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
        remote.onSearch = { _, _ -> Fixtures.search(Fixtures.SEARCH_DRAGON) }

        val result = repository().search(dragon, page = 1)

        assertEquals(listOf("dragon" to 1), remote.searchPageCalls)
        val page = assertIs<DomainResult.Success<SearchPage>>(result).value
        assertEquals(4, page.items.size)
        assertEquals(3418, page.totalCount)
        assertEquals(2, page.nextPage)
    }

    @Test
    fun `the requested page is passed to the remote source and mapped from it`() = runTest {
        remote.onSearch = { _, page -> searchResponseOf("O$page", pages = 3) }

        val second = repository().search(dragon, page = 2)
        val third = repository().search(dragon, page = 3)

        assertEquals(listOf("dragon" to 2, "dragon" to 3), remote.searchPageCalls)
        assertEquals(SearchPage(items = listOf(summary("O2")), totalCount = 3, nextPage = 3), success(second))
        assertNull(success(third).nextPage)
    }

    @Test
    fun `repeated search within the ttl is served from the cache without a remote call`() = runTest {
        val repository = repository()
        val first = repository.search(dragon, 1)
        time += 1.minutes

        val second = repository.search(dragon, 1)

        assertEquals(1, remote.searchCalls.size)
        assertEquals(first, second)
    }

    @Test
    fun `search just before the ttl is still a cache hit`() = runTest {
        val repository = repository()
        repository.search(dragon, 1)
        time += 3.minutes - 1.nanoseconds

        repository.search(dragon, 1)

        assertEquals(1, remote.searchCalls.size)
    }

    @Test
    fun `expired entry is refetched, replaced, and then served from the cache again`() = runTest {
        val repository = repository()
        repository.search(dragon, 1)
        time += 3.minutes
        remote.onSearch = { _, _ -> searchResponseOf("O2") }

        val refreshed = repository.search(dragon, 1)
        val next = repository.search(dragon, 1)

        assertEquals(2, remote.searchCalls.size)
        assertEquals(listOf("O2"), ids(refreshed))
        assertEquals(refreshed, next)
    }

    @Test
    fun `queries differing only in case and spacing share one cache entry`() = runTest {
        val repository = repository()

        repository.search(query("Dragon  Robe"), 1)
        repository.search(query(" dragon robe "), 1)
        repository.search(query("DRAGON ROBE"), 1)

        assertEquals(listOf("Dragon Robe"), remote.searchCalls)
    }

    @Test
    fun `different queries are cached separately`() = runTest {
        val repository = repository()
        remote.onSearch = { text, _ -> searchResponseOf(text) }

        val dragonResult = repository.search(dragon, 1)
        val teapotResult = repository.search(query("teapot"), 1)

        assertEquals(listOf("dragon"), ids(dragonResult))
        assertEquals(listOf("teapot"), ids(teapotResult))
        assertEquals(listOf("dragon"), ids(repository.search(dragon, 1)))
        assertEquals(2, remote.searchCalls.size)
    }

    @Test
    fun `least recently used query is evicted when the cache is full`() = runTest {
        val repository = repository(maxEntries = 2)
        repository.search(query("a"), 1)
        repository.search(query("b"), 1)
        repository.search(query("a"), 1)
        repository.search(query("c"), 1)

        repository.search(query("a"), 1)
        repository.search(query("b"), 1)

        assertEquals(listOf("a", "b", "c", "b"), remote.searchCalls)
    }

    @Test
    fun `failures are returned and not cached`() = runTest {
        val repository = repository()
        remote.onSearch = { _, _ -> throw IOException("offline") }

        val failure = repository.search(dragon, 1)
        remote.onSearch = { _, _ -> searchResponseOf("O1") }
        val retry = repository.search(dragon, 1)

        assertEquals(DomainResult.Failure(DomainError.Network), failure)
        assertEquals(listOf("O1"), ids(retry))
        assertEquals(2, remote.searchCalls.size)
    }

    @Test
    fun `cancelled fetch stores nothing and the next search fetches again`() = runTest {
        val repository = repository()
        val neverAnswered = CompletableDeferred<Nothing>()
        remote.onSearch = { _, _ -> neverAnswered.await() }
        var result: DomainResult<SearchPage>? = null
        val job = launch { result = repository.search(dragon, 1) }
        runCurrent()

        job.cancel()
        job.join()
        remote.onSearch = { _, _ -> searchResponseOf("O1") }
        val next = repository.search(dragon, 1)

        assertTrue(job.isCancelled)
        assertNull(result)
        assertEquals(listOf("O1"), ids(next))
        assertEquals(2, remote.searchCalls.size)
    }

    @Test
    fun `concurrent searches all succeed and leave one valid entry`() = runTest {
        val repository = repository()

        val results = (1..20).map { async { repository.search(dragon, 1) } }.awaitAll()
        val callsAfterBurst = remote.searchCalls.size
        repository.search(dragon, 1)

        assertTrue(results.all { ids(it) == listOf("O1") })
        assertEquals(callsAfterBurst, remote.searchCalls.size)
    }

    @Test
    fun `every page is cached on its own and served without a remote call`() = runTest {
        val repository = repository()
        remote.onSearch = { _, page -> searchResponseOf("O$page", pages = 5) }
        val first = repository.search(dragon, 1)
        val second = repository.search(dragon, 2)
        time += 2.minutes

        assertEquals(first, repository.search(dragon, 1))
        assertEquals(second, repository.search(query("DRAGON"), 2))
        assertEquals(listOf("dragon" to 1, "dragon" to 2), remote.searchPageCalls)
        assertEquals(listOf("O2"), ids(second))
    }

    @Test
    fun `an uncached page of a cached query is fetched`() = runTest {
        val repository = repository()
        remote.onSearch = { _, page -> searchResponseOf("O$page", pages = 5) }
        repository.search(dragon, 1)

        val third = repository.search(dragon, 3)

        assertEquals(listOf("dragon" to 1, "dragon" to 3), remote.searchPageCalls)
        assertEquals(listOf("O3"), ids(third))
    }

    @Test
    fun `an expired first page is refetched while later pages that are still valid stay cached`() = runTest {
        val repository = repository()
        remote.onSearch = { _, page -> searchResponseOf("O$page", pages = 5) }
        repository.search(dragon, 1)
        time += 2.minutes
        val second = repository.search(dragon, 2)
        time += 1.minutes // page 1 is now 3 minutes old, page 2 only 1 minute
        remote.onSearch = { _, page -> searchResponseOf("new$page", pages = 5) }

        val refreshedFirst = repository.search(dragon, 1)
        val cachedSecond = repository.search(dragon, 2)

        assertEquals(listOf("new1"), ids(refreshedFirst))
        assertEquals(second, cachedSecond)
        assertEquals(listOf("dragon" to 1, "dragon" to 2, "dragon" to 1), remote.searchPageCalls)
    }

    @Test
    fun `an expired later page is refetched and replaced`() = runTest {
        val repository = repository()
        remote.onSearch = { _, page -> searchResponseOf("O$page", pages = 5) }
        repository.search(dragon, 2)
        time += 3.minutes
        remote.onSearch = { _, page -> searchResponseOf("new$page", pages = 5) }

        val refreshed = repository.search(dragon, 2)
        val next = repository.search(dragon, 2)

        assertEquals(listOf("new2"), ids(refreshed))
        assertEquals(refreshed, next)
        assertEquals(listOf(2, 2), remote.searchPageCalls.map { it.second })
    }

    @Test
    fun `a failed later page is not cached and leaves the pages before it cached`() = runTest {
        val repository = repository()
        remote.onSearch = { _, page ->
            if (page == 2) throw IOException("offline") else searchResponseOf("O$page", pages = 5)
        }
        repository.search(dragon, 1)

        val failure = repository.search(dragon, 2)
        remote.onSearch = { _, page -> searchResponseOf("O$page", pages = 5) }
        val retry = repository.search(dragon, 2)
        repository.search(dragon, 1)

        assertEquals(DomainResult.Failure(DomainError.Network), failure)
        assertEquals(listOf("O2"), ids(retry))
        assertEquals(listOf(1, 2, 2), remote.searchPageCalls.map { it.second })
    }

    @Test
    fun `a cancelled fetch of a later page stores nothing`() = runTest {
        val repository = repository()
        val neverAnswered = CompletableDeferred<Nothing>()
        remote.onSearch = { _, _ -> neverAnswered.await() }
        val job = launch { repository.search(dragon, 2) }
        runCurrent()

        job.cancel()
        job.join()
        remote.onSearch = { _, page -> searchResponseOf("O$page", pages = 5) }
        val next = repository.search(dragon, 2)

        assertTrue(job.isCancelled)
        assertEquals(listOf("O2"), ids(next))
        assertEquals(listOf(2, 2), remote.searchPageCalls.map { it.second })
    }

    @Test
    fun `pages count towards the cache bound like any other entry`() = runTest {
        val repository = repository(maxEntries = 2)
        remote.onSearch = { _, page -> searchResponseOf("O$page", pages = 5) }
        repository.search(dragon, 1)
        repository.search(dragon, 2)
        repository.search(dragon, 3)

        repository.search(dragon, 3)
        repository.search(dragon, 1)

        assertEquals(listOf(1, 2, 3, 1), remote.searchPageCalls.map { it.second })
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

    private fun success(result: DomainResult<SearchPage>): SearchPage =
        assertIs<DomainResult.Success<SearchPage>>(result).value

    private fun ids(result: DomainResult<SearchPage>) = success(result).items.map { it.id }

    /** The summary [searchResponseOf] maps to for [id]. */
    private fun summary(id: String) = searchResponseOf(id).toSearchPage(page = 1).items.single()
}
