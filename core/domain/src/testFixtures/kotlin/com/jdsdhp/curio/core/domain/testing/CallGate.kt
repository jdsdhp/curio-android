package com.jdsdhp.curio.core.domain.testing

import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.CompletableDeferred

/**
 * Holds calls of a [FakeCatalogRepository] suspended until the test calls [release].
 *
 * Obtained from [FakeCatalogRepository.holdSearch] or [FakeCatalogRepository.holdDetail]. Useful to
 * observe in-flight states (loading) and to check that a superseded call is cancelled rather than
 * allowed to complete. Once released, the gate stays open: later calls pass straight through.
 */
class CallGate internal constructor() {
    private val opened = CompletableDeferred<Unit>()
    private var waitingCalls = 0

    /** `true` while at least one call is suspended at this gate. */
    val isWaiting: Boolean get() = waitingCalls > 0

    /** `true` once a call suspended at this gate was cancelled by its caller. */
    var wasCancelled: Boolean = false
        private set

    /** Lets every suspended call, and every later one, continue. */
    fun release() {
        opened.complete(Unit)
    }

    internal suspend fun pass() {
        waitingCalls++
        try {
            opened.await()
        } catch (e: CancellationException) {
            wasCancelled = true
            throw e
        } finally {
            waitingCalls--
        }
    }
}
