# 0002. Search cancellation strategy

- Status: accepted
- Date: 2026-12-10

## Context

The brief requires that starting a new search cancels the one in flight and that results of a
previous query are never shown. Search runs as the user types, so requests overlap all the time.

The usual pipeline, `debounce` followed by `flatMapLatest`, does not meet the second requirement on
its own: while the new query waits out the debounce, the previous request is still running, and if
it completes in that window its results are published for a query that is no longer in the field.

## Decision

`SearchViewModel` owns a single search `Job` and updates state synchronously on the main thread:

1. `onQueryChange(text)` stores the text in `query` (Compose snapshot state, also saved in
   `SavedStateHandle`) and normalises it with `SearchQuery.from`. If the `cacheKey` did not change
   (only case or spacing differs), nothing else happens.
2. Otherwise, in the same call, the previous job is cancelled and `uiState` becomes
   `SearchUiState.Loading` (or `Idle` for blank input). From this point the old results are gone
   from the screen.
3. A new job waits `DEBOUNCE_MILLIS` (300 ms) and then calls `SearchObjectsUseCase`.
4. When the use case returns, the job calls `ensureActive()` and checks that its query is still
   the active one before writing `uiState`.

Cancellation is cooperative all the way down. The use case and `DefaultCatalogRepository.search`
are plain suspending calls; the repository runs the request inside `withContext(ioDispatcher)`
(`Dispatchers.IO` in production) and Ktor's `HttpClient.get` aborts the HTTP call when its
coroutine is cancelled.

`CancellationException` is never turned into an error. `apiCall` in `:core:data` catches it only to
call `currentCoroutineContext().ensureActive()`, which rethrows when the caller was cancelled. A
`CancellationException` that arrives while the caller is still active did not come from the caller;
it is reported as `DomainError.Network` so it cannot silently end the caller's coroutine.

The keyboard search action (`onSearchAction`) starts a pending search without waiting for the
debounce, and retries a failed one. `onRetry` repeats the current query. A non-blank query restored
after process death is searched at once.

Pagination ([0007](0007-search-pagination.md)) reuses the same job: the request for a next page
runs in the one search `Job`, so steps 2 and 4 apply to it unchanged. A new query, clearing the
field or `onRetry` cancels a next page in flight exactly as it cancels a first page, and a next
page that returns after its query was replaced is never appended. At most one request, first page
or next page, runs at a time.

## Consequences

- The screen never shows results that belong to a query other than the one in the field, not even
  for one frame. The check in step 4 also covers a callee that ignores cancellation and returns
  normally.
- A superseded request is aborted as soon as it is cancelled, and its result is neither published
  nor cached (`CatalogApiTest`, `DefaultCatalogRepositoryTest`).
- Fast typing sends one request for the final query.
- A page of a previous query can never be appended to the current list.
- The logic is imperative (one job, one flag for the pending debounce) rather than a flow chain. It
  is short and is covered by `SearchViewModelTest` with virtual time.

## Alternatives considered

- **`debounce` + `distinctUntilChanged` + `flatMapLatest` on a query flow.** Shorter, but leaves
  the stale-result window described above unless the state is also cleared outside the flow.
- **`collectLatest` in the UI layer.** Puts business rules in a composable and ties the search to
  the composition lifecycle.
- **Discard stale responses by comparing a request id, without cancelling.** Hides stale results
  but lets old requests keep running and keep writing to the cache.
