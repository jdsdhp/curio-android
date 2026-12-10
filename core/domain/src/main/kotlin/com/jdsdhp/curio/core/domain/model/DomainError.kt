package com.jdsdhp.curio.core.domain.model

/**
 * Why a domain operation could not produce a value.
 *
 * The data layer translates every transport or parsing failure into one of these cases, so the
 * layers above never see exceptions from the network stack. Cancellation is not an error and is
 * never represented here.
 */
sealed interface DomainError {
    /** The server could not be reached: no connectivity, DNS failure, timeout or dropped connection. */
    data object Network : DomainError

    /** The server answered with an unexpected HTTP status [code] (for example 500 or 503). */
    data class Server(val code: Int) : DomainError

    /** The requested object does not exist, or the given id cannot identify one. */
    data object NotFound : DomainError

    /** Anything else, such as a response that could not be parsed. */
    data object Unknown : DomainError
}
