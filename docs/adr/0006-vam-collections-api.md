# 0006. Victoria and Albert Museum Collections API

- Status: accepted
- Date: 2026-12-10

## Context

The brief allows any public API, as long as it supports a free-text search and a detail view with
at least three fields. Reviewers must be able to run the app without creating accounts or keys.

## Decision

Use the [V&A Collections API v2](https://developers.vam.ac.uk/guide/v2/welcome.html)
(`https://api.vam.ac.uk/v2/`):

- `GET objects/search?q=…&page_size=20&page=N&images_exist=1` for search, one page of 20 at a
  time ([0007](0007-search-pagination.md)). Only objects with an image are requested, because the
  app is about looking at objects.
- `GET object/{systemNumber}` for the detail.

Reasons:

- A real free-text search endpoint and a separate detail endpoint, which match the two screens.
- No API key or sign-up.
- Images are served through IIIF, with the size in the URL. The app requests 400 × 400 px
  thumbnails and 1600 × 1600 px detail images (`IiifSize`) instead of downloading originals.
- Fast responses (a few hundred milliseconds for a search page).
- Realistically imperfect data: empty-string fields, "Unknown" makers, objects without a title,
  light HTML in descriptions, and a 404 for unknown ids. This exercises mapping and error
  handling instead of hiding them.

## Consequences

- The mappers in `:core:data` normalise the data so the domain never carries empty strings or
  placeholders: blank values become `null`, and so does a maker recorded as "Unknown"; HTML is
  reduced to plain text (`toDisplayText`). The UI falls back from a missing title to the object type, then to
  "Untitled object".
- Object ids are validated (`SystemNumber`: `O` followed by 1 to 12 digits) before they are sent.
- Results are paged by the API; how the app pages through them, and the API's limit on deep
  paging, are in [0007](0007-search-pagination.md).
- The collection data and images are made available under the
  [V&A website terms of use](https://www.vam.ac.uk/info/va-websites-terms-conditions) (the
  developer guide points to section 9.3). Image reuse is limited to non-commercial purposes and
  the museum is credited in the README.

## Alternatives considered

- **The Metropolitan Museum of Art Collection API.** No key either, but search returns only ids,
  so showing a result list takes one extra request per row.
- **Art Institute of Chicago API.** Good search and IIIF images; considered equivalent. The V&A
  data has more gaps, which makes the mapping and empty states more meaningful to demonstrate.
- **APIs that need a key** (for example Harvard Art Museums or TMDB). Would require
  every reviewer to register, or a key committed to the repository.
