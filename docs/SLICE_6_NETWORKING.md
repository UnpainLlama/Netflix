# Slice 6 — TMDB networking foundation

Slice 6 establishes the direct Android-to-TMDB transport boundary. It does not add a custom metadata backend, account-authentication service, Room persistence, encrypted credential storage, or complete feature repositories.

## Delivered

- Retrofit endpoint definitions for configuration, trending, popular/now-playing/airing, discover, genres, keyword lookup, multi-search, movie/TV details, seasons, recommendations and similar fallback.
- Kotlinx Serialization DTOs retaining paging metadata and nullable response fields.
- v3 API-key and v4 Read Access Token authentication in one OkHttp interceptor.
- Synchronous in-memory credential provider abstraction. Slice 7 replaces the missing-credential provider with the Keystore/DataStore-backed implementation.
- Stable HTTP, IO and serialization error mapping; cancellation is propagated unchanged.
- Central TMDB image URL construction for the agreed Low/Standard/High size matrix.
- Domain mapping for Movie/TV/mixed media, cast/director/creator, regional certifications, seasons/episodes, and YouTube trailers.
- Typed Discover query translation. Keyword text must first be resolved using TMDB keyword search; no keyword IDs are invented.
- Hilt-provided Json, OkHttp, Retrofit, TmdbService and mapping dependencies.

## Credential handling

The interceptor applies exactly one supported scheme: v3 key in the api_key query parameter or v4 Bearer token in the Authorization header. Caller-supplied stale auth values are removed before the current credential is applied. No HTTP logging interceptor is installed.

OkHttp reads a synchronous in-memory credential snapshot. Do not read DataStore by blocking or using runBlocking on the interceptor thread. Slice 7 will load encrypted credentials and refresh this snapshot following changes. Unsaved credential tests use a temporary client/provider and do not persist the candidate before validation.

## Errors

- 401: Unauthorized
- 403: Forbidden
- 404: NotFound
- 429: RateLimited, including numeric Retry-After when present
- 5xx: RemoteUnavailable
- IO: NetworkUnavailable
- Kotlinx Serialization: InvalidResponse
- CancellationException is rethrown.

Raw request URLs, API keys, Bearer tokens and response bodies are never logged.

## Catalog query policy

Quality and freshness values are injected into CatalogQueryPolicy. The product/screenshot specification does not specify numeric thresholds, so this networking slice does not make them up. Production repository wiring must supply approved values before enabling those rows.

KeywordText intentionally cannot be translated directly into a discover request. Resolve it with /search/keyword and then pass a KeywordIds filter into the query builder.

## Deferred to later slices

- encrypted credential persistence and Settings UI;
- Room/watchlist persistence;
- Search and More Like This PagingSource implementations;
- repository implementations/cache integration and feature ViewModels;
- screen-level loading/empty/error-state wiring.

## Verification

Tests cover credential scheme separation, stale-header removal, error mapping/cancellation, DTO deserialization, mixed-media/person filtering, detail metadata mapping, image sizes and typed catalog query conversion.
