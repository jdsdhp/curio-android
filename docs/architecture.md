# Architecture

How a search and a detail request travel through the layers, and where each kind of test sits.
The module structure and the reasons behind it are in [ADR 0001](adr/0001-module-structure.md).

## Search: from keystroke to screen

1. **Screen.** `SearchScreen` renders `CurioSearchField` bound to `SearchViewModel.query`. Each
   keystroke calls `SearchViewModel.onQueryChange(text)`.
2. **ViewModel.** `onQueryChange` writes `query` (Compose snapshot state, so the field never lags)
   and saves it in `SavedStateHandle`. It normalises the text with `SearchQuery.from`; if the
   `cacheKey` is unchanged it stops there. Otherwise it cancels the previous search job, sets
   `uiState` to `Loading` (or `Idle` for blank input) and launches a new job in `viewModelScope`
   that waits 300 ms. See [ADR 0002](adr/0002-search-cancellation.md).
3. **Use case.** The job calls `SearchObjectsUseCase(text)`, which normalises the text again into a
   `SearchQuery` and calls `CatalogRepository.search(query, page = 1)`. Blank input returns
   `SearchPage.EMPTY` without calling the repository.
4. **Repository.** `DefaultCatalogRepository.search` reads `InMemoryTtlCache` with
   `SearchPageKey(query.cacheKey, page)`. A valid entry is returned at once, with no network call.
   See [ADR 0003](adr/0003-in-memory-ttl-cache.md).
5. **Network.** On a miss, `apiCall { withContext(ioDispatcher) { ... } }` (`Dispatchers.IO` in
   production, injected by `dataModule`) calls
   `KtorCatalogRemoteDataSource.search(query.text, page)`, which sends
   `GET https://api.vam.ac.uk/v2/objects/search?q=…&page_size=20&page=1&images_exist=1` and parses
   the body into `SearchResponseDto`.
6. **Mapper.** `SearchResponseDto.toSearchPage(page)` builds a `SearchPage`: the records become
   `ArtObjectSummary` values (blank values and "Unknown" makers become `null`, records without an
   id or with a repeated id are dropped, and the IIIF base URL becomes a 400 px thumbnail URL),
   `record_count` becomes `totalCount`, and `nextPage` is `page + 1` while the page is before the
   `pages` count the API reports, otherwise `null`.
7. **Result.** `apiCall` returns `DomainResult.Success`, or a `DomainResult.Failure` with a
   `DomainError` ([ADR 0004](adr/0004-domain-result-and-errors.md)). Only a success is put in the
   cache.
8. **UI state.** Back in the job, `ensureActive()` and an "is this still the active query" check
   guard the write. The result becomes `SearchUiState.Results` (the items, the total and
   `NextPageState.Available` or `AllLoaded`), `Empty` or `Error`, and `SearchRoute` collects
   `uiState` with `collectAsStateWithLifecycle`. The header shows the total number of matches.

```mermaid
sequenceDiagram
    actor User
    participant Screen as SearchScreen
    participant VM as SearchViewModel
    participant UC as SearchObjectsUseCase
    participant Repo as DefaultCatalogRepository
    participant Cache as InMemoryTtlCache
    participant API as Museum API (Ktor)

    User->>Screen: types "teapot"
    Screen->>VM: onQueryChange("teapot")
    VM->>VM: cancel previous job, uiState = Loading
    VM->>VM: launch job, delay(300 ms)
    VM->>UC: invoke("teapot")
    UC->>Repo: search(SearchQuery, page = 1)
    Repo->>Cache: get(cacheKey, page)
    alt valid entry
        Cache-->>Repo: SearchPage
    else missing or expired
        Cache-->>Repo: null
        Repo->>API: GET objects/search?q=teapot&page=1
        API-->>Repo: SearchResponseDto
        Repo->>Repo: toSearchPage(1)
        Repo->>Cache: put((cacheKey, page), SearchPage)
    end
    Repo-->>UC: DomainResult
    UC-->>VM: DomainResult
    VM->>VM: ensureActive(), still the active query?
    VM-->>Screen: uiState = Results / Empty / Error
```

If the user types again at any point before the last step, the job is cancelled: the delay or the
HTTP request throws `CancellationException`, nothing is cached and nothing is written to
`uiState`.

## Search: the next page

See [ADR 0007](adr/0007-search-pagination.md).

1. **Screen.** While the results are `NextPageState.Available`, `SearchScreen` watches the list and
   calls `onEndReached()` when the last visible row is within 5 rows of the end. The screen keeps
   no paging state of its own.
2. **ViewModel.** `onEndReached` does nothing unless the state is `Available`. Otherwise, in the
   same call, it sets `NextPageState.Loading` (the list ends with a placeholder card announced as
   "Loading more results") and launches the request in the same single job as the first page, so
   only one request runs at a time.
3. **Use case to network.** `SearchObjectsUseCase(text, page)` and the repository work as for the
   first page, with the page's own cache entry.
4. **UI state.** The same two guards as the first page protect the write. The new items are
   appended without the ids already listed, the total stays the first page's, and the state becomes
   `Available` or `AllLoaded`. On a failure the loaded items stay and the state becomes
   `NextPageState.Error`: the list ends with "Couldn't load more results" and "Try again", which
   calls `onRetryNextPage()` for the same page. Reaching the end again does not retry it.
5. **Cancellation.** A new query, clearing the field or retrying the whole search cancels a next
   page in flight like any other request; a page of a previous query is never appended.

## Opening a detail

1. **Navigation.** Tapping a result calls `onObjectClick(objectId)` with the object's system
   number. `CurioNavDisplay` in `:app` pushes `DetailKey(objectId)` onto the Navigation 3 back
   stack, unless a detail is already on top (a second fast tap opens nothing more). The back stack
   holds serializable keys and is saved, so it survives rotation and process death.
2. **ViewModel.** `DetailRoute` obtains `DetailViewModel` with
   `koinViewModel(key = objectId) { parametersOf(objectId) }`. The entry's own ViewModel store
   (`rememberViewModelStoreNavEntryDecorator`) scopes it to this screen. It starts loading when it
   is created: `uiState` is `DetailUiState.Loading`.
3. **Use case.** `GetObjectDetailUseCase(id)` trims the id. A blank id returns
   `Failure(DomainError.NotFound)` without calling the repository.
4. **Repository.** `DefaultCatalogRepository.getObjectDetail(id)` rejects ids that do not match
   `SystemNumber` (`O` followed by 1 to 12 digits) with `NotFound`, without a request. Details are
   not cached.
5. **Network.** `KtorCatalogRemoteDataSource.getObject(id)` sends `GET object/{id}`, with the id
   appended as a single encoded path segment. A 404 becomes `DomainError.NotFound`.
6. **Mapper.** `ObjectResponseDto.toDetail(id)` builds an `ArtObjectDetail`: the first non-blank
   title, makers without "Unknown" or repeats, the first non-blank of summary, brief and physical
   description as plain text, dimensions, categories, credit line, a 1600 px IIIF image URL and the
   object's page on the collections website.
7. **UI state.** The result becomes `DetailUiState.Content`, `NotFound` (no retry: the screen
   offers a way back instead) or `Error` (with retry). `DetailScreen` shows the facts as label and
   value rows, skipping rows without a value, then the description, a button that opens the
   museum's page (only for an `https` URL with a host) and the attribution line the museum asks
   for.
8. **Back.** System back, the predictive back gesture and the top bar's back button pop the entry.
   Its ViewModel store is cleared, which cancels a load still in flight. The search entry kept its
   own saved state, so the query, every loaded page and the list's scroll position are as they
   were.

```mermaid
sequenceDiagram
    actor User
    participant Nav as CurioNavDisplay
    participant VM as DetailViewModel
    participant UC as GetObjectDetailUseCase
    participant Repo as DefaultCatalogRepository
    participant API as Museum API (Ktor)

    User->>Nav: taps a result
    Nav->>Nav: backStack.add(DetailKey(id))
    Nav->>VM: koinViewModel { parametersOf(id) }
    VM->>UC: invoke(id)
    UC->>Repo: getObjectDetail(id)
    Repo->>API: GET object/{id}
    API-->>Repo: ObjectResponseDto
    Repo->>Repo: toDetail(id)
    Repo-->>UC: DomainResult
    UC-->>VM: DomainResult
    VM-->>Nav: uiState = Content / NotFound / Error
    User->>Nav: back
    Nav->>Nav: pop entry, clear its ViewModel store
```

## Where the tests sit

| Kind | Module | Runs on | Examples |
| --- | --- | --- | --- |
| Domain unit tests | `:core:domain` | JVM | `SearchQueryTest`, `SearchObjectsUseCaseTest` against `FakeCatalogRepository` |
| Shared fakes | `:core:domain` test fixtures | JVM | `FakeCatalogRepository`, `CallGate`, sample data |
| Cache and repository | `:core:data` | JVM (Android unit test); Robolectric for the clock | `InMemoryTtlCacheTest`, `DefaultCatalogRepositoryTest` with `TestTimeSource`; `ElapsedRealtimeTimeSourceTest` |
| HTTP contract and error mapping | `:core:data` | JVM, Ktor `MockEngine` | `CatalogApiTest` with recorded JSON fixtures, `ApiCallTest` |
| Mapping | `:core:data` | JVM | `CatalogMappersTest`, `DisplayTextTest`, `IiifImageTest` |
| ViewModel | `:feature:catalog` | JVM, virtual time | `SearchViewModelTest`, `DetailViewModelTest` |
| Screen semantics and accessibility | `:feature:catalog`, `:core:designsystem` | Robolectric | `SearchScreenTest`, `DetailScreenTest`, `AccessibilityTest` |
| Screenshots | `:feature:catalog`, `:core:designsystem` | Robolectric + Roborazzi | `SearchScreenScreenshotTest`, `DetailScreenScreenshotTest`, `ComponentScreenshotTest` |
| End to end | `:app` | Robolectric | `SearchToDetailTest`: the real activity, navigation and Koin graph with only the repository replaced by `FakeCatalogRepository` |
| Dependency graph | `:app`, `:core:data`, `:feature:catalog` | JVM | `AppModuleTest`, `DataModuleTest`, `CatalogFeatureModuleTest` |
| Layer boundary | `:feature:catalog` | JVM | `CatalogModuleTest` |
| App window and image client | `:app` | Robolectric; JVM with Ktor `MockEngine` | `MainActivityWindowTest`, `ImageHttpClientTest`, `HttpsOnlyTest` |

No test needs an emulator or the network. Checks made by hand on an emulator are listed in
[accessibility.md](accessibility.md).
