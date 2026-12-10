# 0004. Domain result and error model

- Status: accepted
- Date: 2026-12-10

## Context

Every call to the museum can fail in a few expected ways: no connectivity, an HTTP error, an
unknown object, a body that cannot be parsed. The presentation layer must show a different message
for some of these, must not depend on Ktor's exception types, and must never treat a cancelled
search as a failure (see [0002](0002-search-cancellation.md)).

## Decision

The domain defines its own result and error types in `com.jdsdhp.curio.core.domain.model`:

- `DomainResult<out T>`: `Success(value)` or `Failure(error)`, with `map` and `fold` extensions.
  It has no loading case; loading is a presentation concern.
- `DomainError`: `Network`, `Server(code)`, `NotFound`, `Unknown`.

`CatalogRepository` documents the contract every implementation follows: main-safe, cancellable
(`CancellationException` always propagates), and expected failures returned as `Failure`, never
thrown.

In `:core:data`, `apiCall { }` is the single place where exceptions become `DomainError`s
(`Exception.toDomainError()`):

| Cause | `DomainError` |
| --- | --- |
| HTTP 404 | `NotFound` |
| Any other non-2xx status (redirects are not followed, so 3xx too) | `Server(code)` |
| `IOException` (including Ktor's connect, socket and request timeouts) or `UnresolvedAddressException` | `Network` |
| Serialization, content negotiation or anything else | `Unknown` |
| `CancellationException` while the caller is still active | `Network` |
| Caller cancelled | caught only to rethrow it (`ensureActive()`): the `CancellationException` propagates |

Ids that do not look like a museum system number (`O` followed by 1 to 12 digits) are answered with
`NotFound` without a request. `GetObjectDetailUseCase` also answers `NotFound` for a blank id, and
`SearchObjectsUseCase` answers an empty success for blank input; neither calls the repository.

The presentation layer maps errors to wording, not one-to-one: `toErrorKind()` in
`:feature:catalog` groups them into `Offline`, `ServiceUnavailable` and `Unexpected`.

## Consequences

- `when` over `DomainError` is exhaustive, so adding a case is a compile error wherever errors are
  shown.
- The domain and presentation layers have no reference to Ktor or `java.io`.
- Errors carry no message or cause. Diagnosing a production `Unknown` would need logging in
  `apiCall`, which the app does not have (no logging plugin is installed, so search text never
  reaches the log).

## Alternatives considered

- **`kotlin.Result`.** Carries a `Throwable`, so callers would still need to know the data layer's
  exceptions, and `runCatching` catches `CancellationException`.
- **Throwing domain exceptions.** Makes failures invisible in signatures and easy to mix up with
  cancellation.
- **Arrow's `Either`.** Equivalent here, at the cost of a library dependency for two types.
