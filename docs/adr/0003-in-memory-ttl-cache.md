# 0003. In-memory TTL cache for search results

- Status: accepted
- Date: 2026-12-10

## Context

The brief requires a per-query cache with a time to live between 2 and 5 minutes: a valid entry is
returned without a network call, and an expired entry is fetched again and replaced. Searches
start while the user types and are cancelled often (see [0002](0002-search-cancellation.md)), so the
cache must behave correctly when a fetch is cancelled or fails.

## Decision

`InMemoryTtlCache<K, V>` in `:core:data`, used only by `DefaultCatalogRepository.search`:

- **TTL**: 3 minutes (`DEFAULT_TTL`). An entry is expired from the instant its age reaches the TTL;
  an expired entry is removed when it is read.
- **Clock**: `ElapsedRealtimeTimeSource`, Android's `SystemClock.elapsedRealtimeNanos()`. It is
  monotonic, so changing the device's wall clock can neither extend nor cut short an entry's life,
  and unlike `System.nanoTime()` (behind `TimeSource.Monotonic`) it keeps counting in deep sleep, so
  an entry stored before the screen went off has expired when the device wakes 30 minutes later.
  Tests inject a `TestTimeSource`.
- **Key**: `SearchPageKey`, made of `SearchQuery.cacheKey` and the page number. The cache key is
  the normalised query (trimmed, inner whitespace collapsed, including Unicode spaces such as a
  pasted non-breaking space) lowercased: "Dragon Robe" and "  dragon   robe " share their entries.
  The text sent to the API keeps the user's casing. Each page of a query is a separate entry with
  its own expiry ([0007](0007-search-pagination.md) explains why a refetched first page leaves
  later valid pages in place).
- **Size**: at most 100 entries (`DEFAULT_MAX_ENTRIES`), each one page of up to 20 results; when
  full, expired entries are dropped first, then the least recently used entry (read or written) is
  evicted. A `LinkedHashMap` in access order does the bookkeeping. The bound was 50 when only
  first pages were cached; it was raised with pagination so that scrolling deep into one query does
  not push out most other recent queries.
- **What is stored**: only successes, including an empty page. Failures and cancelled fetches
  leave the cache untouched, so the next call tries the network again.
- **Locking**: a `Mutex` guards a few map operations per call. There is no `getOrPut`: the
  repository reads, fetches outside the lock, then writes. A slow request never blocks other
  readers, and cancellation and error handling stay in the repository.
- **Scope**: the repository is a Koin `single`, so the cache lives as long as the process.

Object details are not cached: the requirement targets search queries, and a detail is opened once
per tap.

## Consequences

- Going back and forth between recent queries within 3 minutes costs no network traffic, for
  every page that was loaded.
- The cache is lost when the process dies. The search text is restored from `SavedStateHandle`
  and searched again.
- Two identical searches running at the same moment may both reach the network; there is no
  in-flight de-duplication. The ViewModel cancels the previous search before starting a new one, so
  this does not happen in normal use.
- The behaviour is covered at two levels: `InMemoryTtlCacheTest` (expiry boundaries, LRU,
  expired entries evicted first, concurrency), `ElapsedRealtimeTimeSourceTest` (the clock counts
  time asleep) and `DefaultCatalogRepositoryTest` (hit without a remote call, refetch after
  expiry, failures and cancellations not cached, each of them per page).

## Alternatives considered

- **HTTP caching (Ktor `HttpCache` with `Cache-Control`).** Depends on the server's headers, which
  the app does not control, and cannot express a fixed TTL per normalised query.
- **Disk cache (Room or files).** Survives process death, but adds a database, migrations and
  serialization for data that is cheap to fetch again.
- **`getOrPut` that runs the fetch under the lock.** Would de-duplicate identical requests, but
  would serialise all searches behind one slow request and mix cancellation into the cache.
- **Wall-clock timestamps (`System.currentTimeMillis`).** Breaks when the user or the network
  changes the clock.
