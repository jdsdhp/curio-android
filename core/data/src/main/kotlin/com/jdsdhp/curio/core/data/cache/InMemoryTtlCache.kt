package com.jdsdhp.curio.core.data.cache

import kotlin.time.ComparableTimeMark
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes
import kotlin.time.TimeSource
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * A small in-memory cache whose entries expire [ttl] after they were stored.
 *
 * - **Expiry** is measured with [timeSource], a monotonic clock: changing the device's wall clock
 *   can neither extend nor cut short an entry's life. An entry is expired from the instant its age
 *   reaches [ttl], and an expired entry is removed when it is read.
 * - **Size** is bounded by [maxEntries]; when full, expired entries are dropped first, then the
 *   least recently used entry (read or written) is evicted.
 * - **Concurrency**: every operation holds a [Mutex] for a few map operations only. The cache
 *   never runs caller code under the lock, so a slow network call never blocks other readers.
 *
 * Deliberately no `getOrPut`: callers fetch outside the cache and [put] only what they want kept
 * (for example only successes), which keeps cancellation and failure handling in their hands.
 */
internal class InMemoryTtlCache<K : Any, V : Any>(
    private val ttl: Duration = DEFAULT_TTL,
    private val maxEntries: Int = DEFAULT_MAX_ENTRIES,
    private val timeSource: TimeSource.WithComparableMarks = TimeSource.Monotonic,
) {
    init {
        require(ttl.isPositive()) { "ttl must be positive, was $ttl" }
        require(maxEntries > 0) { "maxEntries must be positive, was $maxEntries" }
    }

    private class Entry<V>(val value: V, val expiresAt: ComparableTimeMark)

    private val mutex = Mutex()

    // Access order: every get/put moves the entry to the end, so the first entry is the LRU one.
    private val entries = LinkedHashMap<K, Entry<V>>(INITIAL_CAPACITY, LOAD_FACTOR, true)

    /** The value stored for [key], or `null` when there is none or it has expired. */
    suspend fun get(key: K): V? = mutex.withLock {
        val entry = entries[key] ?: return@withLock null
        if (entry.expiresAt.hasPassedNow()) {
            entries.remove(key)
            null
        } else {
            entry.value
        }
    }

    /** Stores [value] for [key] with a fresh [ttl], replacing any previous entry. */
    suspend fun put(key: K, value: V) {
        mutex.withLock {
            entries[key] = Entry(value, timeSource.markNow() + ttl)
            if (entries.size > maxEntries) {
                // Expired entries go first, so a valid entry is never evicted to keep one.
                entries.values.removeAll { it.expiresAt.hasPassedNow() }
            }
            while (entries.size > maxEntries) {
                entries.remove(entries.keys.first())
            }
        }
    }

    internal companion object {
        /** Within the 2–5 minute window: long enough to make going back and forth free. */
        val DEFAULT_TTL = 3.minutes

        /**
         * An entry is one page of 20 search results, a few kilobytes, so memory use stays
         * trivial. Large enough that scrolling deep into one query does not push every other
         * recent query out (see ADR 0007).
         */
        const val DEFAULT_MAX_ENTRIES = 100

        private const val INITIAL_CAPACITY = 16
        private const val LOAD_FACTOR = 0.75f
    }
}
