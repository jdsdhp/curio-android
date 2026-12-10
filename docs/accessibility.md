# Accessibility and robustness

What Curio guarantees, how each guarantee is checked on every build, and the checks made by hand
on an emulator. Component-level details are in [design-system.md](design-system.md).

## Guarantees and automatic verification

All of these run on the JVM with `./gradlew test` (screenshot comparison with
`./gradlew verifyRoborazziDebug`, translations with `./gradlew lint`); no emulator is needed.

| Guarantee | Verified by |
| --- | --- |
| Text contrast at least 4.5:1 and non-text contrast at least 3:1, in light and dark themes | `ContrastTest` (WCAG formula over the theme's color pairs) |
| Touch targets of at least 48 dp, a label on every control, contrast of rendered text and images | Accessibility Test Framework checks through `roborazzi-accessibility-check`, failing on warnings: `AccessibilityTest` (components), `SearchScreenTest` and `DetailScreenTest` (whole screens with content, including the search results ending with a failed next page). On the search screen, the pixel-estimated text contrast of the search field is suppressed because it picks up the outline color; the field's colors are checked by `ContrastTest` |
| Screen titles and section titles are headings; each result card is one node with one click action; the result count and the loading indicator are announced politely; while scrolling, "Loading more results" and a failed next page are each announced once, politely, and the count is not announced again when a page is appended; decorative images are hidden | Compose semantics assertions in `AccessibilityTest`, `SearchScreenTest` and `DetailScreenTest` |
| No clipping at 200% font scale, mirrored layout in right-to-left languages, no hardcoded strings, dark theme | Screenshots of every component and of every state of each screen (7 for search, including loading more and a failed next page; 5 for detail) in 5 configurations: light, dark, font scale 2.0, ar-XB (right to left) and en-XA (pseudolocale) |
| The loading shimmer stops when animations are turned off, also on the card that ends the list while the next page loads (the same `SkeletonList`) | `ReducedMotionTest` |
| Every string is translated (English and Spanish) | Android Lint, which fails on a missing translation |

## Manual checks on a device

Run on 2026-12-10 on an API 37 emulator, 1080 × 2400 px at 420 dpi, against the live
API. Touch target sizes come from `adb shell uiautomator dump` bounds (2.625 px per dp).

| Check | Result | Notes |
| --- | --- | --- |
| Font scale 2.0, search and detail | Pass | Cards grow, detail rows stack label above value, the whole detail screen scrolls to the museum link and credit line. Nothing is clipped. |
| Dark theme | Pass | Both screens switch at once; query, results and the open detail are kept across the change. |
| Right to left (forced) | Pass | Layout, icons and the back arrow mirror. The query in the result count ("… results for "teapot"") is wrapped in Unicode isolates, so it stays in one piece with its quotes; before that fix the quotes were split from it. The English sentence itself still runs right to left, an effect of forcing English strings into RTL. The `ar-XB` pseudolocale screenshots show the query in reading order. |
| Spanish (per-app language) | Pass | `cmd locale set-app-locales` switches the interface; museum data stays in English. |
| Rotation with results shown | Pass | Query, results and scroll position survive portrait to landscape and back. |
| Process death in the background | Pass | After `am kill`, reopening restores the query and searches again; with the detail open, the detail and the search behind it are restored. |
| Offline | Pass | Search and detail show "You're offline" with "Try again"; after reconnecting, "Try again" loads the content. The app does not retry on its own when the connection returns. |
| No matches | Pass | "Nothing matches "zzqxvwk". Try a different keyword." |
| Fast typing and superseded searches | Pass | Typing one character at a time, and replacing a query while its request was in flight, always ended with results for the text in the field. |
| Back navigation | Pass | The top bar back button, the system back key and the edge back gesture return to the results with the scroll position kept. |
| Touch targets | Pass | Search field 56 dp high, clear and back buttons 48 × 48 dp, "Try again" and the museum link 48 dp high, result cards at least 88 dp high. |
| Labels | Pass | Icon buttons have descriptions ("Clear search", "Navigate back", localised in Spanish). Thumbnails and the detail image carry no description: they are decorative, and the title next to them names the object. |
| Infinite scroll (2026-12-10, same emulator) | Pass | Scrolling "dragon" (3,418 matches, shown in the header) loaded more than 130 objects, at least seven pages, with no visible pause. With requests to the API held open by a firewall rule, the list ended with the "Loading more results" card. |
| Query changed while a page loads | Pass | With a next page of "dragon" held open, typing "teapot" showed "2,409 results for "teapot"" from the top once the network was back; no "dragon" object appeared, then or 20 seconds later. |
| Offline while scrolling | Pass | In airplane mode the end of the "teapot" results showed "Couldn't load more results", "Check your connection and try again." and "Try again", with the loaded results still above. After reconnecting, "Try again" appended the page and scrolling went on. |
| Rotation with several pages loaded | Pass | About 40 rows down, portrait to landscape and back kept every page and the same first visible row. |
| Process death with several pages loaded | Pass | After `am kill`, reopening searched "teapot" again from page 1. The saved scroll position was past page 1, so the list opened at the end of page 1 and page 2 loaded. |
| Cached repeat search | Pass | With Wi-Fi and mobile data off, searching again for a query fetched less than 3 minutes earlier showed its results; an uncached query showed the offline error. |
