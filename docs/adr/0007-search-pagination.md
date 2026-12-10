# 0007. Search pagination

- Status: accepted
- Date: 2026-12-10

## Context

Search used to show only the first 20 results. Broad queries match thousands of objects, so the
list should grow as the user scrolls (infinite scroll) until the API has no more results. The
rules from [0002](0002-search-cancellation.md) and [0003](0003-in-memory-ttl-cache.md) must keep
holding for every page: a new query cancels whatever is in flight, nothing from a previous query
reaches the screen, and each request is cached with the same TTL.

### What the API does

Checked with requests to `GET objects/search` on 2026-12-10 (`page_size=20`, `images_exist=1`):

- Pages are numbered from 1. Every response carries an `info` block with `record_count` (the total
  matches, `record_count_exact: true` for every query tried), `pages`, `page_size` and the `page`
  asked for. "dragon" reported 3418 matches in 171 pages; page 171 held the last 18.
- Past the last page the answer is still HTTP 200, with no records, `pages: 0` and the same
  `record_count`.
- Deep paging is capped at about 10,000 records, and `pages` already accounts for it: "a" reported
  254,558 matches but `pages: 499`; page 500 still answered, page 501 failed with HTTP 500. With
  `page_size=100`, `pages` was 100 and page 101 failed the same way. Trusting `pages` never asks
  for a page that fails.
- `page=0` is answered like page 1 but echoed back as page 0, so the echoed number is not a safe
  base for the next request.
- The first 15 pages of "dragon" and of "chair" (300 records each) repeated no object. The order of
  equally ranked records is not documented, though, and the pages of one list may be fetched
  minutes apart (or come from the cache), so a repeat cannot be ruled out.

## Decision

Pagination is written by hand on the existing layers. No new library, module or abstraction.

- **Domain.** `SearchPage(items, totalCount, nextPage)` models one page explicitly: `nextPage` is
  the number to ask for next, or `null` on the last page. `CatalogRepository.search(query, page)`
  takes the page; `SearchObjectsUseCase(rawQuery, page = 1)` rejects a page before the first and
  returns `SearchPage.EMPTY` for blank input.
- **Data.** `KtorCatalogRemoteDataSource.search(text, page)` sends `page` with `page_size=20`.
  `SearchResponseDto.toSearchPage(page)` maps `record_count` to `totalCount` and sets
  `nextPage = page + 1` while the requested page is before `info.pages`, so the API's own limit
  ends the list. `info` is required: a body without it is an unknown error, not "no more pages".
- **Cache.** Every page is its own entry, keyed by `SearchPageKey(query.cacheKey, page)`, with the
  rules of ADR 0003 unchanged: a valid hit makes no network call, an expired entry is refetched and
  replaced, only successes are stored.
  - *Page 1 expires while later pages are still valid*: each page keeps its own life. Opening the
    query again refetches page 1 only; page 2 still comes from the cache while it is valid. A
    list is always assembled from requests made at different moments (the user scrolls for minutes),
    so dropping the later pages would not make it consistent, only slower. What a gap between
    snapshots can cause, a repeated object, is handled by de-duplication below.
  - *Bound*: raised from 50 to 100 entries. An entry is now one page of 20 summaries, a few
    kilobytes, so memory stays trivial, and scrolling ten pages into one query no longer pushes out
    most other recent queries. Expired entries still go first, then the least recently used.
- **ViewModel.** Paging state and accumulation live in `SearchViewModel`.
  - `SearchUiState.Results` carries the loaded `items`, the API's `totalCount` and a
    `NextPageState`: `Available`, `Loading`, `Error(error)` or `AllLoaded`. The number of the next
    page is private to the ViewModel.
  - One request slot (`requestJob`) serves both the first page and the next ones, so at most one
    request is in flight. Anything that starts a search (a new query, clearing the field, retrying
    the search) cancels it, whichever page it was loading, and resets the paging state.
  - `onEndReached()` loads the next page only in `Available`; it is ignored while loading, after a
    failure and once everything is loaded, so repeated calls never start a second request.
    `onRetryNextPage()` acts only after a failure and asks for the same page again.
  - A next page publishes under the same guard as the first: `ensureActive()`, then the check that
    its query is still the active one. A page of a superseded query is never appended, even if the
    callee ignored cancellation.
  - Appended items are de-duplicated by id (`distinctBy`, first occurrence kept), so the list keys
    stay unique.
  - The header total is taken from the first page and kept while pages are appended, so the
    heading neither changes nor is announced again.
  - A failed next page keeps the loaded results; a failed first page is the full-screen error, as
    before.
- **Screen.** `SearchScreen` stays stateless and only reports `onEndReached` and `onRetryNextPage`.
  While the state is `Available`, an effect watches the list and reports the end when the last
  visible row is within 5 rows of it. The effect is composed only in that state, so when a load
  finishes it starts again and re-checks at once: a page that added nothing visible is followed by
  the next one while the end is still in view. The footer is a single placeholder card announced
  as "Loading more results" (`SkeletonList` with a custom description; its shimmer stops when
  animations are off) or an `ErrorStatus` titled "Couldn't load more results" with "Try again".
- **State.** The list state is remembered and saved per query, so appending a page, rotating and
  coming back from a detail keep the scroll position; the ViewModel keeps the pages across
  rotation. Pages are not saved: after process death the saved query is searched again from page
  1. The saved scroll position is then applied to that first page, so a list that had been
  scrolled past it opens at the end of page 1, which requests page 2.

## Consequences

- A broad query can be scrolled for up to 499 pages (9,980 objects, the API's limit), while the
  header shows the full number of matches.
- The rules of ADR 0002 cover the next page too, with one slot and one guard instead of a second
  mechanism. The cancellation and staleness rules are tested in `SearchViewModelTest` with
  `CallGate` holding a page open and with a repository that ignores cancellation.
- One query can hold many cache entries. The bound is a count of pages, not of queries.
- An object that moves between pages while the user scrolls can be skipped; it cannot appear twice.
- A failed page is retried only by the user: reaching the end again does not retry it, which
  avoids a request on every scroll while offline.
- Tests: `SearchPageTest` and `SearchObjectsUseCaseTest` (domain); `CatalogMappersTest`,
  `CatalogApiTest` (the page reaches the request, last page, past the last page) and
  `DefaultCatalogRepositoryTest` (per-page hit, miss and expiry, failures and cancellations not
  cached) in data; `SearchViewModelTest`, `SearchScreenTest` and the `Search_LoadingMore` and
  `Search_NextPageError` screenshots in presentation; `SearchToDetailTest` scrolls to a second
  page end to end.

## Alternatives considered

- **AndroidX Paging 3 with a `PagingSource`.** It would own the loaded list, the page keys, the
  retry and the prefetch distance. The brief's requirements live exactly there: the cancellation of
  the in-flight request, the guarantee that no stale page is shown, and the per-page cache with its
  TTL would become behaviour of `PagingData` generations and invalidation, hidden behind the
  library and tested through `paging-testing` instead of plain coroutine tests. Driving it from a
  query would mean a new `Pager` per query through `flatMapLatest`, the pipeline ADR 0002 rejects
  for leaving a window for stale results. `PagingData` would also reach the ViewModel and the
  screen (`LazyPagingItems`), and the library would be a new dependency for about a hundred lines
  of code.
- **`RemoteMediator`.** It loads from the network into a local database that is the single source
  of truth for the list. Curio has no database (ADR 0003 keeps results in memory), so there is
  nothing to mediate.
- **A second job for the next page.** Two slots need rules about which cancels which; a single
  slot makes "at most one request" true by construction.
- **Drop the later pages of a query when its first page is refetched.** Stricter on paper, but it
  costs requests without making a list consistent, as explained above.
- **Update the total from each page.** The heading would change under the user and be announced
  again for a difference nobody needs.
- **Retry a failed page automatically when the end is reached again.** Would send a request on
  every scroll while offline; the first-page error already waits for "Try again".
