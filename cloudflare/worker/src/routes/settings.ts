import { Hono } from "hono";
import type { AppEnv } from "../env";
import { parseOrThrow, settingsUpdateSchema } from "../lib/validation";

export const settingsRoutes = new Hono<AppEnv>();

interface PreferenceRow {
  languageTag: string;
  regionCode: string;
  imageQuality: string;
}

settingsRoutes.get("/settings", async (c) => {
  const userId = c.get("principal").userId;
  await c.env.DB.prepare(
    "INSERT OR IGNORE INTO user_preferences (userId, languageTag, regionCode, imageQuality, updatedAt) VALUES (?, 'en-US', 'US', 'standard', ?)"
  ).bind(userId, Date.now()).run();

  const settings = await c.env.DB.prepare(
    "SELECT languageTag, regionCode, imageQuality FROM user_preferences WHERE userId = ?"
  ).bind(userId).first<PreferenceRow>();
  return c.json({ settings });
});

settingsRoutes.put("/settings", async (c) => {
  const userId = c.get("principal").userId;
  const changes = parseOrThrow(settingsUpdateSchema, await c.req.json());
  await c.env.DB.prepare(
    "INSERT OR IGNORE INTO user_preferences (userId, languageTag, regionCode, imageQuality, updatedAt) VALUES (?, 'en-US', 'US', 'standard', ?)"
  ).bind(userId, Date.now()).run();

  const current = await c.env.DB.prepare(
    "SELECT languageTag, regionCode, imageQuality FROM user_preferences WHERE userId = ?"
  ).bind(userId).first<PreferenceRow>();

  const next = {
    languageTag: changes.languageTag ?? current?.languageTag ?? "en-US",
    regionCode: changes.regionCode ?? current?.regionCode ?? "US",
    imageQuality: changes.imageQuality ?? current?.imageQuality ?? "standard"
  };
  await c.env.DB.prepare(
    "UPDATE user_preferences SET languageTag = ?, regionCode = ?, imageQuality = ?, updatedAt = ? WHERE userId = ?"
  ).bind(next.languageTag, next.regionCode, next.imageQuality, Date.now(), userId).run();
  return c.json({ settings: next });
});
