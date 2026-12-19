# Netflix Android App — Implementation Slices

**Repository:** `UnpainLlama/Netflix`  
**Default branch:** `main`  
**Application ID:** `com.unpainllama.netflix`

This document is the implementation roadmap for the native Android Netflix-style frontend. Work is delivered incrementally. Each slice should be modular, backend-ready, reviewable, and committed to `main` after relevant validation.

## Technology and architectural baseline

- Kotlin, Jetpack Compose, Material 3, Navigation Compose
- MVVM, StateFlow, Coroutines, Hilt
- Retrofit, OkHttp, Kotlinx Serialization, Coil 3
- Room and DataStore
- Paging 3 only for Search and More Like This
- JUnit and Compose UI tests
- min SDK 26; Java/JDK 17; portrait orientation; dark theme
- TMDB is the sole live metadata source

## Implementation roadmap

| Slice | Name | Scope and deliverables |
|---:|---|---|
| 0 | Foundation | Android project, package structure, Gradle configuration, dependency catalog, manifest, application/activity, theme and README. |
| 1 | Android CI | GitHub Actions workflow, JDK 17 and Android SDK setup, assemble, lint, unit-test and APK artifact steps. |
| 2 | Profile and navigation groundwork | Profile repository contract, profile selection, loading stage, main-tab state and initial screen placeholders. |
| 3 | Shared UI components | Reusable poster card, content row, poster grid, hero, category menu, top bar, floating bottom navigation, loading/empty/error and credential-required states. |
| 4 | Navigation architecture | Route definitions, navigation graph, tab state restoration, detail navigation, modal overlays and Hilt integration. |
| 5 | Domain models and catalog mapping | Movie, TV, person, genre, season, episode and catalog models; row definitions and category mappings. |
| 6 | TMDB networking | Retrofit/OkHttp client, serialization, API services, DTOs, repository interfaces, image URL handling and endpoint integration. |
| 7 | Credentials and settings foundation | TMDB v3 key and v4 token support, encrypted credential storage, credential validation, request authorization and redacted logging. |
| 8 | Database and local data | Room database, Profile, Watchlist, Favorite, History and SearchHistory entities/DAOs; DataStore foundations. |
| 9 | Home screen | Trending TV hero, dynamic catalog rows, top bar, genre chips and navigation to Shows, Movies and Holidays. |
| 10 | Shows and Movies | Shared data-driven browse screen, category selector, TMDB-backed filtering and three-column poster grids. |
| 11 | Holidays | Holiday hero and TMDB-backed holiday rows mapped from supported keywords; no fabricated editorial collections. |
| 12 | Movie details | Backdrop, metadata, expandable overview, cast, director, local watchlist, rating state, Android share sheet, recommendations and trailers. |
| 13 | TV details and episodes | Backdrop, metadata, seasons, episode cards, cast, creators, local watchlist, rating state, share and recommendations. |
| 14 | Search | Debounced and cancellable multi-search, recommended content, people filtering, result rows and poster grid. |
| 15 | My Netflix | Profile header, downloads empty state, add-to-list card and browse navigation. |
| 16 | Profile management UI | Profile picker refinement, profile sheet, profile switching and supported management entry points. Unsupported management actions remain inert. |
| 17 | Settings completion | Language, region, image quality, credential management, database status/counts, cache clearing and TMDB attribution. |
| 18 | Launch and loading | Android SplashScreen integration, profile picker background, selected-profile loader and initial-content readiness. |
| 19 | Performance and resilience | Lazy loading, image caching, request cancellation, error recovery, configuration-change handling and performance improvements. |
| 20 | Automated tests | Unit, repository, database, ViewModel and Compose UI tests. |
| 21 | Screenshot QA and release | Screenshot comparison, responsive-layout checks, navigation review, permissions audit, release configuration and final build verification. |

## Functional and scope constraints

- No custom backend, cloud database, authentication service, payments, video playback, player, streaming or DRM.
- Do not hardcode user-specific profile names, catalog content, metadata or credentials.
- All catalog and metadata content must come from TMDB; do not invent fields TMDB does not provide.
- Local persistence is limited to the specified Room and DataStore responsibilities.
- Controls without supported functionality remain visually present but inert.
- Only `INTERNET` and `ACCESS_NETWORK_STATE` permissions are allowed.
- Layouts must adapt to available screen space; avoid assumptions about a fixed device width.
- Do not add Netflix-exclusive editorial rows or labels that cannot be supported by TMDB.

## Delivery and validation protocol

For every slice:

1. Inspect the current repository and dependencies.
2. Identify affected files, interfaces and dependencies.
3. Implement the smallest complete increment while preserving modular boundaries.
4. Keep data sources replaceable through interfaces and dependency injection.
5. Add or update tests where applicable.
6. Run the relevant build, lint and test checks; report failures accurately.
7. Commit the completed work to `main`.
8. Record the commit and validation result before starting dependent work.

## Current progress

| Slice | Status |
|---:|---|
| 0 — Foundation | Implemented; build validation remains to be confirmed. |
| 1 — Android CI | Workflow added and obsolete SDK package request corrected; successful run remains to be confirmed. |
| 2 — Profile/navigation groundwork | Initial repository contract and navigation flow implemented; further integration is planned. |
| 3 — Shared UI components | Initial component set and main-shell integration implemented; refinements and validation remain. |
| 4–21 | Not started. |

**Next milestone:** Complete and validate Slice 3, then implement Slice 4 before beginning TMDB-backed catalog integration.
