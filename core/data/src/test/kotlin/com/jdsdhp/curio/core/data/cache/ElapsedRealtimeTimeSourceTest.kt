package com.jdsdhp.curio.core.data.cache

import java.time.Duration as JavaDuration
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.time.Duration.Companion.minutes
import kotlinx.coroutines.test.runTest
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.shadows.ShadowSystemClock

/**
 * The cache's clock must keep counting while the device sleeps, or an entry stored before the
 * screen went off would still be served long after its TTL. Android's elapsed-realtime clock does;
 * `System.nanoTime()` (Kotlin's `TimeSource.Monotonic`) stops during deep sleep.
 */
@RunWith(RobolectricTestRunner::class)
class ElapsedRealtimeTimeSourceTest {
    @Test
    fun `follows the elapsed realtime clock`() {
        val mark = ElapsedRealtimeTimeSource.markNow()

        ShadowSystemClock.advanceBy(JavaDuration.ofMinutes(30))

        assertEquals(30.minutes, mark.elapsedNow())
    }

    @Test
    fun `an entry stored before a long pause has expired after it`() = runTest {
        val cache = InMemoryTtlCache<String, String>(timeSource = ElapsedRealtimeTimeSource)
        cache.put("dragon", "results")

        ShadowSystemClock.advanceBy(JavaDuration.ofMinutes(30))

        assertNull(cache.get("dragon"))
    }
}
