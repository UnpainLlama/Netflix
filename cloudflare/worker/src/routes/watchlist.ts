import { Hono } from "hono";
import type { AppEnv } from "../env";
import { HttpError } from "../env";
import { parseOrThrow, watchlistCreateSchema } from "../lib/validation";

export const watchlistRoutes = new Hono<AppEnv>();

async function ownsProfile(db: D1Database, profileId: string, userId: string): Promise<boolean> {
  const profile = await db.prepare("SELECT id FROM profiles WHERE id = ? AND userId = ?")
    .bind(profileId, userId).first<{ id: string }>();
  return Boolean(profile);
}

watchlistRoutes.get("/profiles/:profileId/watchlist", async (c) => {
  const userId = c.get("principal").userId;
  const profileId = c.req.param("profileId");
  if (!await ownsProfile(c.env.DB, profileId, userId)) {
    throw new HttpError(404, "PROFILE_NOT_FOUND", "The requested profile was not found.");
  }
  const result = await c.env.DB.prepare(
    "SELECT id, profileId, mediaType, tmdbId, createdAt FROM watchlist_items WHERE userId = ? AND profileId = ? ORDER BY createdAt DESC"
  ).bind(userId, profileId).all();
  return c.json({ items: result.results });
});

watchlistRoutes.post("/profiles/:profileId/watchlist", async (c) => {
  const userId = c.get("principal").userId;
  const profileId = c.req.param("profileId");
  if (!await ownsProfile(c.env.DB, profileId, userId)) {
    throw new HttpError(404, "PROFILE_NOT_FOUND", "The requested profile was not found.");
  }
  const body = parseOrThrow(watchlistCreateSchema, await c.req.json());
  const id = crypto.randomUUID();
  const createdAt = Date.now();

  await c.env.DB.prepare(
    "INSERT OR IGNORE INTO watchlist_items (id, userId, profileId, mediaType, tmdbId, createdAt) VALUES (?, ?, ?, ?, ?, ?)"
  ).bind(id, userId, profileId, body.mediaType, body.tmdbId, createdAt).run();

  const item = await c.env.DB.prepare(
    "SELECT id, profileId, mediaType, tmdbId, createdAt FROM watchlist_items WHERE userId = ? AND profileId = ? AND mediaType = ? AND tmdbId = ?"
  ).bind(userId, profileId, body.mediaType, body.tmdbId).first();
  return c.json({ item }, 201);
});

watchlistRoutes.delete("/profiles/:profileId/watchlist/:mediaType/:tmdbId", async (c) => {
  const userId = c.get("principal").userId;
  const profileId = c.req.param("profileId");
  if (!await ownsProfile(c.env.DB, profileId, userId)) {
    throw new HttpError(404, "PROFILE_NOT_FOUND", "The requested profile was not found.");
  }

  const mediaType = c.req.param("mediaType");
  if (mediaType !== "movie" && mediaType !== "tv") {
    throw new HttpError(400, "INVALID_MEDIA_TYPE", "Media type must be movie or tv.");
  }
  const tmdbId = Number(c.req.param("tmdbId"));
  if (!Number.isSafeInteger(tmdbId) || tmdbId <= 0) {
    throw new HttpError(400, "INVALID_MEDIA_ID", "The media ID is invalid.");
  }

  await c.env.DB.prepare(
    "DELETE FROM watchlist_items WHERE userId = ? AND profileId = ? AND mediaType = ? AND tmdbId = ?"
  ).bind(userId, profileId, mediaType, tmdbId).run();
  return c.body(null, 204);
});
