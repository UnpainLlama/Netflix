> **Architecture update (2026-12-18):** This document's earlier direct Android-to-TMDB transport and device credential guidance is a legacy draft. The current boundary is Android → authenticated Cloudflare Worker API → TMDB. Keep its media-field mapping as a reference, but do not put a TMDB key/token on Android. See [Backend API v1](BACKEND_API.md) and [Cloudflare deployment](CLOUDFLARE_DEPLOYMENT.md) for the current service contract.

# TMDB API and data-layer contract

This document is for the Android data-layer worker. It specifies the TMDB requests required by the screens and the normalized data the UI expects. TMDB DTOs must not leak into Compose.

## 1. Service boundaries

- API base: `https://api.themoviedb.org/3/`
- Image base: `https://image.tmdb.org/t/p/`
- TMDB is the only live metadata source.
- Requests are made directly from the Android app. No custom backend server, cloud account service or media streaming server is in scope.
- JSON only.
- Retrofit + OkHttp + Kotlinx Serialization.
- Use `append_to_response` for supported detail subresources rather than serially calling every endpoint. TMDB documents this as a way to append multiple namespace requests to a single response.
- Use `/configuration` to validate credentials and obtain image configuration if needed; image URLs are constructed from the image base, selected size and returned file path.

## 2. Authentication and request context

Support two credential types:

1. TMDB v3 API key: send as `api_key` query parameter.
2. TMDB v4 Read Access Token: send `Authorization: Bearer <token>` header.

Rules:
- Credential value comes from a credential provider; never from constants, BuildConfig defaults or committed source.
- Store credential encrypted with Android Keystore AES-GCM; DataStore stores ciphertext and IV only.
- Never log query strings containing API key, Authorization headers or credential request bodies.
- Settings must be able to test an unsaved credential without first persisting it.
- Apply selected `language` to endpoints that support it.
- Apply selected `region` to region-sensitive discover and release/certification queries where supported.
- Do not send unsupported query parameters blindly; parameter support differs by endpoint.
- Default language/region are Settings values, not hardcoded user/profile values.

## 3. Common transport behavior

- Use a single configured OkHttp client and Retrofit service.
- Set JSON Accept header.
- Configure connection/read timeouts and cancellation.
- Respect coroutine cancellation; do not swallow `CancellationException`.
- Map HTTP and transport failures to stable domain errors.
- Do not log response bodies in production.
- Normalize empty response lists and null optional fields safely.
- For list endpoints, preserve `page`, `total_pages` and `total_results`.
- Most catalog rows load only the required first page. Paging 3 is reserved for Search and More Like This as specified.

### Error mapping
Expose UI-safe errors without raw tokens, API URLs or server stack traces.

| Condition | Domain error | UI behavior |
|---|---|---|
| No credential configured | `CredentialRequired` | Credential-required state with Settings action |
| 401/invalid credential | `Unauthorized` | Credential-required/invalid-credential state |
| 403/forbidden | `Forbidden` | Explain configuration/access problem; allow retry when appropriate |
| 404 | `NotFound` | Empty/not-found state for that resource |
| 429 | `RateLimited(retryAfter?)` | Retryable state; respect Retry-After if provided |
| 5xx | `RemoteUnavailable` | Retryable error |
| No network / timeout | `NetworkUnavailable` | Retryable error |
| JSON/DTO mapping issue | `InvalidResponse` | Error state; log redacted technical detail only |

Do not report an empty catalogue when the real cause is a credential or network failure.

## 4. Endpoint matrix

All paths below are relative to `/3`. Query parameters are illustrative; selected language and region must be included where supported and relevant.

| Screen/use case | Method and path | Purpose / required mapping |
|---|---|---|
| Credential test | `GET /configuration` | Validate supplied unsaved/saved credential; image configuration |
| Home hero | `GET /trending/tv/week` | TV hero candidate list; select first usable hero item |
| Home trend rows | `GET /trending/all/week` | Mixed movie/TV trending content where a mixed row is needed |
| Search empty state | `GET /trending/all/day` | Recommended media; filter out people |
| Shows hero | `GET /tv/popular` | TV browse hero and initial content |
| Movies hero | `GET /trending/movie/week` | Movie browse hero |
| Movie collections | `GET /movie/popular`, `GET /movie/now_playing` | Movie catalog rows |
| TV collections | `GET /tv/popular`, `GET /tv/airing_today` | TV catalog rows |
| Genre metadata | `GET /genre/movie/list`, `GET /genre/tv/list` | Genre ID/name map; cache by language |
| Filtered browse | `GET /discover/movie`, `GET /discover/tv` | Category and row filtering |
| Keyword lookup | `GET /search/keyword?query=...` | Resolve query terms to TMDB keyword IDs |
| Search results | `GET /search/multi?query=...` | Mixed results; retain movie/TV, exclude person |
| Movie details | `GET /movie/{movie_id}?append_to_response=credits,release_dates,recommendations,videos` | Detail, cast/director, certification, recommendations, trailers |
| TV details | `GET /tv/{series_id}?append_to_response=aggregate_credits,content_ratings,recommendations,videos` | Detail, cast/creator, certification, recommendations, trailers |
| TV episodes | `GET /tv/{series_id}/season/{season_number}` | Season and episode records |
| Movie fallback | `GET /movie/{movie_id}/similar` | Similar titles if recommendations are empty |
| TV fallback | `GET /tv/{series_id}/similar` | Similar shows if recommendations are empty |

### Discover parameters

Use parameters appropriate to the selected row/category:
- `language`
- `region` for region-sensitive release behavior
- `with_genres`
- `with_keywords`
- `with_origin_country` / `with_original_language`
- `vote_average.gte` and `vote_count.gte`
- `sort_by`
- `primary_release_year` / `first_air_date_year`
- `primary_release_date.gte/lte` or `first_air_date.gte/lte`
- `with_runtime.gte/lte` for movies where applicable
- `page` where pagination is used

TMDB supports comma-separated AND and pipe-separated OR semantics on a number of discover filters. The data layer must make this explicit in query builders; do not concatenate filter values arbitrarily.

## 5. RowCatalog/category data mapping

Create a data-driven `domain/catalog/RowCatalog.kt` (or equivalent) with named row definitions. UI code receives row title + content; it does not decide TMDB filters.

Mapping families:
- Genres: genre IDs resolved from movie/TV genre endpoints.
- Region/language: selected Settings values and TMDB origin/language filters.
- Quality: vote average threshold plus minimum vote count; never use average rating alone.
- Trending/popularity: trending endpoints and supported sort fields.
- Freshness: release/first-air-date filters.
- Runtime: movie runtime bounds where available.
- Era: movie release year / TV first-air-date year.
- Keywords: resolve keyword text through `/search/keyword`, then use keyword ID in discover.
- Holidays: resolved Christmas/holiday keyword mappings.

Rules:
- Keep specified screenshot row labels intact.
- Each row definition records media type, filter family, filters, sorting, and whether the row is optional.
- Do not invent keyword IDs.
- Do not fill empty keyword rows with random/popular content.
- Skip rows with no resolvable keyword or no results.
- Do not create hand-picked franchise/episode arrays.

## 6. Response-to-domain mapping

### Common list result
TMDB list endpoints commonly return:
- `page`
- `results[]`
- `total_pages`
- `total_results`

Map each result to `MediaSummary`:
- Numeric TMDB ID, preserved as ID (not list index).
- Explicit `MediaType.Movie` or `MediaType.Tv`.
- Title from `title` (movie) or `name` (TV).
- Optional overview, poster path, backdrop path, genre IDs, release/first-air date, vote average/count and popularity.
- Keep absent poster/backdrop/date/overview values nullable.

For `/search/multi`, inspect `media_type`; include only `movie` and `tv` for the content grid. Person matches are excluded from the screen's media results.

### Movie details
Map:
- `title`, `overview`, `release_date`, `runtime`, genre IDs, poster/backdrop paths.
- Cast from `credits.cast`; UI shows at most the first three in API order.
- Director from `credits.crew` where `job == "Director"`; hide if absent.
- Certification from `release_dates.results` matching selected region; select a non-empty certification from the relevant regional release entries; otherwise null.
- Recommendations from `recommendations.results`; when empty, request `/similar`.
- Videos from `videos.results`; keep YouTube trailers only for the trailer UI.

### TV details
Map:
- `name`, `overview`, `first_air_date`, `number_of_seasons`, genres, poster/backdrop paths, `created_by`.
- Cast from `aggregate_credits.cast`; UI shows at most the first three.
- Creator from `created_by`; do not infer the creator from crew.
- Certification from `content_ratings.results` for selected region; otherwise null.
- Recommendations from `recommendations.results`; use `/similar` when empty.
- Videos from `videos.results`; YouTube trailers only.

### TV season and episodes
Map season response:
- Season number, name, poster path, air date.
- Episode ID, episode number, name, overview, runtime, still path and air date.
- Specials season 0 may exist in TMDB data but must be excluded from the season selector.
- Null still/runtime/overview must remain null.
- UI controls for play/download are inert.

### Videos
- Filter `site == "YouTube"` and `type == "Trailer"`.
- Display no more than three.
- Prefer official videos when present, but do not fabricate a trailer when none exists.
- Build external URL as `https://www.youtube.com/watch?v={key}`.
- Hide the Trailers & More tab when no valid trailers remain.

## 7. Image URL contract

Use TMDB file paths with the image base and configured size. Never pass the raw `poster_path` or `backdrop_path` directly to Coil as a complete URL.

| Image use | Low | Standard | High |
|---|---:|---:|---:|
| Poster | `w185` | `w342` | `w500` |
| Hero | `w500` | `w780` | `w780` |
| Backdrop | `w780` | `w1280` | `w1280` |
| Thumbnail | `w300` | `w300` | `w780` |

URL shape:
`https://image.tmdb.org/t/p/{size}{file_path}`

Return absolute image URLs in domain/UI models only if that is the agreed mapping boundary; alternatively expose file paths plus a single injected `ImageUrlFactory`. Do not construct URLs independently in screens.

If path is null, return null and let the UI show its reusable placeholder.

## 8. Paging and caching

- Paging 3 is used only for Search and More Like This.
- Search: `/search/multi`, page-based pagination, cancel prior query and debounce 300 ms in the presentation/use-case boundary. Start only when query length >= 2.
- More Like This: recommendations first; when no recommendations exist, use similar. Keep a stable paging source for the selected media type and ID.
- Catalog rows and hero load as bounded first-page requests, lazily as rows approach the viewport.
- Cache genre metadata by language.
- Cache resolved keyword IDs by normalized query + language.
- Cache TMDB responses/images using bounded caches; obey image-quality Settings.
- Do not eagerly prefetch the entire catalog.
- Clear image cache and HTTP cache as distinct operations; neither may clear Room.
- Room watchlist remains local and must not be invalidated by network cache clearing.

## 9. Credential storage and diagnostics

- Use a `CredentialProvider` abstraction.
- Encryption: Android Keystore-backed AES-GCM.
- DataStore holds ciphertext + IV + credential type metadata, not plaintext.
- Credential test accepts a temporary credential object and calls `/configuration` without saving.
- Never log API key, v4 token, Authorization header, encrypted plaintext or full sensitive query URL.
- Redact query parameter `api_key` from diagnostics.
- Credential status should be exposed to UI as a safe enum/status object, never the credential itself.

## 10. API reference links

- [TMDB finding data](https://developer.themoviedb.org/docs/finding-data)
- [TMDB search and query for details](https://developer.themoviedb.org/docs/search-and-query-for-details)
- [TMDB append to response](https://developer.themoviedb.org/docs/append-to-response)
- [TMDB image basics](https://developer.themoviedb.org/docs/image-basics)
- [Discover movie](https://developer.themoviedb.org/reference/discover-movie)
- [Discover TV](https://developer.themoviedb.org/reference/discover-tv)
- [Search TV](https://developer.themoviedb.org/reference/search-tv)
- [TV season details](https://developer.themoviedb.org/reference/tv-season-details)

Endpoint and parameter names should be checked against the current API reference when adding new calls; the table above defines this app's required use cases, not every available TMDB feature.
