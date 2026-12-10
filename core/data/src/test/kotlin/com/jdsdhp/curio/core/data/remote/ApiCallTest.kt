package com.jdsdhp.curio.core.data.remote

import com.jdsdhp.curio.core.domain.model.DomainError
import com.jdsdhp.curio.core.domain.model.DomainResult
import io.ktor.client.network.sockets.ConnectTimeoutException
import io.ktor.client.plugins.HttpRequestTimeoutException
import io.ktor.serialization.JsonConvertException
import java.io.IOException
import java.net.UnknownHostException
import java.nio.channels.UnresolvedAddressException
import kotlin.coroutines.cancellation.CancellationException
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withTimeout
import kotlinx.serialization.SerializationException

class ApiCallTest {
    @Test
    fun `value of the block is a success`() = runTest {
        assertEquals(DomainResult.Success(42), apiCall { 42 })
    }

    @Test
    fun `connectivity problems and client timeouts are network errors`() {
        listOf(
            IOException("reset"),
            UnknownHostException("api.vam.ac.uk"),
            UnresolvedAddressException(),
            ConnectTimeoutException("connect timeout"),
            HttpRequestTimeoutException("https://api.vam.ac.uk/v2/", 20_000L),
        ).forEach { assertEquals(DomainError.Network, it.toDomainError(), "for $it") }
    }

    @Test
    fun `parsing and unexpected problems are unknown errors`() {
        listOf(
            SerializationException("bad json"),
            JsonConvertException("bad json"),
            IllegalStateException("unexpected"),
        ).forEach { assertEquals(DomainError.Unknown, it.toDomainError(), "for $it") }
    }

    @Test
    fun `cancellation of the caller propagates instead of becoming a failure`() = runTest {
        var result: DomainResult<Unit>? = null
        val job = launch { result = apiCall { awaitCancellation() } }
        testScheduler.runCurrent()

        job.cancel()
        job.join()

        assertTrue(job.isCancelled)
        assertEquals(null, result)
    }

    @Test
    fun `timeout of the caller propagates as cancellation`() = runTest {
        var reachedAfterCall = false
        val outcome = runCatching {
            withTimeout(1.seconds) {
                apiCall { awaitCancellation() }
                reachedAfterCall = true
            }
        }

        assertTrue(outcome.exceptionOrNull() is CancellationException)
        assertFalse(reachedAfterCall)
    }

    @Test
    fun `cancellation exception from inside the call while the caller is active is a network error`() = runTest {
        val result = apiCall<Unit> { withTimeout(1.seconds) { awaitCancellation() } }

        assertEquals(DomainResult.Failure(DomainError.Network), result)
    }
}
