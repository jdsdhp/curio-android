package com.jdsdhp.curio.core.data.cache

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.nanoseconds
import kotlin.time.Duration.Companion.seconds
import kotlin.time.TestTimeSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withContext

class InMemoryTtlCacheTest {
    private val time = TestTimeSource()

    private fun cache(ttl: Duration = 3.minutes, maxEntries: Int = 10) =
        InMemoryTtlCache<String, String>(ttl, maxEntries, time)

    @Test
    fun `missing key returns null`() = runTest {
        assertNull(cache().get("a"))
    }

    @Test
    fun `stored value is returned within the ttl`() = runTest {
        val cache = cache()
        cache.put("a", "A")
        time += 1.minutes

        assertEquals("A", cache.get("a"))
    }

    @Test
    fun `entry is still valid just before the ttl`() = runTest {
        val cache = cache()
        cache.put("a", "A")
        time += 3.minutes - 1.nanoseconds

        assertEquals("A", cache.get("a"))
    }

    @Test
    fun `entry expires exactly at the ttl`() = runTest {
        val cache = cache()
        cache.put("a", "A")
        time += 3.minutes

        assertNull(cache.get("a"))
    }

    @Test
    fun `expired entry stays gone after it was read`() = runTest {
        val cache = cache()
        cache.put("a", "A")
        time += 5.minutes

        assertNull(cache.get("a"))
        assertNull(cache.get("a"))
    }

    @Test
    fun `put replaces the value and restarts its ttl`() = runTest {
        val cache = cache()
        cache.put("a", "old")
        time += 2.minutes
        cache.put("a", "new")
        time += 2.minutes

        assertEquals("new", cache.get("a"))
    }

    @Test
    fun `least recently written entry is evicted when full`() = runTest {
        val cache = cache(maxEntries = 2)
        cache.put("a", "A")
        cache.put("b", "B")
        cache.put("c", "C")

        assertNull(cache.get("a"))
        assertEquals("B", cache.get("b"))
        assertEquals("C", cache.get("c"))
    }

    @Test
    fun `reading an entry protects it from eviction`() = runTest {
        val cache = cache(maxEntries = 2)
        cache.put("a", "A")
        cache.put("b", "B")
        cache.get("a")
        cache.put("c", "C")

        assertEquals("A", cache.get("a"))
        assertNull(cache.get("b"))
        assertEquals("C", cache.get("c"))
    }

    @Test
    fun `an expired entry is dropped before a valid one is evicted`() = runTest {
        val cache = cache(maxEntries = 2)
        cache.put("a", "A")
        time += 2.minutes
        cache.put("b", "B")
        time += 54.seconds
        cache.get("a") // most recently used now, but expires at 3 minutes
        time += 36.seconds

        cache.put("c", "C")

        assertEquals("B", cache.get("b"))
        assertEquals("C", cache.get("c"))
    }

    @Test
    fun `concurrent reads and writes from many threads stay consistent`() = runTest {
        val cache = InMemoryTtlCache<Int, Int>(maxEntries = 10_000, timeSource = time)

        val read = withContext(Dispatchers.Default) {
            (0 until 1_000).map { i ->
                async {
                    cache.put(i, i * 2)
                    cache.get(i)
                }
            }.awaitAll()
        }

        assertEquals((0 until 1_000).map { it * 2 }, read)
        (0 until 1_000).forEach { assertEquals(it * 2, cache.get(it)) }
    }

    @Test
    fun `invalid configuration is rejected`() {
        assertFailsWith<IllegalArgumentException> { cache(ttl = Duration.ZERO) }
        assertFailsWith<IllegalArgumentException> { cache(maxEntries = 0) }
    }
}
