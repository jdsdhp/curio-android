# Accessibility and robustness

What Curio guarantees, how each guarantee is checked on every build, and the checks made by hand
on an emulator. Component-level details are in [design-system.md](design-system.md).

## Guarantees and automatic verification

All of these run on the JVM with `./gradlew test` (screenshot comparison with
`./gradlew verifyRoborazziDebug`, translations with `./gradlew lint`); no emulator is needed.

| Guarantee | Verified by |
| --- | --- |
| Text contrast at least 4.5:1 and non-text contrast at least 3:1, in light and dark themes | `ContrastTest` (WCAG formula over the theme's color pairs) |
| Touch targets of at least 48 dp, a label on every control, contrast of rendered text and images | Accessibility Test Framework checks through `roborazzi-accessibility-check`, failing on warnings: `AccessibilityTest` (components), `SearchScreenTest` and `DetailScreenTest` (whole screens with content). On the search screen, the pixel-estimated text contrast of the search field is suppressed because it picks up the outline color; the field's colors are checked by `ContrastTest` |
| Screen titles and section titles are headings; each result card is one node with one click action; the result count and the loading indicator are announced politely; decorative images are hidden | Compose semantics assertions in `AccessibilityTest`, `SearchScreenTest` and `DetailScreenTest` |
| No clipping at 200% font scale, mirrored layout in right-to-left languages, no hardcoded strings, dark theme | Screenshots of every component and of 5 states of each screen in 5 configurations: light, dark, font scale 2.0, ar-XB (right to left) and en-XA (pseudolocale) |
| The loading shimmer stops when animations are turned off | `ReducedMotionTest` |
| Every string is translated (English and Spanish) | Android Lint, which fails on a missing translation |

## Manual checks on a device

Run on 2026-12-10 on an API 37 emulator, 1080 × 2400 px at 420 dpi, against the live
API. Touch target sizes come from `adb shell uiautomator dump` bounds (2.625 px per dp).

| Check | Result | Notes |
| --- | --- | --- |
| Font scale 2.0, search and detail | Pass | Cards grow, detail rows stack label above value, the whole detail screen scrolls to the museum link and credit line. Nothing is clipped. |
| Dark theme | Pass | Both screens switch at once; query, results and the open detail are kept across the change. |
| Right to left (forced) | Pass | Layout, icons and the back arrow mirror. The query in "20 results for "teapot"" is wrapped in Unicode isolates, so it stays in one piece with its quotes; before that fix the quotes were split from it. The English sentence itself still runs right to left, an effect of forcing English strings into RTL. The `ar-XB` pseudolocale screenshots show the query in reading order. |
| Spanish (per-app language) | Pass | `cmd locale set-app-locales` switches the interface; museum data stays in English. |
| Rotation with results shown | Pass | Query, results and scroll position survive portrait to landscape and back. |
| Process death in the background | Pass | After `am kill`, reopening restores the query and searches again; with the detail open, the detail and the search behind it are restored. |
| Offline | Pass | Search and detail show "You're offline" with "Try again"; after reconnecting, "Try again" loads the content. The app does not retry on its own when the connection returns. |
| No matches | Pass | "Nothing matches "zzqxvwk". Try a different keyword." |
| Fast typing and superseded searches | Pass | Typing one character at a time, and replacing a query while its request was in flight, always ended with results for the text in the field. |
| Back navigation | Pass | The top bar back button, the system back key and the edge back gesture return to the results with the scroll position kept. |
| Touch targets | Pass | Search field 56 dp high, clear and back buttons 48 × 48 dp, "Try again" and the museum link 48 dp high, result cards at least 88 dp high. |
| Labels | Pass | Icon buttons have descriptions ("Clear search", "Navigate back", localised in Spanish). Thumbnails and the detail image carry no description: they are decorative, and the title next to them names the object. |
| Cached repeat search | Pass | With Wi-Fi and mobile data off, searching again for a query fetched less than 3 minutes earlier showed its results; an uncached query showed the offline error. |
