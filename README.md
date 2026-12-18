# Netflix

Native Android streaming-catalog frontend based on the supplied 49-screen reference set.

## Confirmed project decisions

- Android application name: **Netflix**
- Package ID: `com.unpainllama.netflix`
- Single working environment: the default `main` branch; no staging or production environments.
- Native Kotlin + Jetpack Compose, Material 3, MVVM.
- Responsive layouts: use window constraints and adaptive Compose sizing rather than assuming a fixed 360 dp device width.
- Dark theme only.
- TMDB is the only live metadata source.
- No backend, account authentication, video playback, or embedded player.
- Reproduce only screenshot-backed UI, plus TMDB Settings and the local database placeholder.
- Omit content and labels TMDB cannot supply; do not fabricate metadata.

## Behaviour decisions

- Category selection updates the selected chip and displays a three-column poster grid.
- My List writes a local `WatchlistEntity`.
- Trailer play opens the corresponding YouTube page externally; it does not play video inside the app.
- Use `main` as the sole development environment.

## Project status

Initial repository setup. Implementation will proceed in small, buildable increments.

## Developer handoff

Implementation contracts for parallel UI and Android data-layer work are maintained in [docs/](docs/README.md):

- [Screen specification](docs/SCREEN_SPECIFICATION.md)
- [TMDB API contract](docs/TMDB_API_CONTRACT.md)
- [UI/data integration contract](docs/UI_DATA_INTEGRATION.md)

These documents define the screen inventory, interactions, TMDB endpoint mapping, shared domain/repository contracts, error states, persistence rules and workstream ownership.
