# Backend implementation plan and delivery record

Implementation branch: `backend/cloudflare-foundation`. This work is intentionally not merged into `main`.

## Decisions

- Android remains a native Kotlin/Compose client.
- Mandatory sign-in; no guest access.
- Email/password and Google sign-in.
- Roles are server-owned: public registration always creates `user`; admin assignment is restricted to one-time bootstrap.
- Up to five profiles per account; watchlists are isolated by profile.
- Cloudflare Workers, Hono, TypeScript and D1.
- Better Auth is the account/session layer with bearer sessions and TOTP + backup codes.
- TMDB Read Access Token exists only as a Cloudflare Worker Secret. Android calls the application API; TMDB image CDN URLs are loaded directly by Android.
- No general custom rate limit for routine catalogue browsing. Authentication protections still apply.

## Ten implementation slices

| Slice | Scope | Delivery status |
|---|---|---|
| 1 | Worker scaffold, Hono routing, CORS, request IDs and safe error handling | Source added; CI verification pending |
| 2 | Better Auth, D1 core schema, email/password, Google OAuth, bearer sessions and TOTP | Configuration + migration added; live flow verification pending |
| 3 | Server-side TMDB token, restricted v3 paths and edge caching | Source + tests added; token rotation and live verification pending |
| 4 | Catalog, browse, search, genre, details, recommendation fallback and season API | Routes added; DTO contract/integration testing pending |
| 5 | Account-owned profiles and five-profile limit | Routes + schema added; integration tests pending |
| 6 | Profile-scoped watchlist CRUD and ownership checks | Routes + schema added; integration tests pending |
| 7 | Cloud-synced account preferences | Routes + schema added; integration tests pending |
| 8 | One-time admin bootstrap, MFA-gated admin API, moderation, audit and health | API foundation added; end-to-end MFA proof and dashboard UI pending |
| 9 | CI and GitHub Actions deployment with D1 provisioning/migrations | Workflows added; live credentials and deploy verification pending |
| 10 | API, deployment and security documentation | Documentation added; review pending |

## Review findings and known follow-ups

1. This is a first implementation pass, not a production sign-off. A green TypeScript check, unit tests and live integration tests are required before merge.
2. Admin endpoints fail closed unless the authenticated account has role `admin`, TOTP enabled, and the active session is marked as two-factor verified. Verify the exact session field emitted by the installed Better Auth version end-to-end before exposing the admin dashboard.
3. Email verification and password-reset delivery are not yet configured; they need a verified transactional email sender and domain.
4. Google sign-in is conditionally enabled when the Web OAuth client ID and client secret are configured. Native Android ID-token sign-in must use the Better Auth-supported ID-token flow with the Web OAuth client ID as audience; do not assume the ordinary browser redirect flow is sufficient.
5. Cloudflare account resources can be provisioned by GitHub Actions only when repository secret `CLOUDFLARE_API_TOKEN` and variable `CLOUDFLARE_ACCOUNT_ID` exist. The integration does not expose secret values.
6. A previously disclosed TMDB token is compromised. Revoke it at TMDB and store its replacement as the Worker Secret `TMDB_READ_ACCESS_TOKEN`.
7. The Worker is named `netflix` to match the Cloudflare dashboard setup. Wrangler configuration remains at repository root to match the current Cloudflare build root.
8. The admin dashboard is a separate web client and is not included in this Worker branch. The API intentionally has no impersonation or self-promotion endpoint.
9. The worker uses Cloudflare Cache API for TMDB metadata only. It does not cache authenticated profile/watchlist/settings data.
10. Cloudflare's account-level `workers.dev` subdomain setting cannot be toggled by a repository workflow; enable it in Workers & Pages if it is not already active.

## Acceptance checklist

- [ ] Backend CI passes on this branch.
- [ ] D1 is created and the migration applies remotely.
- [ ] Worker deployment completes to `netflix`.
- [ ] `/healthz` responds successfully.
- [ ] A newly rotated TMDB token validates through authenticated `/api/v1/status/tmdb`.
- [ ] Email/password registration and login are proven end-to-end.
- [ ] Google browser OAuth and native ID-token sign-in are proven end-to-end.
- [ ] Admin bootstrap succeeds once only; repeat attempt is rejected.
- [ ] Admin TOTP challenge is enforced; non-verified sessions are denied all admin routes.
- [ ] Five-profile maximum and cross-profile watchlist isolation are verified using two accounts.
- [ ] Android Room/DataStore repositories integrate with this API contract.
- [ ] Separate admin web dashboard is implemented and verified.
