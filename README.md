# Curio

Curio is a small Android app, written entirely in Jetpack Compose, for searching the collections of
the Victoria and Albert Museum in London. It searches as you type and lists the matching objects
with a thumbnail, title, maker, place and date.

## Screenshots

_To be added._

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
- For the command line: JDK 21 or later (CI uses Temurin 21; Android Studio's bundled JBR also
  works), and the SDK location in `local.properties` (`sdk.dir=...`) or `ANDROID_HOME`.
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

Everything CI runs, in one command:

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
    app --> domain
    catalog --> domain
    catalog --> designsystem
    data --> domain
```

| Module | Layer | Responsibility |
| --- | --- | --- |
| `:core:domain` | Domain | Pure Kotlin: models, `SearchQuery` normalisation, `DomainResult` and `DomainError`, the `CatalogRepository` interface, `SearchObjectsUseCase` and `GetObjectDetailUseCase`. Publishes test fakes. |
| `:core:data` | Data | Ktor client for the V&A API, DTOs and mappers, `InMemoryTtlCache`, and `DefaultCatalogRepository`. Only `dataModule` is public. |
| `:feature:catalog` | Presentation | Screens, `SearchViewModel` and UI state, user-facing strings. Sees the domain, never the data layer. |
| `:core:designsystem` | Presentation | Theme, tokens and stateless components (`CurioSearchField`, `ObjectCard`, `StatusMessage`, ...). Knows nothing about the domain. |
| `:app` | Composition root | `MainActivity`, `CurioApplication`, the Koin graph (`appModule`) and the Coil image loader. |

A data-flow walk-through of a search and a detail request is in
[docs/architecture.md](docs/architecture.md).

## Main decisions

### Cache

Search results are cached in memory per query by `InMemoryTtlCache` inside
`DefaultCatalogRepository`. A valid entry is returned without a network call; an expired one is
fetched again and replaced.

- TTL of 3 minutes, measured on a monotonic clock, so changing the device time has no effect.
- Keyed by `SearchQuery.cacheKey`: trimmed, inner whitespace collapsed, lowercased. "Dragon Robe"
  and " dragon  robe" share one entry.
- At most 50 entries, least recently used evicted first.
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

302 tests, all on the JVM (Robolectric for UI); none needs an emulator or the network.

| Layer | What is tested | Tools | Tests |
| --- | --- | --- | --- |
| Domain | Query normalisation and cache keys, both use cases against `FakeCatalogRepository`, `DomainResult`, the fake itself | kotlin.test, coroutines-test | 27 |
| Data | Cache expiry boundaries, LRU and concurrency; repository cache hits, refetch after expiry, failures and cancellations not cached; HTTP requests, status mapping and cancellation; mapping of recorded API responses; DI graph | kotlin.test, coroutines-test, `TestTimeSource`, Ktor `MockEngine` | 68 |
| Presentation: logic | `SearchViewModel` (debounce, cancellation, stale results, retry, process death), error and title formatting, DI graph, layer boundary | kotlin.test, coroutines-test, Turbine | 29 |
| Presentation: screen | Search screen semantics and accessibility checks (12), screenshots of 5 states in 5 configurations (25) | Robolectric, Compose UI test, Roborazzi, Accessibility Test Framework | 37 |
| Design system | Component screenshots (120), accessibility (9), color contrast (5), reduced motion (2) | Robolectric, Roborazzi, Accessibility Test Framework | 136 |
| App | Koin graph verification, HTTPS-only image loading | kotlin.test, koin-test | 5 |

## Quality gates and CI

- Kotlin warnings are errors in every module.
- Android Lint fails on warnings; `lint.xml` turns off only the dependency-version checks.
- ktlint formatting through Spotless.
- Kover requires at least 80% line coverage in `:core:domain` and `:core:data`.
- Screenshot comparison fails when more than 1% of an image's pixels differ.
- Koin graph verification and accessibility checks run as ordinary tests.

GitHub Actions ([`.github/workflows/ci.yml`](.github/workflows/ci.yml)) runs the one-line command
above on JDK 21 for every push and pull request to `main` and `develop`, and uploads reports,
test results and screenshot diffs when it fails.

## Accessibility and localisation

Color contrast, touch target size, labels, headings and live-region announcements are asserted by
tests; screenshots cover dark theme, 200% font scale and a right-to-left pseudolocale, and the
loading shimmer stops when animations are turned off. Strings are in English and Spanish. Details
in [docs/design-system.md](docs/design-system.md).

## Trade-offs and what was left out

- **Pagination.** Only the first 20 results are shown; enough to demonstrate search, and paging
  would not change the cache or cancellation decisions.
- **Disk cache.** Entries live for 3 minutes, so keeping them across process death gains little,
  and results are cheap to fetch again; after process death the saved query is searched again.
- **Adaptive list-detail layout.** The app uses one pane at every width; a two-pane layout for large
  screens is a layout change that does not affect the layers.
- **Baseline profiles.** They need a macrobenchmark module and a device to generate; the app is
  small enough that startup is not a concern yet.
- **In-flight de-duplication.** Two identical searches at the same moment can both reach the
  network; the ViewModel cancels the previous search first, so it does not happen in normal use.

## Tech stack

| Area | Library | Version |
| --- | --- | --- |
| Language | Kotlin (JVM target 17) | 2.5.0 |
| Build | Android Gradle Plugin / Gradle | 9.5.3 / 9.9.3 |
| SDK | `minSdk` / `targetSdk` / `compileSdk` | 26 / 37 / 37.1 |
| UI | Jetpack Compose BOM (Material 3) | 2026.12.00 |
| AndroidX | Activity / Lifecycle | 1.13.0 / 2.11.1 |
| Concurrency | kotlinx.coroutines | 1.11.0 |
| Dependency injection | Koin (BOM) | 4.2.2 |
| Networking | Ktor client (CIO engine), kotlinx.serialization | 3.6.2, 1.13.0 |
| Images | Coil 3 over Ktor | 3.7.0 |
| Testing | kotlin.test (JUnit 4), Turbine, Robolectric, Roborazzi | 2.5.0, 1.2.1, 4.18.1, 1.81.0 |
| Quality | Kover / Spotless / ktlint | 0.9.11 / 8.12.0 / 1.8.0 |

Versions are defined in [`gradle/libs.versions.toml`](gradle/libs.versions.toml).

## Attribution and licences

- Object data and images are provided by the Victoria and Albert Museum, London, through the V&A
  Collections API, under the
  [V&A website terms of use](https://www.vam.ac.uk/info/va-websites-terms-conditions) (section 9.3,
  as the API documentation states). They are used here for non-commercial purposes only.
- The design system bundles the Fraunces and Inter fonts, both under the SIL Open Font License 1.1.
  The licence texts and sources are in [`core/designsystem/licenses/`](core/designsystem/licenses/).
