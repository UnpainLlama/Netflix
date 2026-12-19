# Netflix

Native Android streaming-catalog application with a Cloudflare-backed account and catalogue API.

## Application

- Android package: `com.unpainllama.netflix`
- Native Kotlin, Jetpack Compose, Material 3, MVVM.
- Adaptive screen layouts; dark theme.
- TMDB is the live media metadata source.
- Trailer links open externally; the app does not provide video playback, DRM, or streaming.

## Backend architecture

```text
Android app
  ├─ Better Auth session (Bearer token)
  ├─ Retrofit → Cloudflare Worker / Hono API
  │    ├─ Better Auth (email/password, Google, TOTP)
  │    ├─ D1 (accounts, profiles, watchlists, preferences, audit)
  │    └─ TMDB API (Bearer token held only as Worker Secret)
  └─ TMDB image CDN (direct image requests)
```

- Cloudflare Worker name: `netflix`
- Worker source: `cloudflare/worker/src`
- Wrangler configuration: repository root, `wrangler.jsonc`
- Android domain contract: [docs/DOMAIN_CONTRACTS.md](docs/DOMAIN_CONTRACTS.md)
- API contract: [docs/BACKEND_API.md](docs/BACKEND_API.md)
- Deployment: [docs/CLOUDFLARE_DEPLOYMENT.md](docs/CLOUDFLARE_DEPLOYMENT.md)
- Ten-slice implementation/review record: [docs/BACKEND_IMPLEMENTATION_PLAN.md](docs/BACKEND_IMPLEMENTATION_PLAN.md)

## Account rules

- Sign-in is mandatory; no guest mode.
- Email/password and Google sign-in.
- Public signups always receive the `user` role.
- Administrator role is assigned only through the one-time protected bootstrap.
- Admin endpoints require explicit MFA verification for the current session.
- Maximum five profiles per account; watchlists are profile-scoped.
- Server-side authorization is authoritative. Android-local Room data is a cache, not an authorization source.

## Security

- Never put a TMDB token or Cloudflare API token in source, BuildConfig, Android resources, or chat.
- `TMDB_READ_ACCESS_TOKEN`, `BETTER_AUTH_SECRET`, and OAuth secrets are Cloudflare Worker secrets uploaded by the GitHub deployment workflow from GitHub Actions secrets.
- Cloudflare account credentials belong in GitHub Actions secrets, not tracked files.
- The TMDB Read Access Token previously shared outside its secret store must be revoked and replaced before live catalogue validation.
- `.dev.vars` is local-only and ignored by Git.

## Development and verification

Backend scripts:

- `npm install`
- `npm run backend:check`
- `npm run backend:dev`

Android CI continues to build, lint and run unit tests. Backend CI type-checks the Worker and runs unit tests on the backend branch and pull requests.

## Workstream status

The Cloudflare backend foundation is being developed on `backend/cloudflare-foundation`. It is intentionally separate from `main` and has not been merged. Live D1 provisioning and Worker deployment require the GitHub Actions credentials documented in [Cloudflare deployment](docs/CLOUDFLARE_DEPLOYMENT.md).

The original screen specification remains the UI reference. The old direct-to-TMDB data contract is now a legacy mapping reference; the Worker API is the current network boundary.
