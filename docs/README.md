# Implementation handoff

This directory is the shared contract for parallel UI and Android data-layer development.

## Documents

- [Screen specification](SCREEN_SPECIFICATION.md) — screens, visual hierarchy, interactions, navigation, screen states and explicit exclusions.
- [TMDB API contract](TMDB_API_CONTRACT.md) — endpoint matrix, query behavior, response mapping, image rules, credentials, errors and cache requirements.
- [UI/data integration contract](UI_DATA_INTEGRATION.md) — workstream ownership, screen-state and integration behavior.
- [Domain contracts](DOMAIN_CONTRACTS.md) — canonical Kotlin models, typed catalog queries, repository interfaces, errors and Slice 5 acceptance.

## Project-wide decisions

- Native Android application: Kotlin, Jetpack Compose, Material 3, MVVM, Navigation Compose.
- Package: `com.unpainllama.netflix`; single Android application module.
- TMDB is the only live metadata source. The client calls TMDB directly; there is no custom backend service, authentication service, cloud database or streaming service in scope.
- Local persistence is Room + DataStore. Profile, watchlist and settings behavior must remain replaceable behind interfaces.
- No video playback, player, DRM, streaming, payments or account authentication.
- The screenshot set and Revision 2 requirements define the product. Do not add Netflix-only editorial features or fabricate metadata when TMDB has no corresponding field.
- UI and data layers may be developed independently only against the contracts in these documents. Changes to shared contracts must be agreed and reflected here before implementation diverges.

## Parallel ownership

| Workstream | Owns | Must not own |
|---|---|---|
| UI worker | Compose screens, feature ViewModels, reusable UI, layout, navigation entry points, screen-state rendering and UI tests | Retrofit DTOs, OkHttp configuration, credential encryption, Room entities/DAOs, TMDB transport |
| Data-layer worker | TMDB API, DTOs, mapping, domain repositories, use cases, Room/DataStore, credential provider, caches and repository tests | Feature screen layouts, screenshot-specific Compose components |
| Joint contract | Domain models, repository interfaces, public UI state types, navigation route signatures and acceptance criteria | Duplicated parallel definitions |

## Source of truth and change control

1. Use the public domain contracts in [UI/data integration contract](UI_DATA_INTEGRATION.md); do not expose TMDB DTOs to Compose.
2. Keep nullable fields nullable when TMDB may omit them. Do not turn missing data into invented display values.
3. Every new screen must define loading, content, empty, credential-required and retryable-error behavior as applicable.
4. New API calls must identify the screen/use case, query parameters, pagination requirements, mapping and cache policy.
5. Any intentional deviation from Revision 2 must be recorded here with a reason and agreed by both workstreams.
6. Build, lint and tests must pass on `main` before considering an integration slice complete.

## Verification status

These documents describe the implementation contract. They do not claim that the screens or API integrations are already implemented.

## Official TMDB references

- [Finding data: search, discover and find](https://developer.themoviedb.org/docs/finding-data)
- [Search and query for details](https://developer.themoviedb.org/docs/search-and-query-for-details)
- [Append to response](https://developer.themoviedb.org/docs/append-to-response)
- [Image basics](https://developer.themoviedb.org/docs/image-basics)
- [Movie discover reference](https://developer.themoviedb.org/reference/discover-movie)
- [TV discover reference](https://developer.themoviedb.org/reference/discover-tv)
- [TV season details reference](https://developer.themoviedb.org/reference/tv-season-details)
