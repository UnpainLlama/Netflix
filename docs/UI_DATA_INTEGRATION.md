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

The canonical Kotlin declarations are implemented in `domain/model/`:

- `MediaId(value: Long, type: MediaType)` binds numeric TMDB identity to Movie or Tv, rejects non-positive IDs and provides `requireType` for endpoint preconditions.
- `CatalogQuery` uses Movie/Tv/All scopes so mixed trending feeds are representable without losing the media type of individual results.
- `MediaSummary` is the shared list/search/recommendation/watchlist item. Optional TMDB values remain nullable.
- `Genre`, `CastMember`, `VideoTrailer`, `MovieDetails`, `TvDetails`, `SeasonSummary` and `Episode` are normalized domain records.
- `Profile` is the shared local profile model.
- `AppSettings`, `ImageQuality`, credential status/input/result and `DatabaseStatus` describe settings behavior without exposing persistence details.

Use `MediaSummary` in repositories and feature ViewModels. The existing `catalog.model.CatalogTitle` is only a presentation projection for the current poster/hero composables; convert with `CatalogTitle.from(summary)` at that UI boundary. Its ID is a Long and its MediaType is an alias to the domain enum.

Never add Compose types, Retrofit annotations, Room annotations/entities or DataStore keys to domain models. Keep dates parseable and preserve nulls from TMDB rather than manufacturing labels or metadata.

See [Domain contracts](DOMAIN_CONTRACTS.md) for constructor invariants and the complete source-of-truth package layout.

## 4. Repository interfaces

The canonical interfaces are implemented in `domain/repository/`:

- `CatalogRepository` owns Home, Shows, Movies, Holidays, row-on-demand, Search, More Like This, details, seasons/episodes, recommended titles and genre retrieval.
- `BrowseCatalog` declares its media type; all items and any hero must match it. `CatalogSection.titleKey` is resolved to approved screenshot text by UI. Browse selection uses typed `BrowseCategory`, not category strings or TMDB IDs supplied by UI.
- `ProfileRepository` exposes `StateFlow<List<Profile>>`, selected profile ID and suspendable selection. The old `profile.data.Profile` / `ProfileRepository` names are temporary type aliases only.
- `WatchlistRepository` is the local Room-backed My List contract and uses typed `MediaId`. Add takes a `MediaSummary` snapshot so Room can render saved titles offline without relying on a TMDB lookup.
- `SettingsRepository` owns observable app preferences, credential tests/status/save/clear, cache clearing and database status. It never exposes stored credential values through a Flow.

Catalog filters are defined by `domain/catalog/CatalogQuery.kt`. They express genre, keyword, language, country, quality, freshness, runtime and year intent without exposing TMDB query syntax. Keyword text must be resolved through TMDB `/search/keyword`; never invent keyword IDs. The data worker maps `BrowseCategory` values to TMDB genre/country/language/keyword combinations.

`RowCatalog` contains stable row IDs and query recipes. Its `titleKey` values are resource keys, not final visible copy; UI must map them to screenshot-approved labels. Optional rows must be omitted when their keyword cannot be resolved or they return no meaningful results.

Home startup and lazy loading are separated: `getHomeCatalog()` returns the hero and initial section(s) needed for the first render; `getHomeSection(sectionId)` loads later rows as they approach the viewport. Only Search and More Like This use Paging 3. Do not add paging to Home/browse rows.

The data worker owns all repository implementations and the mapping from TMDB/Room/DataStore into these types. The UI worker consumes only domain interfaces from ViewModels.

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

Profile is defined once in `domain.model.Profile`. The existing `profile.data.Profile` name is a type alias for compatibility; do not create a second profile model.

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
