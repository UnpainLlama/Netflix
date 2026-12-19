# Backend API v1

Base URL: the deployed `netflix` Worker origin. Unless listed under public/auth setup below, every `/api/v1/*` route requires a Better Auth session via cookie or `Authorization: Bearer <session-token>`.

## Public and auth routes

- `GET /healthz` — Worker health only; does not prove D1 or TMDB health.
- `/api/auth/*` — Better Auth email/password, Google, sessions and two-factor handlers.
- `POST /api/v1/admin/bootstrap` — one-time initial administrator setup; the sole unauthenticated route under `/api/v1`. Requires `x-admin-bootstrap-secret`. The D1 state allows one successful setup; an interrupted setup claim expires after ten minutes. The repository's manually dispatched `Bootstrap first Netflix administrator` workflow calls this route using the Actions secret `ADMIN_INITIAL_PASSWORD`; the password is never a workflow input or logged.
- `GET /api/v1/status` — authenticated session status.
- `GET /api/v1/status/tmdb` — authenticated TMDB credential check against `/configuration`.

## Catalogue and search

| Method | Path | Description |
|---|---|---|
| GET | `/api/v1/catalog/home` | Home hero and weekly trending/popular rows |
| GET | `/api/v1/catalog/recommended` | Daily trending mixed media; people filtered out |
| GET | `/api/v1/catalog/collections/movie` | Trending hero, popular movies and now-playing shelf |
| GET | `/api/v1/catalog/collections/tv` | Popular hero, trending TV and airing-today shelf |
| GET | `/api/v1/catalog/browse?type=movie\|tv&page=1&...` | Discover with validated filters |
| GET | `/api/v1/catalog/keywords?query=...&page=1` | TMDB keyword search |
| GET | `/api/v1/catalog/holidays?page=1` | Christmas movie and TV discovery |
| GET | `/api/v1/search?query=...&page=1` | Multi-search with people filtered out |
| GET | `/api/v1/genres/movie` | Movie genre list |
| GET | `/api/v1/genres/tv` | TV genre list |
| GET | `/api/v1/media/movie/:id` | Movie detail with credits, release dates and videos |
| GET | `/api/v1/media/tv/:id` | TV detail with aggregate credits, ratings and videos |
| GET | `/api/v1/media/:type/:id/recommendations?page=1` | Recommendations, falling back to similar when empty |
| GET | `/api/v1/media/tv/:id/seasons/:season` | TV season and episode details |

Browse filters:
- `genreId`, `keywordId`: numeric IDs separated by comma or pipe.
- `originCountry`: uppercase two-letter country codes.
- `originalLanguage`: lowercase 2–3 character language code.
- `voteAverageGte`: 0–10; `voteCountGte`: 0–1,000,000.
- `releaseYear`: movies; `firstAirYear`: TV; each 1870–2100.
- `dateGte`, `dateLte`: valid `YYYY-MM-DD` date range.
- `runtimeGte`, `runtimeLte`: movie-only minutes, 1–1,000.
- `sortBy`: media-type-specific allow-list. Unsupported or mismatched filters return a structured 400 error.

Catalogue requests use the account's language and region settings. The Worker constructs fixed TMDB v3 paths; callers cannot provide upstream hosts, paths, tokens or arbitrary query strings. TMDB-shaped records are returned for details/browse/search; collection routes return an app-owned `{ hero, sections }` envelope.

## Profiles and watchlists

| Method | Path | Description |
|---|---|---|
| GET | `/api/v1/profiles` | List owned profiles; creates the first profile from the account's registered name if none exist |
| POST | `/api/v1/profiles` | Create profile; maximum five per account |
| PATCH | `/api/v1/profiles/:profileId` | Update an owned profile's display name, avatar key and/or kids flag |
| DELETE | `/api/v1/profiles/:profileId` | Delete an owned profile; last profile cannot be removed |
| GET | `/api/v1/profiles/:profileId/watchlist` | List that profile's watchlist |
| POST | `/api/v1/profiles/:profileId/watchlist` | Add a movie or TV TMDB ID |
| DELETE | `/api/v1/profiles/:profileId/watchlist/:mediaType/:tmdbId` | Remove a watchlist item |

Profile ownership is checked against the authenticated user. D1 uniqueness prevents duplicate items per profile. D1 is canonical; Android Room is a cache. Each profile has its own display name and `avatarKey`; avatar keys identify assets supplied by the Android client (the API does not accept image file uploads). The profile update request accepts `{ "displayName": "Admin", "avatarKey": "avatar-key" }` with either field optional.

## Account preferences

- `GET /api/v1/settings`
- `PUT /api/v1/settings` with one or more of `languageTag`, `regionCode`, and `imageQuality`.

## Administrator API

Admin routes require server-side `role=admin`, TOTP enrollment and an explicit second-factor step-up marker for the current Better Auth session. The marker expires after eight hours. Five failed MFA checks within 15 minutes lock further checks for 15 minutes; this applies only to admin MFA and not ordinary browsing.

- `POST /api/v1/admin/mfa/verify` — body `{"method":"totp","code":"123456"}` or `{"method":"backup","code":"BACKUP-CODE"}`.
- `GET /api/v1/admin/overview`
- `GET /api/v1/admin/users?query=&limit=&offset=`
- `GET /api/v1/admin/users/:userId`
- `POST /api/v1/admin/users/:userId/suspend`
- `POST /api/v1/admin/users/:userId/restore`
- `POST /api/v1/admin/users/:userId/revoke-sessions`
- `DELETE /api/v1/admin/users/:userId`
- `GET /api/v1/admin/audit-logs?limit=`
- `GET /api/v1/admin/system-health`

Admin operations are audited. An administrator cannot suspend, delete or revoke their own account/session through these endpoints; the last administrator cannot be deleted. No impersonation or self-promotion endpoint exists. A separate admin dashboard UI is not in this branch.

## Errors and security

Errors use `{ "error": { "code": "...", "message": "..." }, "requestId": "..." }`. No stack traces, raw upstream error bodies or credentials are returned. Missing Worker TMDB secret maps to `TMDB_NOT_CONFIGURED`; a rejected one maps to `TMDB_AUTH_FAILED`.

The TMDB Read Access Token is a Worker Secret and never reaches Android. Android session tokens must be stored using Keystore-backed encryption. Email verification and password-reset email delivery are not configured in this initial implementation.
