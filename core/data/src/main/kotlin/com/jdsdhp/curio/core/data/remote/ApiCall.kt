package com.jdsdhp.curio.core.data.remote

import com.jdsdhp.curio.core.domain.model.DomainError
import com.jdsdhp.curio.core.domain.model.DomainResult
import io.ktor.client.plugins.ResponseException
import io.ktor.http.HttpStatusCode
import java.io.IOException
import java.nio.channels.UnresolvedAddressException
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive

/**
 * Runs [block] and turns its outcome into a [DomainResult]: the single place where exceptions
 * from the network stack become [DomainError]s.
 *
 * Cancellation is never turned into a failure. When the calling coroutine has been cancelled
 * (by a new search, by leaving the screen, or by a caller's `withTimeout`), [ensureActive]
 * rethrows its cancellation. A `CancellationException` that reaches this point while the caller
 * is still active did not come from the caller: it is an internal failure of the network stack,
 * reported as [DomainError.Network] instead of silently ending the caller's coroutine.
 *
 * Errors (`Error` subclasses) are not caught.
 */
internal suspend fun <T> apiCall(block: suspend () -> T): DomainResult<T> = try {
    DomainResult.Success(block())
} catch (e: CancellationException) {
    currentCoroutineContext().ensureActive()
    DomainResult.Failure(DomainError.Network)
} catch (e: Exception) {
    DomainResult.Failure(e.toDomainError())
}

/**
 * Maps an exception thrown by the HTTP client to a [DomainError].
 *
 * Timeouts need no special case: Ktor's request, connect and socket timeouts are all
 * [IOException]s, unlike coroutine timeouts, which are cancellations (see [apiCall]).
 */
internal fun Exception.toDomainError(): DomainError = when (this) {
    is ResponseException -> when (response.status) {
        HttpStatusCode.NotFound -> DomainError.NotFound
        else -> DomainError.Server(response.status.value)
    }

    // CIO reports a failed DNS lookup with this non-IOException.
    is IOException, is UnresolvedAddressException -> DomainError.Network

    // Serialization and content-negotiation failures, and anything unexpected.
    else -> DomainError.Unknown
}
