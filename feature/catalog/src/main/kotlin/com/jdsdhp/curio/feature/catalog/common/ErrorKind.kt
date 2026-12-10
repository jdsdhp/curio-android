package com.jdsdhp.curio.feature.catalog.common

import com.jdsdhp.curio.core.domain.model.DomainError

/** How a failure is explained to the user. Several [DomainError]s share the same explanation. */
internal enum class ErrorKind {
    /** The device could not reach the museum: suggest checking the connection. */
    Offline,

    /** The museum's service answered with an error: suggest trying again later. */
    ServiceUnavailable,

    /** Anything else, such as a response that could not be read. */
    Unexpected,
}

internal fun DomainError.toErrorKind(): ErrorKind = when (this) {
    DomainError.Network -> ErrorKind.Offline
    is DomainError.Server -> ErrorKind.ServiceUnavailable
    DomainError.NotFound, DomainError.Unknown -> ErrorKind.Unexpected
}
