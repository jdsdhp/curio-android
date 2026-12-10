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
   `SearchQuery` and calls `CatalogRepository.search(query)`. Blank input returns an empty success
   without calling the repository.
4. **Repository.** `DefaultCatalogRepository.search` reads `InMemoryTtlCache` with
   `query.cacheKey`. A valid entry is returned at once, with no network call. See
   [ADR 0003](adr/0003-in-memory-ttl-cache.md).
5. **Network.** On a miss, `apiCall { withContext(ioDispatcher) { ... } }` (`Dispatchers.IO` in
   production, injected by `dataModule`) calls
   `KtorCatalogRemoteDataSource.search(query.text)`, which sends
   `GET https://api.vam.ac.uk/v2/objects/search?q=…&page_size=20&page=1&images_exist=1` and parses
   the body into `SearchResponseDto`.
6. **Mapper.** `SearchResponseDto.toSummaries()` turns records into `ArtObjectSummary` values:
   blank values and "Unknown" makers become `null`, records without an id or with a repeated id are
   dropped, and the IIIF base URL becomes a 400 px thumbnail URL.
7. **Result.** `apiCall` returns `DomainResult.Success`, or a `DomainResult.Failure` with a
   `DomainError` ([ADR 0004](adr/0004-domain-result-and-errors.md)). Only a success is put in the
   cache.
8. **UI state.** Back in the job, `ensureActive()` and an "is this still the active query" check
   guard the write. The result becomes `SearchUiState.Results`, `Empty` or `Error`, and
   `SearchRoute` collects `uiState` with `collectAsStateWithLifecycle`.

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
    UC->>Repo: search(SearchQuery)
    Repo->>Cache: get(cacheKey)
    alt valid entry
        Cache-->>Repo: summaries
    else missing or expired
        Cache-->>Repo: null
        Repo->>API: GET objects/search?q=teapot
        API-->>Repo: SearchResponseDto
        Repo->>Repo: toSummaries()
        Repo->>Cache: put(cacheKey, summaries)
    end
    Repo-->>UC: DomainResult
    UC-->>VM: DomainResult
    VM->>VM: ensureActive(), still the active query?
    VM-->>Screen: uiState = Results / Empty / Error
```

If the user types again at any point before the last step, the job is cancelled: the delay or the
HTTP request throws `CancellationException`, nothing is cached and nothing is written to
`uiState`.

## Opening a detail

Tapping a result calls `onObjectClick(objectId)` with the object's system number.

> The detail screen and navigation are not on `develop` yet: `MainActivity` shows
> `SearchRoute(onObjectClick = {})`. The domain and data parts below are in place and tested.

1. **Use case.** `GetObjectDetailUseCase(id)` trims the id. A blank id returns
   `Failure(DomainError.NotFound)` without calling the repository.
2. **Repository.** `DefaultCatalogRepository.getObjectDetail(id)` rejects ids that do not match
   `SystemNumber` (`O` followed by 1 to 12 digits) with `NotFound`, without a request. Details are
   not cached.
3. **Network.** `KtorCatalogRemoteDataSource.getObject(id)` sends `GET object/{id}`, with the id
   appended as a single encoded path segment. A 404 becomes `DomainError.NotFound`.
4. **Mapper.** `ObjectResponseDto.toDetail(id)` builds an `ArtObjectDetail`: the first non-blank
   title, makers without "Unknown" or repeats, the first non-blank of summary, brief and physical
   description as plain text, dimensions, categories, credit line, a 1600 px IIIF image URL and the
   object's page on the collections website.

## Where the tests sit

| Kind | Module | Runs on | Examples |
| --- | --- | --- | --- |
| Domain unit tests | `:core:domain` | JVM | `SearchQueryTest`, `SearchObjectsUseCaseTest` against `FakeCatalogRepository` |
| Shared fakes | `:core:domain` test fixtures | JVM | `FakeCatalogRepository`, `CallGate`, sample data |
| Cache and repository | `:core:data` | JVM (Android unit test) | `InMemoryTtlCacheTest`, `DefaultCatalogRepositoryTest` with `TestTimeSource` |
| HTTP contract and error mapping | `:core:data` | JVM, Ktor `MockEngine` | `CatalogApiTest` with recorded JSON fixtures, `ApiCallTest` |
| Mapping | `:core:data` | JVM | `CatalogMappersTest`, `DisplayTextTest`, `IiifImageTest` |
| ViewModel | `:feature:catalog` | JVM, virtual time | `SearchViewModelTest` |
| Screen semantics and accessibility | `:feature:catalog`, `:core:designsystem` | Robolectric | `SearchScreenTest`, `AccessibilityTest` |
| Screenshots | `:feature:catalog`, `:core:designsystem` | Robolectric + Roborazzi | `SearchScreenScreenshotTest`, `ComponentScreenshotTest` |
| Dependency graph | `:app`, `:core:data`, `:feature:catalog` | JVM | `AppModuleTest`, `DataModuleTest`, `CatalogFeatureModuleTest` |
| Layer boundary | `:feature:catalog` | JVM | `CatalogModuleTest` |

No test needs an emulator or the network.
