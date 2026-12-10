# 0005. Kotlin-first stack: Koin, Ktor, kotlin.test and fakes

- Status: accepted
- Date: 2026-12-10

## Context

The app needs dependency injection, an HTTP client with JSON parsing, and a test toolkit. The
domain module is pure Kotlin, and the code base should read as one language, without annotation
processors or Java-centric APIs where a Kotlin library does the same job.

## Decision

- **Dependency injection: Koin** (BOM 4.2.2). Each module that has definitions exposes one Koin
  module: `dataModule`, `catalogFeatureModule`, and `imageModule` in `:app`. `appModule` includes
  them and is started in `CurioApplication`. ViewModels are declared with `viewModelOf` (or
  `viewModel { (objectId: String) -> ... }` for `DetailViewModel`, which takes the object id as a
  parameter) and obtained with `koinViewModel()`. The `curio.koin` convention plugin adds the BOM
  and `koin-core`.
- **HTTP: Ktor client** (3.6.2) with the CIO engine and `kotlinx.serialization`. Images load
  through Coil 3's `KtorNetworkFetcherFactory`, so API calls and images use the same HTTP stack
  (each with its own client).
- **Tests: `kotlin.test`** annotations and assertions everywhere, bound to JUnit 4 because
  Robolectric and the Compose test rule need its runner. `kotlinx-coroutines-test` for virtual
  time, Turbine for flow assertions, Ktor's `MockEngine` for HTTP.
- **Fakes, not mocks.** `:core:domain` publishes test fixtures (`java-test-fixtures`):
  `FakeCatalogRepository`, which records calls and can hold a call open with a `CallGate`, and
  sample data builders. `:core:data` tests use `FakeCatalogRemoteDataSource` and `MockEngine`. The
  end-to-end `SearchToDetailTest` runs the real app with only the repository replaced by the same
  fake, loaded over the Koin graph. No mocking library is used.

## Consequences

- No kapt or KSP step, which keeps builds simple. Koin is a small runtime library.
- **Trade-off: Koin resolves the graph at runtime.** A missing definition compiles and would crash
  when the object is first requested. This is mitigated by graph verification tests that run on
  every build: `AppModuleTest`, `DataModuleTest` and `CatalogFeatureModuleTest` call Koin's
  `verify()`, which checks that every constructor parameter of every definition has a definition
  of its own. `verify()` inspects constructors, not the bodies of lambda definitions, so
  `DataModuleTest` also starts `dataModule` and resolves `CatalogRepository`.
  `verify()` is still marked experimental by Koin.
- Ktor's API is suspending and cancellable by design, which the cancellation strategy relies on
  ([0002](0002-search-cancellation.md)). CIO does not consult Android's network security config,
  so HTTPS is enforced in code: the API client only builds requests relative to an `https` base
  URL and does not follow redirects, and `HttpsOnlyInterceptor` refuses non-HTTPS image URLs.
- Fakes are real implementations of the domain interface, so tests exercise behaviour (what was
  returned, what was called, what was cancelled) instead of interaction scripts, and survive
  refactoring of call details.

## Alternatives considered

- **Hilt.** Compile-time graph validation and first-party Android support, at the cost of an
  annotation processor, generated code and annotations on domain classes. The domain module would
  need `javax.inject` or a separate binding module.
- **Retrofit with OkHttp.** Mature and well known; Java-based, and the Kotlin coroutine support is
  an adapter layer. Ktor gives the same with a Kotlin API and a pure Kotlin engine.
- **MockK or Mockito.** Fast to write, but tests then describe calls rather than outcomes, and
  coroutine cancellation is hard to express.
