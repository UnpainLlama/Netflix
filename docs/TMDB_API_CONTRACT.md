# TMDB integration contract

## Service boundary

The Android application does not call the TMDB API directly. All catalogue metadata is requested through the authenticated Cloudflare Worker API:

```text
Android Retrofit client
  → Better Auth bearer session
  → Cloudflare Worker /api/v1/*
  → fixed TMDB v3 endpoint templates
  → TMDB JSON response
```

The TMDB v4 Read Access Token is stored only as the Worker secret `TMDB_READ_ACCESS_TOKEN`. It is sent to `https://api.themoviedb.org/3` in the HTTP `Authorization: Bearer` header. It must never be included in Android resources, BuildConfig, source, DataStore, Room, URLs, logs, API response bodies or client-visible error messages.

The app can continue to load TMDB artwork directly from `image.tmdb.org` using image paths returned by the Worker. Image CDN requests do not require the Read Access Token.

## Worker API mapping

The app consumes these app-owned routes. They are versioned under `/api/v1` and require an authenticated Better Auth session.

| App operation | Worker route | TMDB upstream resource |
|---|---|---|
| Home hero and rows | `GET /catalog/home` | `/trending/tv/week`, `/trending/all/week`, `/movie/popular`, `/tv/popular` |
| Daily recommendation shelf | `GET /catalog/recommended` | `/trending/all/day` |
| Movie collections | `GET /catalog/collections/movie` | `/trending/movie/week`, `/movie/popular`, `/movie/now_playing` |
| TV collections | `GET /catalog/collections/tv` | `/tv/popular`, `/trending/tv/week`, `/tv/airing_today` |
| Browse/discover | `GET /catalog/browse?type=movie\|tv` | `/discover/movie`, `/discover/tv` |
| Keyword lookup | `GET /catalog/keywords?query=...` | `/search/keyword` |
| Holiday shelf | `GET /catalog/holidays` | `/search/keyword`, `/discover/movie`, `/discover/tv` |
| Search | `GET /search?query=...&page=N` | `/search/multi` |
| Genres | `GET /genres/movie` or `/genres/tv` | `/genre/movie/list`, `/genre/tv/list` |
| Movie detail | `GET /media/movie/:id` | `/movie/:id?append_to_response=credits,release_dates,videos` |
| TV detail | `GET /media/tv/:id` | `/tv/:id?append_to_response=aggregate_credits,content_ratings,videos` |
| Recommendations | `GET /media/:type/:id/recommendations?page=N` | `/:type/:id/recommendations`, then `/:type/:id/similar` if empty |
| Season episodes | `GET /media/tv/:id/seasons/:season` | `/tv/:id/season/:season` |
| Credential health | `GET /status/tmdb` | `/configuration` |

## Discover filter contract

`GET /api/v1/catalog/browse` accepts:

- Required `type=movie` or `type=tv`.
- Optional `page` from 1 through 500.
- Optional `genreId` and `keywordId` as comma- or pipe-separated positive numeric TMDB IDs.
- Optional `originCountry` as uppercase two-letter country codes.
- Optional `originalLanguage` as a 2–3 character lowercase language code.
- Optional `voteAverageGte` from 0 to 10 and `voteCountGte` from 0 to 1,000,000.
- Optional `releaseYear` for movies or `firstAirYear` for TV, between 1870 and 2100.
- Optional `dateGte` and `dateLte` in strict `YYYY-MM-DD` form.
- Optional `runtimeGte` and `runtimeLte` for movies, in minutes.
- Optional `sortBy`, restricted to a media-type-specific allow-list.

Filter names are translated to the TMDB discover query parameters server-side. The client cannot provide an upstream path, host, access token, API key or arbitrary query string.

## Response and model mapping

The Worker returns TMDB-shaped JSON for detail, browse, search and paging operations. Collection routes return a small app-owned envelope with `hero` and `sections`. Android data repositories must map network DTOs to stable domain models; Compose screens must not depend on raw TMDB response objects.

- Use `media_type` on mixed feeds to distinguish movie, TV and person records. Search and recommendation shelves exposed here filter out people.
- Preserve numeric TMDB IDs as stable identifiers and preserve the `poster_path` / `backdrop_path` values as image path data.
- Movie title/date fields and TV name/first-air-date fields differ. Map both into the app's common display model without discarding the original media type.
- Movie credits are nested under `credits`; TV cast and crew are returned under `aggregate_credits`.
- Videos are returned under `videos`. Trailer links should be constructed from supported YouTube keys in Android and opened externally; the backend does not stream video.
- TV seasons contain episode summaries; use detail and season endpoints separately so large episode lists are loaded on demand.

## Caching and errors

The Worker caches only public TMDB catalogue metadata. It does not cache authenticated session, profile, watchlist or preference responses. Search has a short TTL; stable configuration and genre data have longer TTLs; trending, browse, recommendations and detail records use medium TTLs.

Cache failures are treated as cache misses; a cache outage must not turn a successful TMDB response into an API error. All cache keys include the upstream path and query parameters, including language, region, filter and page.

The Worker maps TMDB authentication failures, rate limits, not-found responses and upstream failures into sanitized app API errors. The TMDB token and raw upstream error body are never returned to Android. A missing Worker secret returns `TMDB_NOT_CONFIGURED`; a rejected credential returns `TMDB_AUTH_FAILED`.

## Operational checks

- Keep the replacement TMDB Read Access Token only as a Cloudflare Worker Secret.
- Revoke the value previously exposed in a dashboard screenshot/message; do not reuse it.
- Verify `GET /api/v1/status/tmdb` with an authenticated account after deployment.
- Test one home request, one paged search, one detail request and one browse request with filters.
- Observe cache hit rate and Worker CPU/request metrics after rollout.
