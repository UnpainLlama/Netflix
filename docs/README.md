# Implementation handoff

## Current architecture (2026-12-18)

The Android app is a native Kotlin/Compose client. All TMDB metadata requests go through the Cloudflare Worker API; the TMDB read token is never stored on the device. The Android client authenticates with Better Auth and sends a bearer session token to authenticated API routes.

The backend implementation is currently on the non-merged branch `backend/cloudflare-foundation`. See [the ten-slice implementation and review record](BACKEND_IMPLEMENTATION_PLAN.md).

## Current documents

- [Backend API v1](BACKEND_API.md) — authentication, catalog, search, profiles, watchlists, preferences, and administrator endpoints.
- [Cloudflare deployment](CLOUDFLARE_DEPLOYMENT.md) — GitHub Actions credentials, Worker secrets, D1 provisioning and deployment.
- [Backend implementation plan](BACKEND_IMPLEMENTATION_PLAN.md) — ten slices, current state, review findings and acceptance checklist.
- [Screen specification](SCREEN_SPECIFICATION.md) — screen inventory, interactions, layout and navigation requirements.
- [TMDB API contract](TMDB_API_CONTRACT.md) — historical TMDB endpoint and media-field mapping; the direct Android transport and credential sections are superseded by Backend API v1.
- [UI/data integration contract](UI_DATA_INTEGRATION.md) — Android/Worker integration, data ownership and API behavior.
- [Domain contracts](DOMAIN_CONTRACTS.md) — canonical Kotlin models, typed catalog queries, repository interfaces and result states.

## Product decisions

- Android package: `com.unpainllama.netflix`.
- Kotlin, Jetpack Compose, Material 3, MVVM and Navigation Compose.
- Mandatory sign-in; no guest access.
- Email/password and Google identity.
- Server-owned roles: `user` by default and `admin` only through protected one-time setup.
- Up to five account profiles, with per-profile watchlists.
- Cloudflare Workers + Hono + D1; Better Auth for user sessions and TOTP.
- Room and DataStore remain Android-local cache and client preferences; server data is canonical for accounts, profiles, watchlists and synced settings.
- No playback, DRM, downloads, payment, or video streaming backend.
- TMDB artwork is loaded from its image CDN; metadata is fetched through the Worker API.

## Ownership boundaries

| Workstream | Owns |
|---|---|
| Android UI | Compose screens, feature ViewModels, presentation state, navigation and UI tests |
| Android data | Retrofit Worker API client, Better Auth client/session storage, domain mapping, Room cache, DataStore, Paging and repository tests |
| Cloudflare backend | Better Auth, Hono API, D1 migrations, TMDB proxy/cache, profile/watchlist/settings API, admin authorization/audit, deployment |
| Admin web client | Separate dashboard consuming the MFA-gated admin API |

Never expose TMDB DTOs, Room entities, Retrofit services, Better Auth implementation types or D1 rows directly to Compose screens.

## Security rules

- Do not commit secrets. Worker secrets are injected by GitHub Actions; local values belong in ignored `.dev.vars`.
- An Android bearer session token must be protected using Android Keystore-backed encryption.
- The TMDB read token stays in the Worker and is never returned to clients.
- Public registration cannot choose or update a role.
- Admin API authorization is enforced server-side; client-side role checks are presentation only.
- Do not implement impersonation or self-promotion.

## Historical contract notice

The older TMDB direct-client and in-memory profile/watchlist instructions in the earlier handoff documents predate the account/backend decision. Use the backend API and the addenda in those documents for new integration work. Do not restore direct Android-to-TMDB requests or client-held TMDB credentials.
