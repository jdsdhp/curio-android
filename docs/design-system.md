# Curio design system

`:core:designsystem` holds Curio's theme and the handful of components its two screens need
(search with results, object detail). The visual direction is **Gallery Wall**: warm gallery-paper
neutrals, an oxblood accent, and a serif headline face that reads like a wall label, so the
museum objects stay the loudest thing on screen.

## Principles

1. **The artwork leads.** Quiet neutral surfaces, one accent color, no dynamic color by default
   (the wallpaper never tints an object photo), and detail images are letterboxed, never cropped.
2. **Accessible by construction.** Every color pair, touch target, heading and announcement is
   asserted by a test, not checked by eye.
3. **Small surface.** Components take strings, primitives and slots, never domain models. Only the
   theme entry point, its token classes, the icons and the components are public; `*Defaults`
   objects and the raw palette are `internal`.

## Token tiers

| Tier | Where | Contents |
| --- | --- | --- |
| Reference | `theme/CurioPalette.kt`, `theme/Type.kt`, `theme/Tokens.kt` (all `internal`) | Raw color ramps named by hue and approximate tone (`Oxblood40`), the bundled font families, the 4 dp grid, durations |
| System | `theme/Color.kt`, `Type.kt`, `Shape.kt`, `Tokens.kt` | Material 3 `ColorScheme` (light and dark, every role set), `Typography`, `Shapes`, plus Curio semantic tokens: `CurioExtendedColors`, `CurioSpacing`, `CurioMotion` |
| Component | `*Defaults` objects next to each component | Sizes and weights that read only system tokens |

Read tokens through the accessor object: `CurioTheme.colorScheme`, `.typography`, `.shapes`,
`.extendedColors`, `.spacing`, `.motion`. Wrap every screen in
`CurioTheme(darkTheme = isSystemInDarkTheme(), dynamicColor = false) { … }`.

[`tokens.json`](tokens.json) lists the same source values in the W3C Design Tokens format
(2025.10), for reference only; nothing generates code from it.

### Color roles and contrast

WCAG 2.2 thresholds: text 4.5:1 (1.4.3), non-text such as borders and icons 3:1 (1.4.11).
`ContrastTest` asserts more pairs than shown here: every text role on every surface container,
every `on*` role on its container, and the fixed roles.

| Pair | Used for | Kind | Light | Ratio | Dark | Ratio |
| --- | --- | --- | --- | --- | --- | --- |
| `onSurface` on `surface` | Body text, titles | text | #1C1B19 / #F7F4EE | 15.68:1 | #E8E3D9 / #141311 | 14.52:1 |
| `onSurfaceVariant` on `surface` | Secondary text, metadata labels, icons | text | #5E5A52 / #F7F4EE | 6.25:1 | #B3ACA0 / #141311 | 8.25:1 |
| `onSurface` on `surfaceContainerLowest` | Card titles | text | #1C1B19 / #FFFFFF | 17.21:1 | #E8E3D9 / #0F0E0C | 15.09:1 |
| `primary` on `surface` | Section titles | text | #8A2B1F / #F7F4EE | 7.82:1 | #F2A38F / #141311 | 9.21:1 |
| `onPrimary` on `primary` | Filled button label | text | #FFFFFF / #8A2B1F | 8.59:1 | #4A140B / #F2A38F | 7.46:1 |
| `onPrimaryContainer` on `primaryContainer` | Tonal containers | text | #3B0904 / #FFDAD2 | 13.21:1 | #FFDAD2 / #6E1F15 | 8.67:1 |
| `secondary` on `surface` | Secondary accent | text | #6B5B4E / #F7F4EE | 5.92:1 | #D9C2B1 / #141311 | 10.88:1 |
| `tertiary` on `surface` | Tertiary accent | text | #665417 / #F7F4EE | 6.72:1 | #DFC46F / #141311 | 10.84:1 |
| `error` on `surface` | Error text | text | #B3261E / #F7F4EE | 5.95:1 | #F2B8B5 / #141311 | 10.87:1 |
| `onError` on `error` | Error button label | text | #FFFFFF / #B3261E | 6.54:1 | #601410 / #F2B8B5 | 7.66:1 |
| `onErrorContainer` on `errorContainer` | Error containers | text | #410E0B / #F9DEDC | 12.77:1 | #F9DEDC / #8C1D18 | 7.17:1 |
| `inverseOnSurface` on `inverseSurface` | Snackbars | text | #F4F0E8 / #32302C | 11.59:1 | #32302C / #E8E3D9 | 10.30:1 |
| `outline` on `surface` | Search field border | non-text | #8C877E / #F7F4EE | 3.25:1 | #7A756B / #141311 | 4.05:1 |
| `primary` on `surfaceContainerLowest` | Focused card and field border | non-text | #8A2B1F / #FFFFFF | 8.59:1 | #F2A38F / #0F0E0C | 9.57:1 |
| `onImagePlaceholder` on `imagePlaceholder` | Missing-image glyph | non-text | #5E5A52 / #E9E4DA | 5.42:1 | #8F897E / #2A2824 | 4.24:1 |

### Type scale

Two variable fonts are bundled in `res/font` (see [licenses](../core/designsystem/licenses/README.md)):
Fraunces with its soft and wonky axes off, and its optical size set per role, and Inter.
Sizes follow the Material 3 baseline and are all in `sp`.

| Roles | Font | Weight | Size / line height (sp) |
| --- | --- | --- | --- |
| `displayLarge`, `displayMedium`, `displaySmall` | Fraunces, opsz 72 | 400 | 57/64, 45/52, 36/44 |
| `headlineLarge`, `headlineMedium`, `headlineSmall` | Fraunces, opsz 36 | 600 | 32/40, 28/36, 24/32 |
| `titleLarge` | Fraunces, opsz 24 | 600 | 22/28 |
| `titleMedium`, `titleSmall` | Inter | 600 | 16/24, 14/20 |
| `bodyLarge`, `bodyMedium`, `bodySmall` | Inter | 400 | 16/24, 14/20, 12/16 |
| `labelLarge`, `labelMedium`, `labelSmall` | Inter | 500 | 14/20, 12/16, 11/16 |

Shapes: 2, 4, 8, 12 and 16 dp radii (extra small to extra large). Spacing: `xs` 4, `s` 8, `m` 16,
`l` 24, `xl` 32 dp.

## Components

| Component | States | Accessibility |
| --- | --- | --- |
| `CurioSearchField` | idle, focused, typing (clear button), disabled | IME action Search; decorative search glyph; labelled 48 dp clear button |
| `ObjectCard` | default, pressed, focused (2 dp primary border), image loading, image error, no image | One merged clickable node that reads title, maker and date; click label "open details"; decorative thumbnail |
| `RemoteImage` | loading, loaded, failed, missing | Decorative when `contentDescription` is null; when described, a failed or missing image adds the state "Image unavailable" |
| `SkeletonList`, `SkeletonCard` | shimmering, static (animations removed) | Cards hidden; the list is one polite, indeterminate progress node, "Loading results" by default; a screen can pass its own description (the search screen uses one card, "Loading more results", while the next page loads) |
| `StatusMessage` | initial, empty, error with retry, offline with retry | Icon, title and body are one polite live region with a heading; the state is carried by icon and words, never color alone |
| `DetailHeader` | with image (letterboxed), without image | Title is a heading |
| `MetadataSection`, `MetadataRow` | label and value side by side; stacked at font scale 1.5 and above; row hidden when the value is missing | Section title is a heading; each row is one node |
| `CurioTopAppBar` | title only, with back | Title is a heading; labelled back button that mirrors in RTL |

Material 3 buttons are used as they are. `RemoteImage` loads through Coil's singleton image
loader. The module depends on `coil-compose` only: to load http(s) URLs, the app adds Coil's Ktor
network fetcher (`coil-network-ktor3`). Curio's app turns off Coil's service-loader discovery and
registers `KtorNetworkFetcherFactory` explicitly in its `SingletonImageLoader.Factory`, behind an
interceptor that refuses anything but HTTPS.

## Guarantees and how they are verified

All checks run on the JVM with Robolectric; no emulator is needed.

| Guarantee | Verified by |
| --- | --- |
| Text ≥ 4.5:1 and non-text ≥ 3:1 in both themes | `ContrastTest` (plain JUnit, WCAG formula) |
| Touch targets ≥ 48 dp, labels on every control, text and image contrast in the rendered UI | `AccessibilityTest`: Accessibility Test Framework through `roborazzi-accessibility-check`, failing on warnings |
| Headings, merged card semantics, live regions, hidden decorative content, missing rows hidden | `AccessibilityTest`: Compose semantics assertions |
| Reduced motion turns the shimmer off | `ReducedMotionTest`: two frames half a cycle apart are identical with "Remove animations" on and differ with it off |
| No clipping at 200% font scale, RTL layout, pseudolocalized strings, dark theme | `ComponentScreenshotTest`: 24 states × 5 configurations (light, dark, font scale 2.0, ar-XB, en-XA) |
| No hardcoded user-visible strings | Defaults in `res/values` with a Spanish translation in `res/values-es`; preview content lives in debug-only resources so pseudolocales apply to it; Lint fails on missing translations |
| Start/end padding and mirrored icons | The ar-XB screenshots |

Previews use the `@CurioPreviews` multipreview annotation (the same five configurations) and live
in the `debug` source set, so they never ship. Images in previews come from a Coil preview
handler that draws a stand-in artwork, so previews and screenshots never touch the network.

## Screenshots

Goldens are committed in `core/designsystem/src/testDebug/screenshots/`.

```bash
./gradlew :core:designsystem:recordRoborazziDebug   # after an intended visual change
./gradlew :core:designsystem:verifyRoborazziDebug   # what CI runs
```

A comparison fails when more than 1% of an image's pixels differ. Font anti-aliasing differences
between macOS and Linux touch only glyph edges, well below that; a color, spacing or string change
is far above it (shifting `primary` by a few tones fails 20 images). When verification fails, the
diff images are in `core/designsystem/build/outputs/roborazzi/` and CI uploads them as an artifact.
