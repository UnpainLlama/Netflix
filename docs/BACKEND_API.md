# Backend API v1 contract

Base URL: deployed Worker origin.

All `/api/v1/*` routes require a Better Auth session, sent by secure cookie or `Authorization: Bearer <session-token>`, except one-time `POST /api/v1/admin/bootstrap`. Auth handlers are under `/api/auth/*`; public health is `GET /healthz`.

## Authentication

- Email/password registration and sign-in are provided by Better Auth.
- Google OAuth is enabled when the Web OAuth client ID and client secret are configured. The provider accepts ID tokens from both the configured Web and Android client IDs.
- Native Android uses Credential Manager to obtain a Google ID token and sends it through Better Auth's documented `signIn.social({ provider: "google", idToken: { token, accessToken } })` flow.
- Bearer sessions use Better Auth's bearer plugin. Store Android session tokens encrypted with Android Keystore.
- TOTP and backup codes are provided by Better Auth two-factor.
- Public registration cannot set a role. Admin role assignment is restricted to the one-time bootstrap endpoint.
- Email verification and password-reset delivery are not yet configured.

## Catalogue

| Method | Path | Description |
|---|---|---|
| GET | `/api/v1/status` | Authenticated API status |
| GET | `/api/v1/status/tmdb` | Test server-side TMDB credential against `/configuration` |
| GET | `/api/v1/catalog/home` | Hero and initial trending/popular rows |
| GET | `/api/v1/catalog/browse?type=movie\|tv&page=1&genreId=<id>` | Discover/browse |
| GET | `/api/v1/catalog/holidays?page=1` | Resolve Christmas keyword and discover movie/TV results |
| GET | `/api/v1/search?query=...&page=1` | Multi-search with people filtered out |
| GET | `/api/v1/genres/movie\|tv` | Genre list |
| GET | `/api/v1/media/movie/:id` | Movie detail with credits, release dates and videos |
| GET | `/api/v1/media/tv/:id` | TV detail with aggregate credits, ratings and videos |
| GET | `/api/v1/media/:type/:id/recommendations?page=1` | Recommendations, falling back to similar |
| GET | `/api/v1/media/tv/:id/seasons/:season` | TV season and episode data |

Catalog calls use account language/region preferences where relevant. TMDB paths are built from fixed server-owned templates; clients cannot submit arbitrary upstream URLs. IDs, query lengths, media types and page numbers are validated. Metadata is cached with short TTLs for search and longer TTLs for stable catalog/detail resources.

## Profiles and watchlists

| Method | Path | Description |
|---|---|---|
| GET | `/api/v1/profiles` | List profiles; creates a default profile if none exist |
| POST | `/api/v1/profiles` | Create profile; maximum five per account |
| PATCH | `/api/v1/profiles/:profileId` | Update owned profile |
| DELETE | `/api/v1/profiles/:profileId` | Delete owned profile; last profile cannot be removed |
| GET | `/api/v1/profiles/:profileId/watchlist` | List profile watchlist |
| POST | `/api/v1/profiles/:profileId/watchlist` | Add movie or TV media ID |
| DELETE | `/api/v1/profiles/:profileId/watchlist/:mediaType/:tmdbId` | Remove watchlist entry |

Every profile ID is checked against the authenticated account. Database uniqueness prevents duplicate media entries per profile.

## Preferences

- `GET /api/v1/settings`
- `PUT /api/v1/settings` with any subset of `languageTag`, `regionCode`, and `imageQuality`.

## Administrator API

Every endpoint below requires server-side `role=admin`, TOTP enabled, and an eight-hour step-up verification marker for the current Better Auth session.

- `POST /api/v1/admin/bootstrap` — one-time initial admin setup; requires `x-admin-bootstrap-secret`. No auth session is required for this endpoint; after use, remove the bootstrap secret from GitHub Actions and Cloudflare.
- `POST /api/v1/admin/mfa/verify` — requires an admin session; body is `{"method":"totp","code":"123456"}` or `{"method":"backup","code":"BACKUP-CODE"}`. The marker expires after eight hours.
- `GET /api/v1/admin/overview`
- `GET /api/v1/admin/users?query=&limit=&offset=`
- `GET /api/v1/admin/users/:userId`
- `POST /api/v1/admin/users/:userId/suspend`
- `POST /api/v1/admin/users/:userId/restore`
- `POST /api/v1/admin/users/:userId/revoke-sessions`
- `DELETE /api/v1/admin/users/:userId`
- `GET /api/v1/admin/audit-logs?limit=`
- `GET /api/v1/admin/system-health`

There is deliberately no impersonation endpoint or public role-promotion operation. The admin dashboard is a separate web client and is not included in this API branch.

## Errors

All failures use `{ "error": { "code": "...", "message": "..." }, "requestId": "..." }`. Stack traces, upstream response bodies and credentials are not returned.
