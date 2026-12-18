import { Hono } from "hono";
import type { AppEnv } from "../env";
import { HttpError } from "../env";
import { parseOrThrow, profileCreateSchema, profileUpdateSchema } from "../lib/validation";

export const profileRoutes = new Hono<AppEnv>();

interface ProfileRow {
  id: string;
  userId: string;
  displayName: string;
  avatarKey: string | null;
  isKidsProfile: number;
  createdAt: number;
  updatedAt: number;
}

async function ensureDefaultProfile(db: D1Database, userId: string): Promise<void> {
  const now = Date.now();
  await db.prepare(
    "INSERT INTO profiles (id, userId, displayName, avatarKey, isKidsProfile, createdAt, updatedAt) SELECT ?, ?, ?, NULL, 0, ?, ? WHERE NOT EXISTS (SELECT 1 FROM profiles WHERE userId = ?)"
  ).bind(crypto.randomUUID(), userId, "Who's Watching?", now, now, userId).run();
}

async function getOwnedProfile(db: D1Database, profileId: string, userId: string): Promise<boolean> {
  const row = await db.prepare("SELECT id FROM profiles WHERE id = ? AND userId = ?")
    .bind(profileId, userId).first<{ id: string }>();
  return Boolean(row);
}

profileRoutes.get("/profiles", async (c) => {
  const userId = c.get("principal").userId;
  await ensureDefaultProfile(c.env.DB, userId);
  const result = await c.env.DB.prepare(
    "SELECT id, userId, displayName, avatarKey, isKidsProfile, createdAt, updatedAt FROM profiles WHERE userId = ? ORDER BY createdAt ASC"
  ).bind(userId).all<ProfileRow>();
  return c.json({
    profiles: result.results.map((profile) => ({ ...profile, isKidsProfile: profile.isKidsProfile === 1 })),
    maxProfiles: 5
  });
});

profileRoutes.post("/profiles", async (c) => {
  const userId = c.get("principal").userId;
  const body = parseOrThrow(profileCreateSchema, await c.req.json());
  const id = crypto.randomUUID();
  const now = Date.now();

  // Count and insert in a single SQL statement so concurrent requests cannot exceed five profiles.
  const created = await c.env.DB.prepare(
    "INSERT INTO profiles (id, userId, displayName, avatarKey, isKidsProfile, createdAt, updatedAt) SELECT ?, ?, ?, ?, ?, ?, ? WHERE (SELECT COUNT(*) FROM profiles WHERE userId = ?) < 5"
  ).bind(id, userId, body.displayName, body.avatarKey ?? null, body.isKidsProfile ? 1 : 0, now, now, userId).run();

  if (created.meta.changes !== 1) {
    throw new HttpError(409, "PROFILE_LIMIT_REACHED", "An account can have up to five profiles.");
  }

  return c.json({
    profile: {
      id, userId, displayName: body.displayName, avatarKey: body.avatarKey ?? null,
      isKidsProfile: body.isKidsProfile, createdAt: now, updatedAt: now
    }
  }, 201);
});

profileRoutes.patch("/profiles/:profileId", async (c) => {
  const userId = c.get("principal").userId;
  const profileId = c.req.param("profileId");
  if (!await getOwnedProfile(c.env.DB, profileId, userId)) {
    throw new HttpError(404, "PROFILE_NOT_FOUND", "The requested profile was not found.");
  }

  const body = parseOrThrow(profileUpdateSchema, await c.req.json());
  const current = await c.env.DB.prepare(
    "SELECT displayName, avatarKey, isKidsProfile FROM profiles WHERE id = ? AND userId = ?"
  ).bind(profileId, userId).first<{ displayName: string; avatarKey: string | null; isKidsProfile: number }>();
  if (!current) throw new HttpError(404, "PROFILE_NOT_FOUND", "The requested profile was not found.");

  const next = {
    displayName: body.displayName ?? current.displayName,
    avatarKey: body.avatarKey === undefined ? current.avatarKey : body.avatarKey,
    isKidsProfile: body.isKidsProfile === undefined ? current.isKidsProfile : body.isKidsProfile ? 1 : 0
  };
  const now = Date.now();
  await c.env.DB.prepare(
    "UPDATE profiles SET displayName = ?, avatarKey = ?, isKidsProfile = ?, updatedAt = ? WHERE id = ? AND userId = ?"
  ).bind(next.displayName, next.avatarKey, next.isKidsProfile, now, profileId, userId).run();

  return c.json({
    profile: { id: profileId, ...next, isKidsProfile: next.isKidsProfile === 1, updatedAt: now }
  });
});

profileRoutes.delete("/profiles/:profileId", async (c) => {
  const userId = c.get("principal").userId;
  const profileId = c.req.param("profileId");
  if (!await getOwnedProfile(c.env.DB, profileId, userId)) {
    throw new HttpError(404, "PROFILE_NOT_FOUND", "The requested profile was not found.");
  }

  const count = await c.env.DB.prepare("SELECT COUNT(*) AS count FROM profiles WHERE userId = ?")
    .bind(userId).first<{ count: number }>();
  if ((count?.count ?? 0) <= 1) {
    throw new HttpError(409, "LAST_PROFILE", "An account must retain at least one profile.");
  }

  await c.env.DB.prepare("DELETE FROM profiles WHERE id = ? AND userId = ?").bind(profileId, userId).run();
  return c.body(null, 204);
});
