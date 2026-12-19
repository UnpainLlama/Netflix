# Android UI and data integration contract

The canonical Kotlin models, repository interfaces, typed catalog queries and shared result states are defined in [Domain contracts](DOMAIN_CONTRACTS.md). That document is the source of truth for Android domain declarations.

The latest domain constraints are defined in [Domain contracts](DOMAIN_CONTRACTS.md): `MediaId.requireType`, `CatalogMediaScope` (Movie/Tv/All), `CatalogFilter.Certification`, typed `BrowseCatalog` validation, `CatalogSection.titleKey`, and `WatchlistRepository.add(MediaSummary)`. These declarations are canonical; this document describes their Android/Worker integration behavior.


## Ownership boundaries

| Layer | Responsibility |
|---|---|
| Compose UI | Screens, visual components, navigation, presentation state and user interactions |
| ViewModels | Screen state, one-off effects, loading/error transitions and coordinating repositories |
| Domain | Stable media, account, profile, watchlist and preference models |
| Data repositories | Source-of-truth coordination, mapping, paging, local cache and sync |
| Worker API client | Retrofit requests to the Cloudflare Worker; Better Auth bearer session injection |
| Local persistence | Room cache for media/account data; DataStore for non-secret client preferences |
| Cloudflare Worker | Authentication enforcement, TMDB API access, profiles, watchlists, synced preferences and admin authorization |
| D1 | Canonical account, profile, watchlist, preference and audit data |

The Android client never stores or sends the TMDB Read Access Token. The token is a Cloudflare Worker Secret. Android calls the Worker using an authenticated Better Auth session. TMDB images can be fetched directly from the image CDN using image paths returned by the Worker.

## Source-of-truth rules

- D1 is canonical for users, roles, profile records, profile watchlists, and account-synced language/region/image quality.
- Room may cache those records for fast startup/offline presentation but must reconcile changes with the Worker. A Room row is not proof of ownership or authorization.
- DataStore may keep local-only settings such as theme, UI onboarding completion and the last selected profile ID. Do not store bearer session tokens in plain DataStore.
- Store the Better Auth bearer session token using Android Keystore-backed encryption. Clear it on sign-out and when the session is invalidated.
- Roles are server-owned. A client-side admin flag only changes presentation; every admin operation is enforced by the Worker.
- Profile selection is local presentation state. The selected profile ID is sent with profile-scoped watchlist operations; it does not alter account authorization.

## Recommended Android modules/packages

```text
core/
  network/        Retrofit, OkHttp, auth header interceptor, API error decoder
  security/       Keystore-backed token encryption and secure session storage
  database/       Room database, DAOs and cache entities
  preferences/    DataStore for non-secret local preferences
  model/          Shared domain models
auth/
  data/           Better Auth API models and AuthRepositoryImpl
  domain/         AuthRepository and AuthSession
  ui/             Login, signup, Google sign-in, password recovery and MFA flows
catalog/
  data/           Worker API DTOs, mappers, paging sources and repository
  domain/         CatalogRepository and media domain models
profile/
  data/           Worker profile API and local cache
  domain/         ProfileRepository
watchlist/
  data/           Worker watchlist API and Room cache
  domain/         WatchlistRepository
settings/
  data/           Worker-synced account preferences + local preferences
  domain/         SettingsRepository
```

## Repository contracts

The exact Kotlin names may follow the existing package conventions, but behavior should match these contracts:

```kotlin
interface AuthRepository {
    val session: StateFlow<AuthSession?>
    suspend fun restoreSession(): Result<AuthSession?>
    suspend fun register(email: String, password: String, name: String): Result<Unit>
    suspend fun signIn(email: String, password: String): Result<AuthSession>
    suspend fun signInWithGoogleIdToken(idToken: String): Result<AuthSession>
    suspend fun signOut(): Result<Unit>
}

interface CatalogRepository {
    fun observeHome(): Flow<HomeCatalog>
    fun browse(query: BrowseQuery): Flow<PagingData<MediaSummary>>
    fun search(query: String): Flow<PagingData<MediaSummary>>
    suspend fun getMedia(type: MediaType, id: Long): Result<MediaDetails>
    suspend fun getRecommendations(type: MediaType, id: Long, page: Int): Result<PagingData<MediaSummary>>
    suspend fun getSeason(seriesId: Long, seasonNumber: Int): Result<SeasonDetails>
}

interface ProfileRepository {
    val profiles: StateFlow<List<Profile>>
    suspend fun refresh(): Result<List<Profile>>
    suspend fun create(profile: ProfileDraft): Result<Profile>
    suspend fun update(profileId: String, changes: ProfileChanges): Result<Profile>
    suspend fun delete(profileId: String): Result<Unit>
}

interface WatchlistRepository {
    fun observe(profileId: String): Flow<List<WatchlistItem>>
    suspend fun refresh(profileId: String): Result<Unit>
    suspend fun add(profileId: String, media: MediaKey): Result<Unit>
    suspend fun remove(profileId: String, media: MediaKey): Result<Unit>
}

interface SettingsRepository {
    val preferences: StateFlow<AccountPreferences>
    suspend fun refresh(): Result<AccountPreferences>
    suspend fun update(changes: AccountPreferenceChanges): Result<AccountPreferences>
}
```

The current profile UI contract uses asynchronous profile selection. Keep network I/O off the main thread. The maximum five-profile rule is enforced by the Worker and D1, not only by client validation.

## Worker API client

Use one Retrofit base URL for the Worker origin. Add an OkHttp interceptor that reads the current session token from secure storage and sends:

```http
Authorization: Bearer <session-token>
Accept: application/json
```

Do not add a TMDB authorization interceptor to Android. API paths and query parameter names are defined in [Backend API v1](BACKEND_API.md). For example:

- Home: `GET /api/v1/catalog/home`
- Browse: `GET /api/v1/catalog/browse?type=movie&page=1&genreId=...`
- Collections: `GET /api/v1/catalog/collections/movie` or `tv`
- Daily recommendations: `GET /api/v1/catalog/recommended`
- Search: `GET /api/v1/search?query=...`
- Details: `GET /api/v1/media/movie/:id` or `tv/:id`
- Profile list: `GET /api/v1/profiles`
- Watchlist: `GET /api/v1/profiles/:profileId/watchlist`
- Settings: `GET /api/v1/settings`

Treat `401 UNAUTHENTICATED` as a session expiry and return the user to sign-in. Treat `403 ACCOUNT_SUSPENDED` distinctly from a generic authorization error. Parse the structured error code and request ID; do not surface raw upstream error text.

## Authentication flows

- Email/password: Better Auth registration and sign-in endpoints.
- Google Android: Credential Manager obtains a Google ID token; exchange it using Better Auth's Google ID-token sign-in flow. Configure the Web OAuth client ID as the server token audience and register the Android package/SHA-1 in Google Cloud.
- Bearer session: persist the returned session token using Keystore-backed encryption; attach it to Worker requests.
- TOTP and recovery codes: use Better Auth two-factor endpoints for admin MFA enrollment and verification.
- Sign-out: revoke the server session and remove the local encrypted token.
- There is no guest mode.

Email verification and password-reset mail delivery are not configured in the initial Worker pass. Do not present these flows as working until a verified transactional sender has been configured and tested.

## Local cache and synchronization

- Cache media catalogue DTOs/domain models in Room keyed by media type, TMDB ID and locale.
- Cache profiles/watchlists/preferences in Room keyed by authenticated user ID and profile ID where applicable; clear sensitive user-scoped caches on sign-out or account switch.
- On startup, restore the session, fetch profiles/settings, then fetch the first catalog page. Use cached values while loading; reconcile with the Worker in the background of the normal request lifecycle.
- Watchlist mutations are sent to the Worker and reflected optimistically in UI, with rollback on a definitive failure.
- Paging is server-backed. Keep page keys, query parameters, locale and filters consistent when refreshing or retrying.

## Screen/UI interaction boundaries

- Profile selection, navigation, sheets, menu open/close and local display state remain in Android.
- Profile CRUD, watchlist changes and account-synced preferences call the Worker API.
- Trailer links are opened externally using supported YouTube keys. The app does not implement streaming or DRM.
- Share actions use the Android sharesheet.
- Local-only theme and onboarding state remain in DataStore.
- TMDB artwork uses Coil with the TMDB image CDN; artwork must not be proxied through the Worker.

## Testing requirements

- Unit-test DTO-to-domain mappers, repository error mapping and paging keys.
- Test bearer token attachment and verify no TMDB token field exists in Android configuration.
- Test session expiry, account switching and user-cache clearing.
- Test profile ownership, five-profile cap, profile-scoped watchlists and offline cache reconciliation.
- Use fake Worker API responses for ViewModel/UI tests; do not call TMDB directly from Android tests.
