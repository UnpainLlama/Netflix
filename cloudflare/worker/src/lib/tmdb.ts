import type { Context } from "hono";
import type { AppEnv } from "../env";
import { HttpError } from "../env";

const TMDB_API_ORIGIN = "https://api.themoviedb.org";
const TMDB_API_PREFIX = "/3";

export function buildTmdbUrl(path: string, params: URLSearchParams = new URLSearchParams()): URL {
  if (!path.startsWith("/") || path.startsWith("//") || path.includes("..") || path.includes("?") || path.includes("#")) {
    throw new HttpError(400, "INVALID_UPSTREAM_PATH", "The requested media resource is invalid.");
  }
  const url = new URL(`${TMDB_API_PREFIX}${path}`, TMDB_API_ORIGIN);
  params.forEach((value, key) => url.searchParams.set(key, value));
  return url;
}

function getCacheTtl(path: string): number {
  if (path.startsWith("/search/")) return 30;
  if (path.includes("/recommendations") || path.includes("/similar")) return 300;
  if (path === "/configuration" || path.startsWith("/genre/")) return 86_400;
  if (path.startsWith("/trending/") || path.startsWith("/movie/") || path.startsWith("/tv/")) return 600;
  return 300;
}

export async function fetchTmdbJson(
  c: Context<AppEnv>,
  path: string,
  params: URLSearchParams = new URLSearchParams(),
  requestedTtl?: number
): Promise<Record<string, unknown>> {
  const token = c.env.TMDB_READ_ACCESS_TOKEN?.trim();
  if (!token) throw new HttpError(503, "TMDB_NOT_CONFIGURED", "The catalogue provider is not configured.");

  const url = buildTmdbUrl(path, params);
  // Cache API keys must use the Worker zone's own hostname.
  const cacheKey = new Request(new URL(`/__internal/cache/tmdb${url.pathname}${url.search}`, c.req.url));
  const ttl = requestedTtl ?? getCacheTtl(path);
  const cache = typeof caches !== "undefined"
    ? (caches as unknown as { default: Cache }).default
    : undefined;

  if (cache && ttl > 0) {
    try {
      const cached = await cache.match(cacheKey);
      if (cached) return (await cached.json()) as Record<string, unknown>;
    } catch {
      // Cache API availability is optional; fetch the authoritative TMDB response.
    }
  }

  const upstream = await fetch(url, {
    method: "GET",
    headers: { Accept: "application/json", Authorization: `Bearer ${token}` }
  });

  if (upstream.status === 401 || upstream.status === 403) {
    throw new HttpError(502, "TMDB_AUTH_FAILED", "The catalogue provider rejected its server credential.");
  }
  if (upstream.status === 404) throw new HttpError(404, "MEDIA_NOT_FOUND", "The requested media resource was not found.");
  if (upstream.status === 429) throw new HttpError(503, "TMDB_RATE_LIMITED", "The catalogue provider is temporarily rate limiting requests.");
  if (!upstream.ok) throw new HttpError(502, "TMDB_UNAVAILABLE", "The catalogue provider is temporarily unavailable.");

  let payload: Record<string, unknown>;
  try {
    payload = (await upstream.json()) as Record<string, unknown>;
  } catch {
    throw new HttpError(502, "TMDB_INVALID_RESPONSE", "The catalogue provider returned an invalid response.");
  }

  if (cache && ttl > 0) {
    const cachedResponse = new Response(JSON.stringify(payload), {
      headers: {
        "Content-Type": "application/json; charset=utf-8",
        "Cache-Control": `public, max-age=0, s-maxage=${ttl}`
      }
    });
    try {
      c.executionCtx.waitUntil(cache.put(cacheKey, cachedResponse).catch(() => undefined));
    } catch {
      // Cache write failures must not turn valid catalogue data into an API failure.
    }
  }
  return payload;
}
