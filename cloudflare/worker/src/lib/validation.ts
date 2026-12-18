import { z } from "zod";
import { HttpError } from "../env";

export const mediaTypeSchema = z.enum(["movie", "tv"]);
export const positiveIdSchema = z.coerce.number().int().positive().max(2_147_483_647);
export const pageSchema = z.coerce.number().int().min(1).max(500).default(1);

export const profileCreateSchema = z.object({
  displayName: z.string().trim().min(1).max(32),
  avatarKey: z.string().trim().max(80).nullable().optional(),
  isKidsProfile: z.boolean().default(false)
}).strict();

export const profileUpdateSchema = profileCreateSchema.partial().strict().refine(
  (value) => Object.keys(value).length > 0,
  "At least one profile field must be supplied."
);

export const watchlistCreateSchema = z.object({
  mediaType: mediaTypeSchema,
  tmdbId: positiveIdSchema
}).strict();

export const settingsUpdateSchema = z.object({
  languageTag: z.string().trim().regex(/^[a-z]{2,3}(-[A-Z]{2})?$/).optional(),
  regionCode: z.string().trim().regex(/^[A-Z]{2}$/).optional(),
  imageQuality: z.enum(["low", "standard", "high"]).optional()
}).strict().refine((value) => Object.keys(value).length > 0);

export function parseOrThrow<T>(schema: z.ZodType<T>, value: unknown): T {
  const result = schema.safeParse(value);
  if (!result.success) {
    throw new HttpError(400, "VALIDATION_ERROR", result.error.issues[0]?.message ?? "Invalid request.");
  }
  return result.data;
}

export function parseOptionalDateFilter(value: string | undefined, name: string): string | undefined {
  if (value === undefined || value === "") return undefined;
  if (!/^[0-9]{4}-[0-9]{2}-[0-9]{2}$/.test(value)) {
    throw new HttpError(400, "INVALID_FILTER", `The ${name} filter must be a valid YYYY-MM-DD date.`);
  }
  const parsed = new Date(`${value}T00:00:00.000Z`);
  if (!Number.isFinite(parsed.getTime()) || parsed.toISOString().slice(0, 10) !== value) {
    throw new HttpError(400, "INVALID_FILTER", `The ${name} filter must be a valid YYYY-MM-DD date.`);
  }
  return value;
}

export function parseQueryNumber(value: string | undefined, fallback: number, min: number, max: number): number {
  if (value === undefined || value === "") return fallback;
  const parsed = Number(value);
  if (!Number.isInteger(parsed) || parsed < min || parsed > max) {
    throw new HttpError(400, "INVALID_QUERY", "A query parameter is outside the allowed range.");
  }
  return parsed;
}
