# 0001. Module structure and dependency rule

- Status: accepted
- Date: 2026-12-10

## Context

The brief asks for a clear separation of Data, Domain and Presentation. In a single module that
separation is a naming convention: nothing stops a composable from importing the HTTP client or a
DTO. The app is small, so the structure must also stay cheap to build and easy to read.

## Decision

Five Gradle modules, each mapped to one layer or role:

| Module | Layer | Depends on |
| --- | --- | --- |
| `:core:domain` | Domain | nothing (Kotlin standard library only) |
| `:core:data` | Data | `:core:domain` |
| `:feature:catalog` | Presentation (screens, ViewModels) | `:core:domain`, `:core:designsystem` |
| `:core:designsystem` | Presentation (theme, components) | nothing project-internal |
| `:app` | Composition root | `:feature:catalog`, `:core:data`, `:core:designsystem` |

The dependency rule is that dependencies point inwards, towards the domain:

- `:core:domain` is a pure Kotlin/JVM module (`curio.jvm.library`) with no main dependencies, so it
  cannot reference Android types, and Ktor and Compose are not on its classpath.
- `:feature:catalog` does not depend on `:core:data`. It sees only the `CatalogRepository`
  interface and the use cases. `CatalogModuleTest` asserts that `io.ktor.client.HttpClient` is not on
  its test classpath.
- Inside `:core:data`, everything except `dataModule` is `internal`, so `:app` can install the
  module but cannot reach the repository implementation, the cache or the DTOs.
- `:core:designsystem` takes strings, primitives and slots, never domain models.
- `:app` is the only module that sees both sides. `appModule` includes `dataModule` (which binds
  `CatalogRepository`), `catalogFeatureModule` (`SearchObjectsUseCase`, `GetObjectDetailUseCase`,
  `SearchViewModel` and `DetailViewModel`) and `imageModule` (the Coil image loader). Navigation
  between the two screens (`CurioNavDisplay`) also lives in `:app`, so the feature module exposes
  `SearchRoute` and `DetailRoute` with callbacks and knows nothing about the back stack.

Build settings are shared through convention plugins in `build-logic`
(`curio.android.application`, `curio.android.library`, `curio.android.compose`,
`curio.jvm.library`, `curio.koin`) and a version catalog.

## Consequences

- A layering mistake is a compile error, not a review comment.
- Domain logic and its tests run on the plain JVM, without Robolectric.
- Gradle compiles independent modules in parallel and caches them separately.
- Five build files instead of one. The convention plugins keep each of them short.
- Use cases live in `:core:domain` but are registered in Koin by the feature module that runs them
  (`catalogFeatureModule`), because the domain module has no DI dependency.

## Alternatives considered

- **Single module with packages per layer.** Simplest, but the separation is not enforced.
- **One module per layer per feature** (`:feature:catalog:data`, `:feature:catalog:domain`, ...).
  Useful with many features; with one feature it only adds build files.
- **Domain as an Android library.** Would allow Android types to leak into the domain and would
  make its tests slower.
