> **Backend integration addendum (2026-12-18):** The account/backend decision supersedes the earlier local-only profile/watchlist and direct-TMDB assumptions below. The Android data layer now calls the Cloudflare Worker API, not TMDB directly. Better Auth bearer sessions are mandatory; the TMDB read token remains a Worker Secret. D1 is canonical for accounts, up to five profiles per account, profile-scoped watchlists, and synced account preferences. Room may cache this data locally but must not be treated as the source of authorization or cross-device truth. Implement the shared interfaces below against [Backend API v1](BACKEND_API.md); profile selection remains an Android presentation/local preference, while profile records and watchlists sync to the server.

# UI / data-layer integration contract

This is the contract between the Compose UI workstream and the Android data-layer workstream. Its purpose is to let both workers build independently without exposing Retrofit/Room implementation details to feature UI or forcing the data worker to depend on Compose.

## 1. Ownership boundary

### UI worker owns
- Compose screen implementations and reusable components.
- Feature-level ViewModels and presentation state.
- Navigation call sites using `AppNavigator`.
- Screen-specific formatting and layout only.
- Loading, content, empty, error and credential-required rendering.
- UI tests and screenshot QA.

### Data-layer worker owns
- TMDB Retrofit services, DTOs and DTO-to-domain mapping.
- OkHttp, authentication, credential encryption/provider.
- Domain repository implementations and use cases.
- Room entities, DAOs, migrations and database.
- DataStore settings and encrypted credential metadata.
- Paging sources for Search and More Like This.
- Network/cache policies and repository tests.

### Shared boundary
- Domain models and repository interfaces in `domain/`.
- Public repository result/error types.
- Navigation routes and public navigation methods.
- Settings/profile/watchlist contracts.
- This document and the screen/API specifications.

Never import TMDB DTOs, Retrofit services, Room entities or DAOs into Compose feature UI.

## 2. Suggested package ownership

```
com.unpainllama.netflix
  core/
    ui/
      components/          # shared Compose components
      state/               # shared UI state rendering
    network/               # data worker: Retrofit/OkHttp
    security/              # data worker: Keystore credential encryption
    database/              # data worker: Room
    settings/              # data worker: DataStore settings
  domain/
    model/                 # shared domain models
    repository/            # shared repository interfaces
    result/                # shared result/error types
    catalog/               # RowCatalog and category query definitions
  navigation/
    AppRoutes.kt
    AppNavigator.kt
    graph/                 # feature graph builders
  feature/
    home/
      ui/                  # UI worker
      data/                # data worker only if feature-specific mapping is necessary
    browse/
      ui/
    holidays/
      ui/
    details/
      movie/ui/
      tv/ui/
    search/
      ui/
    mynetflix/
      ui/
    profile/
      ui/
    settings/
      ui/
```

Current repository package names may be migrated incrementally; avoid broad unrelated renames while adding features.

## 3. Shared domain model contract

The following is the canonical conceptual model. Kotlin names may be adapted once, but do not create parallel models for the same concept.

```kotlin
enum class MediaType { Movie, Tv }

data class MediaId(
    val value: Long,
    val type: MediaType
)

data class Genre(
    val id: Int,
    val name: String
)

data class MediaSummary(
    val id: MediaId,
    val title: String,
    val overview: String?,
    val posterUrl: String?,
    val backdropUrl: String?,
    val releaseDate: String?,
    val genreIds: List<Int>,
    val voteAverage: Double?,
    val voteCount: Int?,
    val popularity: Double?
)

data class CatalogSection(
    val id: String,
    val title: String,
    val items: List<MediaSummary>
)

data class HomeCatalog(
    val hero: MediaSummary?,
    val sections: List<CatalogSection>
)

data class BrowseCatalog(
    val hero: MediaSummary?,
    val sections: List<CatalogSection>
)

data class CastMember(
    val id: Long,
    val name: String,
    val character: String?,
    val profileUrl: String?
)

data class VideoTrailer(
    val id: String,
    val name: String,
    val youtubeKey: String,
    val isOfficial: Boolean
) {
    val externalUrl: String
        get() = "https://www.youtube.com/watch?v=$youtubeKey"
}

data class MovieDetails(
    val summary: MediaSummary,
    val runtimeMinutes: Int?,
    val certification: String?,
    val cast: List<CastMember>,
    val director: String?,
    val recommendations: List<MediaSummary>,
    val trailers: List<VideoTrailer>,
    val tmdbPageUrl: String
)

data class TvDetails(
    val summary: MediaSummary,
    val seasonCount: Int?,
    val certification: String?,
    val cast: List<CastMember>,
    val creators: List<String>,
    val seasons: List<SeasonSummary>,
    val recommendations: List<MediaSummary>,
    val trailers: List<VideoTrailer>,
    val tmdbPageUrl: String
)

data class SeasonSummary(
    val seasonNumber: Int,
    val name: String,
    val posterUrl: String?,
    val airDate: String?
)

data class Episode(
    val id: Long,
    val seasonNumber: Int,
    val episodeNumber: Int,
    val title: String,
    val overview: String?,
    val runtimeMinutes: Int?,
    val stillUrl: String?,
    val airDate: String?
)

data class AppSettings(
    val languageTag: String,
    val regionCode: String,
    val imageQuality: ImageQuality
)

enum class ImageQuality { Low, Standard, High }
```

Notes:
- All optional TMDB fields remain nullable.
- Keep TMDB numeric IDs and media type together. A movie ID and TV ID are not interchangeable.
- Dates should remain parseable values or ISO strings at the domain boundary; UI formatting belongs to presentation.
- If image URL construction is centralized in `ImageUrlFactory`, the domain model may expose nullable image paths instead of URLs. Choose one approach and use it consistently.
- Domain models must not contain Compose `ImageVector`, `Painter`, `Modifier`, Room annotations or Retrofit annotations.

## 4. Repository interfaces

The data worker should implement these interfaces; the UI worker should consume them through ViewModels.

```kotlin
interface CatalogRepository {
    suspend fun getHomeCatalog(): HomeCatalog
    suspend fun getShowsCatalog(categoryId: String? = null): BrowseCatalog
    suspend fun getMoviesCatalog(categoryId: String? = null): BrowseCatalog
    suspend fun getHolidayCatalog(): BrowseCatalog

    fun search(query: String): Flow<PagingData<MediaSummary>>
    fun getRecommendations(mediaId: MediaId): Flow<PagingData<MediaSummary>>

    suspend fun getMovieDetails(id: Long): MovieDetails
    suspend fun getTvDetails(id: Long): TvDetails
    suspend fun getSeasonEpisodes(seriesId: Long, seasonNumber: Int): List<Episode>

    suspend fun getRecommendedTitles(): List<MediaSummary>
    suspend fun getGenres(mediaType: MediaType): List<Genre>
}

interface ProfileRepository {
    val profiles: StateFlow<List<Profile>>
    val selectedProfileId: StateFlow<String?>
    suspend fun selectProfile(profileId: String)
}

interface WatchlistRepository {
    fun observeWatchlist(): Flow<List<MediaSummary>>
    suspend fun add(mediaId: MediaId)
    suspend fun remove(mediaId: MediaId)
    suspend fun contains(mediaId: MediaId): Boolean
}

interface SettingsRepository {
    val settings: Flow<AppSettings>
    suspend fun updateLanguage(languageTag: String)
    suspend fun updateRegion(regionCode: String)
    suspend fun updateImageQuality(quality: ImageQuality)
    suspend fun getCredentialStatus(): CredentialStatus
    suspend fun testCredential(credential: TmdbCredentialInput): CredentialTestResult
    suspend fun saveCredential(credential: TmdbCredentialInput)
    suspend fun clearCredential()
    suspend fun clearImageCache()
    suspend fun clearHttpCache()
    suspend fun getDatabaseStatus(): DatabaseStatus
}

```

Implementation notes:
- Add the Paging 3 imports from `androidx.paging` in the actual source.
- If catalog functions need explicit category/query types, prefer a typed `CatalogQuery` over free-form strings.
- Prefer suspend functions for bounded first-page/detail requests and Flow for observable local state.
- Search must debounce 300 ms and cancel obsolete requests. The repository may expose a PagingSource/Flow; do not launch uncancellable work for every keystroke.
- Profile startup is coordinated by the app root. Selecting a profile immediately shows the loading overlay, persists the selected profile, then opens Home underneath that overlay. Home reports readiness only after its hero and first catalog row are render-ready. The overlay is removed on that profile-scoped signal or after a hard three-second cap, whichever occurs first. Credential-required and retryable-error states count as render-ready states; a fixed delay must never be used as a readiness substitute.

## 5. Result, errors and screen-state contract

Use stable typed failures. Do not pass raw exceptions to Compose.

```kotlin
sealed interface AppDataError {
    data object CredentialRequired : AppDataError
    data object Unauthorized : AppDataError
    data object Forbidden : AppDataError
    data object NotFound : AppDataError
    data class RateLimited(val retryAfterSeconds: Long?) : AppDataError
    data object NetworkUnavailable : AppDataError
    data object RemoteUnavailable : AppDataError
    data object InvalidResponse : AppDataError
    data class Unexpected(val code: String?) : AppDataError
}

sealed interface UiLoadState<out T> {
    data object Loading : UiLoadState<Nothing>
    data class Content<T>(val value: T) : UiLoadState<T>
    data object Empty : UiLoadState<Nothing>
    data class CredentialRequired(val message: String) : UiLoadState<Nothing>
    data class Error(
        val message: String,
        val retryable: Boolean,
        val cause: AppDataError
    ) : UiLoadState<Nothing>
}
```

Behavior:
- Missing/invalid credential is not an empty result.
- Network failure is not an empty result.
- Empty is only used after a successful response with no usable items.
- Error messages are user-safe. Logging details remain redacted.
- Each content ViewModel exposes one immutable StateFlow for the screen state plus explicit UI events where needed.
- UI calls retry through the ViewModel; it does not reconstruct Retrofit calls.

## 6. Watchlist and local-only interactions

- Movie and TV My List writes `WatchlistRepository` backed by Room.
- UI observes watchlist state to render selected state consistently after navigation/relaunch.
- Rate buttons are local pressed-state only; no account-rating endpoint.
- Downloads, Play and TV episode actions are inert; do not create fake download records or playback state.
- Android share sheet is launched by UI using the TMDB detail page URL supplied by the domain model.
- Cache-clearing operations must never delete Room watchlist or profile data.

## 7. Navigation integration

The UI worker uses `AppNavigator`, not raw `NavHostController`, from feature screens.

Expected operations:
- Open Home after profile selection and return to the profile picker for profile switching.
- Keep profile loading as an app-root overlay while Home composes underneath it.
- Navigate among Home/Search/My Netflix.
- Navigate to Holidays/Shows/Movies.
- Navigate to Settings.
- Open movie/TV details with positive numeric TMDB IDs and originating tab.
- Navigate Back.

Rules:
- Keep route-building/encoding in navigation package.
- Detail routes use positive Long TMDB IDs, not arbitrary strings, and preserve the originating bottom tab.
- Switching tabs saves/restores per-tab state.
- More Like This navigates to another details route, with Back returning to the current details route.
- Keep profile sheet/category/season selector as overlays rather than top-level tab destinations.

## 8. Profile contract

Profile model:
```kotlin
data class Profile(
    val id: String,
    val displayName: String,
    val avatarKey: String?,
    val isKidsProfile: Boolean = false
)
```

- UI receives a list and selected profile ID from `ProfileRepository`.
- The current generic local profiles are placeholders only. Do not hardcode actual user names into UI.
- Room-backed profile persistence replaces the in-memory implementation without changing screens.
- Profile picker supports five supplied profile records and the Edit tile; no authentication/account backend is in scope.
- The selected profile ID scopes local watchlist/profile interactions only if the product model requires it; clarify before adding per-profile data isolation.

## 9. Integration checklist

### Data-layer worker delivers
- [ ] Domain models and interfaces agreed before feature data integration.
- [ ] TMDB Retrofit endpoints and serializable DTOs.
- [ ] DTO-to-domain mapping for movie, TV, search, credits, certifications, videos and episodes.
- [ ] Secure credential provider and settings persistence.
- [ ] Room database and WatchlistRepository.
- [ ] Paging sources for Search and More Like This only.
- [ ] Error mapping and network cancellation.
- [ ] Unit tests for mapping, repository behavior, credential redaction and cache policy.

### UI worker delivers
- [ ] Every screen in [Screen specification](SCREEN_SPECIFICATION.md).
- [ ] Feature ViewModels consuming shared repository interfaces.
- [ ] Shared components and adaptive Compose layouts.
- [ ] Distinct loading, empty, credential-required and error states.
- [ ] Navigation/back-stack integration.
- [ ] Compose UI and navigation tests.
- [ ] Screenshot verification with supplied references.

### Joint acceptance
- [ ] No TMDB DTO or Room entity imported from feature UI.
- [ ] No mock content left in production paths unless explicitly marked placeholder by requirement.
- [ ] No credentials in source, logs or exception messages.
- [ ] Optional data hidden rather than invented.
- [ ] Main branch build, lint, unit tests and required UI tests pass.
- [ ] Both workstreams agree that contract changes are documented before merging.


## 10. Profile startup and navigation readiness (Slice 4.2)

The selected-profile loading surface is a root overlay, not a navigation destination. Home must become the active destination and compose underneath the overlay so its ViewModel can request the initial catalog.

Sequence:
1. The profile picker calls `ProfileViewModel.selectProfile(profileId)`.
2. The ViewModel enters `ProfileStartupState.Loading(profileId)` immediately and starts the three-second timeout.
3. Profile selection is persisted through the suspendable `ProfileRepository.selectProfile` contract.
4. After persistence succeeds, a one-shot navigation event opens Home and removes the profile picker from the back stack.
5. Home calls `markInitialCatalogReady(profileId)` only after the hero and first row are render-ready.
6. The ViewModel ignores readiness signals for any profile other than the profile currently loading. The timeout releases the overlay even when credentials are absent or requests fail.

Do not trigger readiness from the Slice 4 Home placeholder. The Home feature implementation owns the real readiness signal. If selection persistence fails, navigation remains on the picker and the picker displays a recoverable selection error.
