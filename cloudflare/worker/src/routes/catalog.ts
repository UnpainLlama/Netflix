import { Hono, type Context } from "hono";
import type { AppEnv } from "../env";
import { HttpError } from "../env";
import { fetchTmdbJson } from "../lib/tmdb";
import { mediaTypeSchema, pageSchema, parseOrThrow, parseQueryNumber } from "../lib/validation";

export const catalogRoutes = new Hono<AppEnv>();

interface UserLocale {
  languageTag: string;
  regionCode: string;
}

async function getUserLocale(c: Context<AppEnv>): Promise<UserLocale> {
  const userId = c.get("principal").userId;
  const row = await c.env.DB.prepare(
    "SELECT languageTag, regionCode FROM user_preferences WHERE userId = ?"
  ).bind(userId).first<UserLocale>();
  return {
    languageTag: row?.languageTag ?? "en-US",
    regionCode: row?.regionCode ?? "US"
  };
}

catalogRoutes.get("/catalog/home", async (c) => {
  const locale = await getUserLocale(c);
  const params = new URLSearchParams({ language: locale.languageTag });
  const [heroFeed, trendingFeed, movieFeed, tvFeed] = await Promise.all([
    fetchTmdbJson(c, "/trending/tv/week", params, 300),
    fetchTmdbJson(c, "/trending/all/week", params, 300),
    fetchTmdbJson(c, "/movie/popular", params, 300),
    fetchTmdbJson(c, "/tv/popular", params, 300)
  ]);

  const heroResults = Array.isArray(heroFeed.results) ? heroFeed.results : [];
  const hero = heroResults.find((item) => {
    if (!item || typeof item !== "object") return false;
    const record = item as Record<string, unknown>;
    return typeof record.backdrop_path === "string" || typeof record.poster_path === "string";
  }) ?? null;

  return c.json({
    hero,
    sections: [
      { id: "trending", title: "Trending Now", items: Array.isArray(trendingFeed.results) ? trendingFeed.results : [] },
      { id: "popular-movies", title: "Popular Movies", items: Array.isArray(movieFeed.results) ? movieFeed.results : [] },
      { id: "popular-tv", title: "Popular Series", items: Array.isArray(tvFeed.results) ? tvFeed.results : [] }
    ]
  });
});

catalogRoutes.get("/catalog/browse", async (c) => {
  const mediaType = parseOrThrow(mediaTypeSchema, c.req.query("type"));
  const page = parseQueryNumber(c.req.query("page"), 1, 1, 500);
  const genreId = c.req.query("genreId");
  if (genreId !== undefined && !/^\d{1,6}$/.test(genreId)) {
    throw new HttpError(400, "INVALID_GENRE", "The genre ID is invalid.");
  }
  const locale = await getUserLocale(c);
  const params = new URLSearchParams({
    page: String(page),
    sort_by: "popularity.desc",
    include_adult: "false",
    language: locale.languageTag
  });
  if (mediaType === "movie") params.set("region", locale.regionCode);
  if (genreId) params.set("with_genres", genreId);
  return c.json(await fetchTmdbJson(c, `/discover/${mediaType}`, params, 180));
});

catalogRoutes.get("/catalog/holidays", async (c) => {
  const page = parseQueryNumber(c.req.query("page"), 1, 1, 100);
  const locale = await getUserLocale(c);
  const keywords = await fetchTmdbJson(
    c, "/search/keyword",
    new URLSearchParams({ query: "christmas", page: "1", language: locale.languageTag }),
    86_400
  );
  const firstKeyword = Array.isArray(keywords.results)
    ? keywords.results[0] as Record<string, unknown> | undefined
    : undefined;
  if (!firstKeyword || typeof firstKeyword.id !== "number") {
    return c.json({ page: 1, results: [], total_pages: 0, total_results: 0 });
  }

  const params = new URLSearchParams({
    with_keywords: String(firstKeyword.id),
    sort_by: "popularity.desc",
    page: String(page),
    include_adult: "false",
    language: locale.languageTag
  });
  const movieParams = new URLSearchParams(params);
  movieParams.set("region", locale.regionCode);
  const [movies, shows] = await Promise.all([
    fetchTmdbJson(c, "/discover/movie", movieParams, 900),
    fetchTmdbJson(c, "/discover/tv", params, 900)
  ]);
  return c.json({ movies, shows });
});

catalogRoutes.get("/search", async (c) => {
  const query = (c.req.query("query") ?? "").trim();
  if (query.length < 2 || query.length > 80) {
    throw new HttpError(400, "INVALID_QUERY", "Search terms must contain between 2 and 80 characters.");
  }
  const page = parseQueryNumber(c.req.query("page"), 1, 1, 500);
  const locale = await getUserLocale(c);
  const result = await fetchTmdbJson(c, "/search/multi", new URLSearchParams({
    query, page: String(page), include_adult: "false", language: locale.languageTag
  }), 30);
  const results = Array.isArray(result.results)
    ? result.results.filter((item) => {
        if (!item || typeof item !== "object") return false;
        const type = (item as Record<string, unknown>).media_type;
        return type === "movie" || type === "tv";
      })
    : [];
  return c.json({ ...result, results });
});

catalogRoutes.get("/genres/:type", async (c) => {
  const mediaType = parseOrThrow(mediaTypeSchema, c.req.param("type"));
  const locale = await getUserLocale(c);
  return c.json(await fetchTmdbJson(
    c, `/genre/${mediaType}/list`, new URLSearchParams({ language: locale.languageTag }), 86_400
  ));
});

catalogRoutes.get("/media/:type/:id", async (c) => {
  const mediaType = parseOrThrow(mediaTypeSchema, c.req.param("type"));
  const id = parseQueryNumber(c.req.param("id"), 0, 1, 2_147_483_647);
  const locale = await getUserLocale(c);
  const append = mediaType === "movie"
    ? "credits,release_dates,videos"
    : "aggregate_credits,content_ratings,videos";
  return c.json(await fetchTmdbJson(
    c, `/${mediaType}/${id}`, new URLSearchParams({ append_to_response: append, language: locale.languageTag }), 900
  ));
});

catalogRoutes.get("/media/:type/:id/recommendations", async (c) => {
  const mediaType = parseOrThrow(mediaTypeSchema, c.req.param("type"));
  const id = parseQueryNumber(c.req.param("id"), 0, 1, 2_147_483_647);
  const page = parseOrThrow(pageSchema, c.req.query("page") ?? "1");
  const locale = await getUserLocale(c);
  const params = new URLSearchParams({ page: String(page), language: locale.languageTag });
  const recommendations = await fetchTmdbJson(c, `/${mediaType}/${id}/recommendations`, params, 300);
  const items = Array.isArray(recommendations.results) ? recommendations.results : [];
  if (items.length > 0) return c.json(recommendations);
  return c.json(await fetchTmdbJson(c, `/${mediaType}/${id}/similar`, params, 300));
});

catalogRoutes.get("/media/tv/:id/seasons/:season", async (c) => {
  const id = parseQueryNumber(c.req.param("id"), 0, 1, 2_147_483_647);
  const season = parseQueryNumber(c.req.param("season"), 0, 1, 100);
  const locale = await getUserLocale(c);
  return c.json(await fetchTmdbJson(
    c, `/tv/${id}/season/${season}`, new URLSearchParams({ language: locale.languageTag }), 900
  ));
});

catalogRoutes.get("/status/tmdb", async (c) => {
  await fetchTmdbJson(c, "/configuration", new URLSearchParams(), 86_400);
  return c.json({ status: "ok", provider: "tmdb" });
});
