# Backend implementation plan and delivery record

Implementation branch: `backend/cloudflare-foundation`. This is a standalone feature branch; it has not been merged to `main`.

## Product and technical decisions

- Native Android Kotlin + Jetpack Compose remains the client.
- Sign-in is mandatory. No guest access.
- Email/password and Google identity.
- Public registration always receives the server-owned `user` role. The `admin` role is provisioned once through a protected setup flow.
- Up to five profiles per account; profile-specific watchlists.
- Cloudflare Workers + Hono + TypeScript + D1.
- Better Auth for identity, bearer sessions, Google sign-in, TOTP and backup codes. Passwordless/social accounts are allowed to enrol TOTP so Google-only administrators can meet the MFA requirement.
- TMDB v4 Read Access Token exists only as a Cloudflare Worker Secret.
- Android → Worker API → TMDB; TMDB artwork is loaded directly from the image CDN.
- Room is a cache, not the source of truth for server-owned data.
- No custom rate limit for routine browsing; admin MFA receives a separate account-scoped failed-attempt lockout.

## Ten implementation slices

| Slice | Scope | Status |
|---|---|---|
| 1 | Worker scaffold, Hono routing, CORS, request IDs, health and safe errors | Implemented; Wrangler bundle dry-run passed on an earlier revision |
| 2 | Better Auth, D1 auth schema, email/password, Google OAuth, bearer sessions and TOTP | Implementation and schema added; live auth/D1 integration still required |
| 3 | Server-only TMDB proxy, restricted upstream paths, safe errors and edge caching | Implemented; tests cover Bearer header use, missing/rejected credential and absence from URL |
| 4 | Home, collections, trending, browse filters, keywords, search, genres, details, recommendations and seasons | Implemented; live TMDB contract tests still required |
| 5 | Account-owned profiles and five-profile cap | Implemented; SQLite schema invariants added to CI |
| 6 | Profile-scoped watchlist CRUD and ownership enforcement | Implemented; two-account integration tests still required |
| 7 | Cloud-synced account preferences | Implemented; live integration tests still required |
| 8 | One-time admin bootstrap, MFA step-up/lockout, moderation, audit and system health | API implemented; live D1/Better Auth proof and dashboard UI still outstanding |
| 9 | Backend CI and GitHub Actions deployment with D1 provisioning | Workflow added; secrets and production deployment are not verified |
| 10 | API, deployment, security and Android integration documentation | Updated to Worker-backed architecture and current routes |

## Review findings and remaining work

1. CI runs Wrangler type generation, TypeScript checking, Vitest, Python/SQLite migration invariant checks and Wrangler deploy dry-run. A prior revision passed; all final review changes require the newest branch CI run to pass before merge.
2. Better Auth/D1 needs live tests for registration, login, Google ID-token exchange, session revocation, TOTP setup and step-up verification.
3. Email verification and password-reset delivery are not enabled because no verified transactional sender/domain has been configured.
4. Google ID-token configuration accepts Web and Android client IDs. Validate web OAuth callback and Android Credential Manager exchange in a real app.
5. GitHub Actions needs secrets `CLOUDFLARE_API_TOKEN`, `CLOUDFLARE_ACCOUNT_ID`, `BETTER_AUTH_SECRET`, `TMDB_READ_ACCESS_TOKEN`, `GOOGLE_CLIENT_SECRET`, `ADMIN_BOOTSTRAP_SECRET`, plus variables `GOOGLE_WEB_CLIENT_ID` and `GOOGLE_ANDROID_CLIENT_ID`. Source-control tools cannot inspect secret values.
6. The previously disclosed TMDB token is compromised. Revoke it, issue a replacement and store only that value in GitHub Actions secret `TMDB_READ_ACCESS_TOKEN`.
7. Worker name `netflix` and Wrangler config location at repo root match the existing Cloudflare project/build root.
8. The separate admin dashboard is not included. There is no impersonation or user self-promotion.
9. Only public TMDB metadata is cached. Cache failures fall back to TMDB. Observe actual cache performance after deployment.
10. The `workers.dev` account subdomain must be enabled in Cloudflare if not already active; repository code cannot change this account-level setting.
11. Production deploy is guarded to `main`; feature branches and pull requests validate only. This preserves the explicit no-merge instruction.
12. Disable Cloudflare's competing native Git deployment only after GitHub Actions deployment has been proven.
13. Email delivery, live D1 verification, native Android auth, admin dashboard UI and Android Room/DataStore repository integration remain outstanding.

## Acceptance checklist

- [ ] Latest backend CI passes after all current changes.
- [x] Earlier Wrangler bundle dry-run passed on the backend foundation.
- [ ] D1 `netflix-db` is provisioned and migrations apply remotely.
- [ ] Worker `netflix` is deployed and `/healthz` responds.
- [ ] Newly rotated TMDB token passes authenticated `/api/v1/status/tmdb`.
- [ ] Email/password and Google login are verified end-to-end.
- [ ] Admin bootstrap succeeds once; stale claims can be retried and a second bootstrap is rejected.
- [ ] TOTP step-up, eight-hour session marker and five-attempt lockout are verified live.
- [ ] Five-profile cap, profile ownership and per-profile watchlist isolation pass two-account tests.
- [ ] Email verification and password recovery work through a configured sender.
- [ ] Android repositories use the Worker API and Keystore-backed sessions.
- [ ] Separate admin dashboard is implemented and verified.
