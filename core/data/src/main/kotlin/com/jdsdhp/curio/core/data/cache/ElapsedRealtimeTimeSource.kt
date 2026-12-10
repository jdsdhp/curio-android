package com.jdsdhp.curio.core.data.cache

import android.os.SystemClock
import kotlin.time.AbstractLongTimeSource
import kotlin.time.DurationUnit

/**
 * Android's elapsed-realtime clock as a [kotlin.time.TimeSource]: monotonic, and unlike
 * `System.nanoTime()` (behind `TimeSource.Monotonic`) it keeps counting while the device is in
 * deep sleep, so a cache entry's TTL is measured in real time, not in time the CPU was awake.
 */
internal object ElapsedRealtimeTimeSource : AbstractLongTimeSource(DurationUnit.NANOSECONDS) {
    override fun read(): Long = SystemClock.elapsedRealtimeNanos()
}
