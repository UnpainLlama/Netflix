import { Hono, type Context } from "hono";
import type { AppEnv } from "../env";
import { HttpError } from "../env";
import { fetchTmdbJson } from "../lib/tmdb";
import { mediaTypeSchema, pageSchema, parseOptionalDateFilter, parseOrThrow, parseQueryNumber } from "../lib/validation";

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
  return { languageTag: row?.languageTag ?? "en-US", regionCode: row?.regionCode ?? "US" };
}

function optionalBound(
  value: string | undefined,
  name: string,
  minimum: number,
  maximum: number,
  integer = false
): number | undefined {
  if (value === undefined || value === "") return undefined;
  const parsed = Number(value);
  if (!Number.isFinite(parsed) || (integer && !Number.isInteger(parsed)) || parsed < minimum || parsed > maximum) {
    throw new HttpError(400, "INVALID_FILTER", `The ${name} filter is outside the supported range.`);
  }
  return parsed;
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

catalogRoutes.get("/catalog/recommended", async (c) => {
  const locale = await getUserLocale(c);
  const result = await fetchTmdbJson(
    c, "/trending/all/day", new URLSearchParams({ language: locale.languageTag }), 120
  );
  const results = Array.isArray(result.results)
    ? result.results.filter((item) => {
        if (!item || typeof item !== "object") return false;
        const type = (item as Record<string, unknown>).media_type;
        return type === "movie" || type === "tv";
      })
    : [];
  return c.json({ ...result, results });
});

catalogRoutes.get("/catalog/collections/:type", async (c) => {
  const mediaType = parseOrThrow(mediaTypeSchema, c.req.param("type"));
  const locale = await getUserLocale(c);
  const params = new URLSearchParams({ language: locale.languageTag });
  if (mediaType === "movie") {
    params.set("region", locale.regionCode);
    const [hero, popular, nowPlaying] = await Promise.all([
      fetchTmdbJson(c, "/trending/movie/week", params, 300),
      fetchTmdbJson(c, "/movie/popular", params, 300),
      fetchTmdbJson(c, "/movie/now_playing", params, 300)
    ]);
    return c.json({
      hero: Array.isArray(hero.results) ? hero.results[0] ?? null : null,
      sections: [
        { id: "popular-movies", title: "Popular Movies", items: Array.isArray(popular.results) ? popular.results : [] },
        { id: "now-playing", title: "Now Playing", items: Array.isArray(nowPlaying.results) ? nowPlaying.results : [] }
      ]
    });
  }

  const [hero, trending, airingToday] = await Promise.all([
    fetchTmdbJson(c, "/tv/popular", params, 300),
    fetchTmdbJson(c, "/trending/tv/week", params, 300),
    fetchTmdbJson(c, "/tv/airing_today", params, 300)
  ]);
  return c.json({
    hero: Array.isArray(hero.results) ? hero.results[0] ?? null : null,
    sections: [
      { id: "trending-tv", title: "Trending Series", items: Array.isArray(trending.results) ? trending.results : [] },
      { id: "airing-today", title: "Airing Today", items: Array.isArray(airingToday.results) ? airingToday.results : [] }
    ]
  });
});

catalogRoutes.get("/catalog/keywords", async (c) => {
  const query = (c.req.query("query") ?? "").trim();
  if (query.length < 2 || query.length > 60) {
    throw new HttpError(400, "INVALID_QUERY", "Keyword search terms must contain between 2 and 60 characters.");
  }
  const page = parseQueryNumber(c.req.query("page"), 1, 1, 100);
  return c.json(await fetchTmdbJson(
    c, "/search/keyword", new URLSearchParams({ query, page: String(page) }), 300
  ));
});

catalogRoutes.get("/catalog/browse", async (c) => {
  const mediaType = parseOrThrow(mediaTypeSchema, c.req.query("type"));
  const page = parseQueryNumber(c.req.query("page"), 1, 1, 500);
  const locale = await getUserLocale(c);
  const movieSorts = new Set([
    "popularity.desc", "popularity.asc", "vote_average.desc", "vote_average.asc",
    "primary_release_date.desc", "primary_release_date.asc", "revenue.desc",
    "revenue.asc", "original_title.asc", "original_title.desc", "vote_count.desc"
  ]);
  const tvSorts = new Set([
    "popularity.desc", "popularity.asc", "vote_average.desc", "vote_average.asc",
    "first_air_date.desc", "first_air_date.asc", "original_name.asc",
    "original_name.desc", "vote_count.desc"
  ]);
  const sortBy = c.req.query("sortBy") ?? "popularity.desc";
  if (!(mediaType === "movie" ? movieSorts : tvSorts).has(sortBy)) {
    throw new HttpError(400, "INVALID_SORT", "The requested sort order is not supported for this media type.");
  }

  const genreId = c.req.query("genreId");
  const keywordId = c.req.query("keywordId");
  const country = c.req.query("originCountry");
  const originalLanguage = c.req.query("originalLanguage");
  const idList = /^[0-9]{1,6}([,|][0-9]{1,6})*$/;
  if (genreId !== undefined && !idList.test(genreId)) {
    throw new HttpError(400, "INVALID_GENRE", "The genre ID filter is invalid.");
  }
  if (keywordId !== undefined && !idList.test(keywordId)) {
    throw new HttpError(400, "INVALID_KEYWORD", "The keyword ID filter is invalid.");
  }
  if (country !== undefined && !/^[A-Z]{2}([,|][A-Z]{2})*$/.test(country)) {
    throw new HttpError(400, "INVALID_COUNTRY", "The origin country filter is invalid.");
  }
  if (originalLanguage !== undefined && !/^[a-z]{2,3}$/.test(originalLanguage)) {
    throw new HttpError(400, "INVALID_LANGUAGE", "The original language filter is invalid.");
  }

  const voteAverage = optionalBound(c.req.query("voteAverageGte"), "vote average", 0, 10);
  const voteCount = optionalBound(c.req.query("voteCountGte"), "vote count", 0, 1_000_000, true);
  const releaseYear = optionalBound(c.req.query("releaseYear"), "release year", 1870, 2100, true);
  const firstAirYear = optionalBound(c.req.query("firstAirYear"), "first air year", 1870, 2100, true);
  const dateGte = parseOptionalDateFilter(c.req.query("dateGte"), "start date");
  const dateLte = parseOptionalDateFilter(c.req.query("dateLte"), "end date");
  if (dateGte && dateLte && dateGte > dateLte) {
    throw new HttpError(400, "INVALID_DATE_RANGE", "The start date must not be later than the end date.");
  }
  const runtimeGte = optionalBound(c.req.query("runtimeGte"), "minimum runtime", 1, 1000, true);
  const runtimeLte = optionalBound(c.req.query("runtimeLte"), "maximum runtime", 1, 1000, true);
  if (mediaType === "tv" && (runtimeGte !== undefined || runtimeLte !== undefined)) {
    throw new HttpError(400, "INVALID_FILTER", "Runtime filters are available for movies only.");
  }
  if (mediaType === "movie" && firstAirYear !== undefined) {
    throw new HttpError(400, "INVALID_FILTER", "firstAirYear is available for TV browse only.");
  }
  if (mediaType === "tv" && releaseYear !== undefined) {
    throw new HttpError(400, "INVALID_FILTER", "releaseYear is available for movie browse only.");
  }
  if (runtimeGte !== undefined && runtimeLte !== undefined && runtimeGte > runtimeLte) {
    throw new HttpError(400, "INVALID_FILTER", "Minimum runtime must not exceed maximum runtime.");
  }

  const params = new URLSearchParams({
    page: String(page),
    sort_by: sortBy,
    include_adult: "false",
    language: locale.languageTag
  });
  if (mediaType === "movie") params.set("region", locale.regionCode);
  if (genreId) params.set("with_genres", genreId);
  if (keywordId) params.set("with_keywords", keywordId);
  if (country) params.set("with_origin_country", country);
  if (originalLanguage) params.set("with_original_language", originalLanguage);
  if (voteAverage !== undefined) params.set("vote_average.gte", String(voteAverage));
  if (voteCount !== undefined) params.set("vote_count.gte", String(voteCount));
  if (mediaType === "movie") {
    if (releaseYear !== undefined) params.set("primary_release_year", String(releaseYear));
    if (dateGte) params.set("primary_release_date.gte", dateGte);
    if (dateLte) params.set("primary_release_date.lte", dateLte);
    if (runtimeGte !== undefined) params.set("with_runtime.gte", String(runtimeGte));
    if (runtimeLte !== undefined) params.set("with_runtime.lte", String(runtimeLte));
  } else {
    if (firstAirYear !== undefined) params.set("first_air_date_year", String(firstAirYear));
    if (dateGte) params.set("first_air_date.gte", dateGte);
    if (dateLte) params.set("first_air_date.lte", dateLte);
  }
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
  const keywordResults = Array.isArray(keywords.results)
    ? keywords.results.filter((item): item is Record<string, unknown> =>
        Boolean(item && typeof item === "object"))
    : [];
  const keyword = keywordResults.find((item) =>
    typeof item.name === "string" && item.name.toLowerCase() === "christmas"
  ) ?? keywordResults[0];
  if (!keyword || typeof keyword.id !== "number") {
    return c.json({ movies: { page: 1, results: [], total_pages: 0, total_results: 0 }, tv: { page: 1, results: [], total_pages: 0, total_results: 0 } });
  }

  const params = new URLSearchParams({
    with_keywords: String(keyword.id),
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
  return c.json({ movies, tv: shows });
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
