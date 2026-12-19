# Cloudflare Worker deployment

## Runtime layout

Wrangler configuration is at the repository root because the existing Cloudflare build was configured with root directory `/`. It deploys Worker `netflix` from `cloudflare/worker/src/index.ts`.

GitHub Actions is the canonical deployment owner. Production deployment runs only from `main` (or manual dispatch); feature branches and pull requests run validation only. This branch is intentionally not merged.

## GitHub Actions repository secrets

Add these under GitHub → repository Settings → Secrets and variables → Actions → Secrets:

| Secret | Purpose |
|---|---|
| `CLOUDFLARE_API_TOKEN` | Cloudflare API token, scoped to the required account and D1/Workers permissions |
| `CLOUDFLARE_ACCOUNT_ID` | Account ID used by Wrangler and the D1 provisioning API |
| `BETTER_AUTH_SECRET` | Random Better Auth signing/encryption secret |
| `TMDB_READ_ACCESS_TOKEN` | Newly issued TMDB v4 Read Access Token |
| `GOOGLE_CLIENT_SECRET` | Google Web OAuth client secret |
| `ADMIN_BOOTSTRAP_SECRET` | Random one-time secret for initial admin creation |

The deployment workflow uploads the four application secrets to the Worker using the official Wrangler GitHub Action. Secrets are never written to source or printed in logs.

## GitHub Actions repository variables

Add these under the Actions Variables tab:

| Variable | Purpose |
|---|---|
| `GOOGLE_WEB_CLIENT_ID` | Google Web OAuth client ID |
| `GOOGLE_ANDROID_CLIENT_ID` | Android OAuth client ID accepted for native ID-token verification |
| `BETTER_AUTH_URL` | Optional canonical Worker origin; when unset, the request origin is used |
| `ALLOWED_ORIGINS` | Optional comma-separated exact admin-web origins |

The D1 provisioning script creates or reuses `netflix-db`, writes its ID and the non-secret variables to the temporary CI copy of `wrangler.jsonc`, applies migrations, then deploys the Worker. The D1 UUID is not committed.

## Cloudflare API token permissions

Use a token restricted to this account. It requires D1 Edit and Workers Scripts Edit for the provisioning/migration/deploy operations. Do not use the global API key. Do not commit the token in repository source. If a real token was displayed or committed, revoke it and issue a replacement.

## TMDB credential correction

The TMDB v4 Read Access Token previously shared as a plain variable must be treated as compromised. Revoke it in TMDB, generate a replacement, then put only the replacement in GitHub Actions secret `TMDB_READ_ACCESS_TOKEN`. The workflow uploads it as a Worker Secret. The Worker uses it in the `Authorization: Bearer` header for `https://api.themoviedb.org/3`. The Android client never receives it.

## Admin bootstrap cleanup

After the first administrator is provisioned and TOTP is enabled:
1. Remove `ADMIN_BOOTSTRAP_SECRET` from GitHub Actions Secrets.
2. Remove `ADMIN_BOOTSTRAP_SECRET` from the workflow job environment and the `secrets:` list in `.github/workflows/backend-deploy.yml`.
3. Deploy again. The D1 one-time bootstrap state independently blocks a second bootstrap.

## Existing Cloudflare Git integration

The Worker is already connected to this GitHub repository. Keep its name `netflix` and root directory `/`. The new Wrangler config fixes the missing Worker entrypoint/name mismatch. The repository now uses GitHub Actions to provision D1, upload secrets and deploy. A Cloudflare-native Git build cannot provision this D1 binding because its Worker build environment does not run the account provisioning step. After the GitHub Actions deploy is verified, disable the duplicate Cloudflare-native production deployment to avoid competing deploys.

The `workers.dev` domain is enabled by `workers_dev: true` in Wrangler, but the account-level workers.dev subdomain must also be enabled in Cloudflare's dashboard if it is not already active.

## Local development

1. Install Node 22 and run `npm install`.
2. Copy `.dev.vars.example` to `.dev.vars` and fill local-only values.
3. Create a local D1 database with Wrangler and apply `cloudflare/worker/migrations`.
4. Run `npm run backend:dev`.

Never use production secrets for local development. `.dev.vars` is Git-ignored.
