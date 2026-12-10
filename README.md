# Curio

Curio is a small Android app, written entirely in Jetpack Compose, for searching the collections of
the Victoria and Albert Museum in London. It searches as you type, lists the matching objects with
a thumbnail, title, maker, place and date, loads more as you scroll, and opens a detail screen with the object's image, facts,
description and a link to its page on the museum's website.

## Screenshots

| Search | Detail | Search, dark | Detail, dark | Detail, Spanish |
| --- | --- | --- | --- | --- |
| ![Search results for "teapot"](docs/screenshots/search-light.jpg) | ![Detail of a teapot](docs/screenshots/detail-light.jpg) | ![Search results in dark theme](docs/screenshots/search-dark.jpg) | ![Detail in dark theme](docs/screenshots/detail-dark.jpg) | ![Detail with the interface in Spanish](docs/screenshots/detail-spanish.jpg) |

Object images and data: Victoria and Albert Museum, London.

## The API

[V&A Collections API v2](https://developers.vam.ac.uk/guide/v2/welcome.html)
(`https://api.vam.ac.uk/v2/`), using `GET objects/search` and `GET object/{systemNumber}`.

- Real free-text search and a separate detail endpoint, one per screen.
- No API key or sign-up: the app runs as cloned.
- Images through IIIF, with the size in the URL, so the app downloads 400 px thumbnails and
  1600 px detail images instead of originals.
- Fast responses: a page of search results typically arrives in a few hundred milliseconds.
- Realistically imperfect data (empty-string fields, "Unknown" makers, missing titles, HTML in
  descriptions, 404 for unknown ids), which exercises mapping and error handling.

Details and alternatives: [ADR 0006](docs/adr/0006-vam-collections-api.md).

## How to run

**Requirements**

- Android Studio 2026.2.2 or later, with Android SDK Platform 37.1 (the app's `compileSdk`;
  `minSdk` is 26).
- For the command line: JDK 21 or later. The modules compile to Java 17 bytecode, but Robolectric
  needs Java 21 to run the UI and screenshot tests on API 36. CI uses Temurin 21; Android Studio's
  bundled JBR also works. The SDK location goes in `local.properties` (`sdk.dir=...`) or
  `ANDROID_HOME`.
- No API key or other configuration.

**Android Studio:** open the project folder and run the `app` configuration.

**Command line**

```bash
./gradlew :app:assembleDebug
```

```bash
./gradlew :app:installDebug
```

```bash
adb shell am start -n com.jdsdhp.curio/.MainActivity
```

| Task | Command |
| --- | --- |
| All unit tests (JVM and Robolectric; no emulator needed) | `./gradlew test` |
| One module's tests | `./gradlew :core:domain:test`, `./gradlew :core:data:testDebugUnitTest`, `./gradlew :feature:catalog:testDebugUnitTest` |
| Compare screenshots with the committed goldens | `./gradlew verifyRoborazziDebug` |
| Re-record screenshots after an intended visual change | `./gradlew recordRoborazziDebug` |
| Coverage report (`build/reports/kover/htmlCoverage/index.html`) | `./gradlew koverHtmlReportCoverage` |
| Coverage thresholds | `./gradlew koverVerifyCoverage` |
| Check formatting / fix formatting | `./gradlew spotlessCheck` / `./gradlew spotlessApply` |
| Android Lint | `./gradlew lint` |
| Minified release APK, unsigned (`app/build/outputs/apk/release/`) | `./gradlew :app:assembleRelease` |

Release signing is intentionally not configured: sign the release APK with your own key to install
it. The minified build was checked by hand on an emulator, including restoring the detail screen
after process death.

The quality gate in one command (CI also assembles the release build):

```bash
./gradlew spotlessCheck lint test verifyRoborazziDebug koverVerifyCoverage koverXmlReportCoverage :app:assembleDebug
```

## Architecture at a glance

```mermaid
graph TD
    app[":app<br/>composition root"]
    catalog[":feature:catalog<br/>Presentation"]
    designsystem[":core:designsystem<br/>Presentation (UI kit)"]
    data[":core:data<br/>Data"]
    domain[":core:domain<br/>Domain"]

    app --> catalog
    app --> data
    app --> designsystem
    catalog --> domain
    catalog --> designsystem
    data --> domain
```

| Module | Layer | Responsibility |
| --- | --- | --- |
| `:core:domain` | Domain | Pure Kotlin: models, `SearchQuery` normalisation, `DomainResult` and `DomainError`, the `CatalogRepository` interface, `SearchObjectsUseCase` and `GetObjectDetailUseCase`. Publishes test fakes. |
| `:core:data` | Data | Ktor client for the V&A API, DTOs and mappers, `InMemoryTtlCache`, and `DefaultCatalogRepository`. Only `dataModule` is public. |
| `:feature:catalog` | Presentation | Search and detail screens, `SearchViewModel` and `DetailViewModel` with their UI states, user-facing strings in English and Spanish. Sees the domain, never the data layer. |
| `:core:designsystem` | Presentation | Theme, tokens and stateless components (`CurioSearchField`, `ObjectCard`, `StatusMessage`, ...). Knows nothing about the domain. |
| `:app` | Composition root | `MainActivity`, Navigation 3 back stack (`CurioNavDisplay`), `CurioApplication`, the Koin graph (`appModule`), the HTTPS-only Coil image loader and the per-app language list. |

A data-flow walk-through of a search and a detail request is in
[docs/architecture.md](docs/architecture.md).

## Main decisions

### Cache

Search results are cached in memory per query and page by `InMemoryTtlCache` inside
`DefaultCatalogRepository`. A valid entry is returned without a network call; an expired one is
fetched again and replaced.

- TTL of 3 minutes, measured on Android's elapsed-realtime clock: it keeps counting while the
  device sleeps, and changing the device time has no effect.
- Keyed by `SearchQuery.cacheKey` and the page number. The cache key is trimmed, with inner
  whitespace (Unicode spaces included) collapsed, and lowercased: "Dragon Robe" and
  " dragon  robe" share their entries.
- Each page expires on its own: a refetched first page leaves later pages that are still valid in
  the cache.
- At most 100 pages; when full, expired entries go first, then the least recently used one.
- Only successes are stored. Failures and cancelled requests leave the cache untouched.
- The mutex guards only map operations; no lock is held across the network call.
- Object details are not cached.

[ADR 0003](docs/adr/0003-in-memory-ttl-cache.md)

### Cancellation

`SearchViewModel` keeps one search `Job`. When the normalised query changes, in the same call that
receives the keystroke, it cancels the running job and replaces the state with `Loading` (or `Idle`
for blank input), then starts a new job that waits 300 ms and calls the use case. Old results leave
the screen immediately, so they cannot be shown under a new query. Before publishing, the job checks
that it is still active and that its query is still the current one, which also covers a callee that
ignores cancellation.

Cancellation is cooperative all the way down: the use case and the repository are suspending calls,
and Ktor aborts the HTTP request when its coroutine is cancelled. `CancellationException` is never
converted into an error: `apiCall`, the one place where exceptions become `DomainError`s, rethrows
it when the caller was cancelled.

The next page is requested in that same job when the user scrolls near the end of the list, so at
most one request runs at a time, repeated scroll events start nothing new, and a new query cancels
a next page in flight just like a first page. A page of a previous query is never appended;
repeated objects are dropped by id. A failed next page keeps the results and ends the list with
"Couldn't load more results" and a retry for that page. Paging is written by hand, without the
Paging library: [ADR 0007](docs/adr/0007-search-pagination.md).

The detail screen follows the same rule: `DetailViewModel` is scoped to its navigation entry, so
leaving the screen clears it and cancels a load still in flight.

[ADR 0002](docs/adr/0002-search-cancellation.md), and the error model in
[ADR 0004](docs/adr/0004-domain-result-and-errors.md).

### Architecture

The Data / Domain / Presentation split is enforced by Gradle modules, not by package names:
dependencies point towards the domain, `:feature:catalog` cannot see `:core:data` (a test asserts
that Ktor is not on its classpath), and the data module's internals are `internal`. The domain is a
pure Kotlin/JVM module with no main dependencies, so Android, Ktor and Compose are out of its
reach, and its tests run on the plain JVM. Tests use fakes rather than mocks:
`FakeCatalogRepository` from the domain's test fixtures records calls and can hold a call open to
test cancellation.

[ADR 0001](docs/adr/0001-module-structure.md),
[ADR 0005](docs/adr/0005-kotlin-first-stack.md) (Koin, Ktor, kotlin.test and fakes).

## Testing

431 tests, all on the JVM (Robolectric for UI); none needs an emulator or the network.

| Layer | What is tested | Tools | Tests |
| --- | --- | --- | --- |
| Domain | Query normalisation (Unicode spaces included) and cache keys, the search page model, both use cases (pages included) against `FakeCatalogRepository`, `DomainResult`, the fake itself | kotlin.test, coroutines-test | 35 |
| Data | Cache expiry boundaries, LRU with expired entries evicted first, concurrency, and a clock that counts deep sleep; repository cache hits, refetch after expiry, failures and cancellations not cached, per page; HTTP requests (the page included), status mapping and cancellation; mapping of recorded API responses, paging info, last page and past it; DI graph | kotlin.test, coroutines-test, `TestTimeSource`, Ktor `MockEngine`, Robolectric | 89 |
| Presentation: logic | `SearchViewModel` (debounce, cancellation, stale results, retry, process death; pagination: append, end of results, one request at a time, de-duplication, next-page error and retry, a new query cancelling a page in flight), `DetailViewModel` (loading, not found, retry, cancellation), formatting of titles, subtitles, makers, dimensions and errors, DI graph, layer boundary | kotlin.test, coroutines-test, Turbine | 61 |
| Presentation: screens | Search (24, including bidi isolation of the query, the footer while loading more and after a failure, when the end is reported, and the scroll position kept on append and recreation) and detail (10) screen semantics and accessibility checks; screenshots of 7 search states and 5 detail states in 5 configurations (60) | Robolectric, Compose UI test, Roborazzi, Accessibility Test Framework | 94 |
| Design system | Component screenshots (120), accessibility (10), color contrast (5), reduced motion (2) | Robolectric, Roborazzi, Accessibility Test Framework | 137 |
| App | End-to-end search, scroll to a second page, open a result and come back (system back and top bar), detail load cancelled on leaving, back on search leaves the app (5); Koin graph verification (2); HTTPS-only image loading (3); image client timeouts and user agent (2); window resizing for the keyboard and launch theme in light and dark (3) | Robolectric, Compose UI test, koin-test, Ktor `MockEngine`, `FakeCatalogRepository` | 15 |

## Quality gates and CI

- Kotlin warnings are errors in every module.
- Android Lint fails on warnings; `lint.xml` turns off only the dependency-version checks.
- ktlint formatting through Spotless.
- Kover requires at least 80% line coverage in `:core:domain` and `:core:data`; the merged report
  leaves out test fixtures and preview support.
- Screenshot comparison fails when more than 1% of an image's pixels differ.
- Koin graph verification and accessibility checks run as ordinary tests.

GitHub Actions ([`.github/workflows/ci.yml`](.github/workflows/ci.yml)) runs the quality gate
above on JDK 21 for every push and pull request to `main` and `develop`, then assembles the
minified release build. Actions are pinned by commit, the token can only read the repository, and
a newer push to a pull request cancels its older run. When it fails, it lists
every screenshot that changed or has no golden, with Roborazzi's difference percentage when there
is one, and uploads reports, test results and screenshot diffs.

## Accessibility and localisation

Color contrast, touch target size, labels, headings and live-region announcements are asserted by
tests; screenshots cover dark theme, 200% font scale and a right-to-left pseudolocale, and the
loading shimmer stops when animations are turned off. The same checks were repeated by hand on an
emulator. The interface is in English and Spanish, selectable per app in the system settings on
Android 13 and later; object data from the museum is in English. Details in
[docs/accessibility.md](docs/accessibility.md) and [docs/design-system.md](docs/design-system.md).

## Trade-offs and what was left out

- **Deep paging.** The API serves about the first 10,000 matches of a query (499 pages of 20); a
  broader query stops there, while the header still shows every match.
- **Disk cache.** Entries live for 3 minutes, so keeping them across process death gains little,
  and results are cheap to fetch again; after process death the saved query is searched again.
- **Adaptive list-detail layout.** The app uses one pane at every width; a two-pane layout for large
  screens is a layout change that does not affect the layers.
- **Baseline profiles.** They need a macrobenchmark module and a device to generate; the app is
  small enough that startup is not a concern yet.
- **In-flight de-duplication.** Two identical searches at the same moment can both reach the
  network; the ViewModel cancels the previous search first, so it does not happen in normal use.
- **Connectivity.** Nothing observes the network: after an offline error, including one at the
  end of the list, "Try again" reloads, and results already on screen stay until the query changes,
  even once their cache entry expires.
- **Language of museum data.** Records come from the museum in English and are shown as they are in
  the Spanish interface too, without a language span, so a Spanish screen reader voice reads them.
- **Phone landscape.** The top bar and search field keep their size, so about two and a half
  results fit on screen; a compact landscape layout was left out.
- **Screenshot tolerance.** Goldens are recorded on macOS and verified on Linux in CI, so up to 1%
  of an image's pixels may differ. A small change, such as one icon, can pass; the semantics tests
  check texts, roles and actions exactly.

## Tech stack

| Area | Library | Version |
| --- | --- | --- |
| Language | Kotlin (JVM target 17) | 2.5.0 |
| Build | Android Gradle Plugin / Gradle | 9.5.3 / 9.9.3 |
| SDK | `minSdk` / `targetSdk` / `compileSdk` | 26 / 37 / 37.1 |
| UI | Jetpack Compose BOM (Material 3) | 2026.12.00 |
| AndroidX | Activity / Lifecycle | 1.13.0 / 2.11.1 |
| Navigation | Navigation 3 | 1.2.2 |
| Concurrency | kotlinx.coroutines | 1.11.0 |
| Dependency injection | Koin (BOM) | 4.2.2 |
| Networking | Ktor client (CIO engine), kotlinx.serialization (through Ktor) | 3.6.2, 1.11.0 |
| Images | Coil 3 over Ktor | 3.7.0 |
| Testing | kotlin.test (JUnit 4), Turbine, Robolectric, Roborazzi | 2.5.0, 1.2.1, 4.18.1, 1.81.0 |
| Quality | Kover / Spotless / ktlint | 0.9.11 / 8.12.0 / 1.8.0 |

Versions are defined in [`gradle/libs.versions.toml`](gradle/libs.versions.toml).

## Attribution and licences

- Object data and images are provided by the Victoria and Albert Museum, London, through the V&A
  Collections API, under the
  [V&A website terms of use](https://www.vam.ac.uk/info/va-websites-terms-conditions) (section 9.3,
  as the API documentation states). They are used here for non-commercial purposes only, and the
  detail screen credits the museum.
- The design system bundles the Fraunces and Inter fonts, both under the SIL Open Font License 1.1.
  The licence texts and sources are in [`core/designsystem/licenses/`](core/designsystem/licenses/).
