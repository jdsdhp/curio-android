package com.jdsdhp.curio.core.domain.model

/**
 * Outcome of a domain operation: either a value or a [DomainError].
 *
 * There is deliberately no loading state: whether something is in progress is a presentation
 * concern, not a property of the result.
 */
sealed interface DomainResult<out T> {
    /** The operation completed and produced [value]. */
    data class Success<out T>(val value: T) : DomainResult<T>

    /** The operation failed for the reason described by [error]. */
    data class Failure(val error: DomainError) : DomainResult<Nothing>
}

/**
 * Returns a success holding [transform] applied to the value, or this failure unchanged
 * (in which case [transform] is not called).
 */
inline fun <T, R> DomainResult<T>.map(transform: (T) -> R): DomainResult<R> = when (this) {
    is DomainResult.Success -> DomainResult.Success(transform(value))
    is DomainResult.Failure -> this
}

/** Collapses the result into a single value: [onSuccess] for a success, [onFailure] for a failure. */
inline fun <T, R> DomainResult<T>.fold(onSuccess: (T) -> R, onFailure: (DomainError) -> R): R = when (this) {
    is DomainResult.Success -> onSuccess(value)
    is DomainResult.Failure -> onFailure(error)
}
