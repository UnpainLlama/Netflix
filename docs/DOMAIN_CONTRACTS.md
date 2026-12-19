# Shared domain contracts (Slice 5)

This document is the implementation reference for the types and repository interfaces in
`app/src/main/java/com/unpainllama/netflix/domain/`. The Kotlin source is authoritative if
this document and an example drift.

## Ownership

The domain package contains transport-independent models, typed catalog query definitions,
repository interfaces and shared result states. It must not depend on Compose, Retrofit,
OkHttp, Room, DataStore or TMDB response DTOs.

The data-layer workstream implements the repository interfaces, maps TMDB/Room/DataStore
records into domain types and owns all transport/persistence details. The UI workstream maps
domain models into presentation state and Compose UI. Feature UI must not import data-layer
DTOs, DAOs or entities.

## Media identity and summaries

- `MediaId(value, type)` is the only canonical media identity. Its value must be positive.
  Movie and TV IDs must never be used interchangeably.
- `MediaType` is `Movie` or `Tv`.
- `MediaSummary` is shared by catalog, search, details, recommendations and watchlist.
- Missing TMDB overview, artwork, date, rating, vote count and popularity remain nullable.
- Dates stay as parseable ISO strings at this boundary. Formatting belongs in presentation.
- Cast, trailer, movie/TV details, season and episode records are normalized domain models.
  Missing optional metadata is not to be invented.

`CatalogTitle` remains only as a temporary presentation projection for existing poster/hero
Compose components. New ViewModels and repositories should use `MediaSummary` and map it
with `CatalogTitle.from(summary)` only at the UI-component boundary. Its media ID is Long.

## Catalog queries and rows

`BrowseCategory` defines the exact product vocabulary from the screen specification. It does
not contain TMDB genre IDs, keyword IDs or region-specific mappings. The data layer resolves
those from TMDB and the selected app settings.

`CatalogFilter` provides typed inputs for genres, resolved keyword IDs, keyword text to be
resolved, origin country, original language, quality intent with data-layer defaults, rolling freshness windows,
runtime ranges and year ranges. `CatalogQuery` combines a media type, source, filters, sorting
and page. Data code converts this structure to TMDB endpoint/parameter combinations.

`RowCatalog` supplies stable row IDs, presentation resource keys and filter recipes. Resource
keys are not final visible copy; the UI maps them to the screenshot-approved row labels.
Keyword-based rows are optional. The data layer resolves keyword text through
`/search/keyword`; if no useful ID/results exist, it omits the row. Do not invent keyword IDs,
fill empty rows with unrelated popular titles, or introduce hand-picked franchises/episodes.

The Home repository contract separates initial startup from later row loading:
`getHomeCatalog()` returns the hero and the initial row(s) needed for first render;
`getHomeSection(sectionId)` loads later rows on demand as they approach the viewport.
Only Home's actual first-render content should trigger the profile readiness callback.

## Repository interfaces

- `CatalogRepository`: Home/browse/holiday catalogs, on-demand Home rows, Search and More
  Like This paging, details, TV seasons/episodes, recommended titles and genres.
- `ProfileRepository`: observable profiles/selected profile plus suspendable selection.
- `WatchlistRepository`: local My List observation and mutations keyed by typed MediaId.
- `SettingsRepository`: preferences, credential test/save/status, cache clearing and database
  status. Credential observations expose status/type, never the credential value.

Paging 3 is intentionally used only by Search and More Like This. Home and browse use
bounded catalog sections; do not add Paging 3 to every row.

## Errors and screen state

Repositories report stable `AppDataError` values through `AppDataException`; they must not
expose raw Retrofit/OkHttp exception messages or request/credential data to Compose.
`UiLoadState` distinguishes Loading, Content, Empty, CredentialRequired and Error. A network
failure is not Empty, and missing credentials are not Empty.

`TmdbCredentialInput` is deliberately not a data class and redacts its value from
`toString()`. It is still sensitive input: the data layer must not log or persist it in plain
text. Persist accepted credentials using the documented Android Keystore/DataStore flow.

## Slice 5 acceptance

- [x] Canonical media/profile/settings models exist in domain.
- [x] Repository interfaces are public and transport independent.
- [x] Browse categories and typed catalog filters are defined.
- [x] Home row templates use stable IDs and no invented TMDB keyword IDs.
- [x] UI-facing CatalogTitle is a projection, not a second domain model.
- [x] Unit tests cover key invariants and catalog vocabulary.
- [ ] Data-layer implementations and TMDB mapping are Slice 6 onward.
