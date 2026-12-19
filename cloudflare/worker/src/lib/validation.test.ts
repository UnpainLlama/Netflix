import { describe, expect, it } from "vitest";
import {
  mediaTypeSchema, positiveIdSchema, profileCreateSchema, parseOptionalDateFilter,
  settingsUpdateSchema, watchlistCreateSchema
} from "./validation";

describe("request schemas", () => {
  it("accepts only movie and tv media types", () => {
    expect(mediaTypeSchema.parse("movie")).toBe("movie");
    expect(mediaTypeSchema.parse("tv")).toBe("tv");
    expect(mediaTypeSchema.safeParse("person").success).toBe(false);
  });
  it("rejects non-positive TMDB IDs", () => {
    expect(positiveIdSchema.safeParse(10).success).toBe(true);
    expect(positiveIdSchema.safeParse(0).success).toBe(false);
    expect(positiveIdSchema.safeParse(-1).success).toBe(false);
  });
  it("validates profile and watchlist input", () => {
    expect(profileCreateSchema.safeParse({ displayName: "Kids", isKidsProfile: true }).success).toBe(true);
    expect(profileCreateSchema.safeParse({ displayName: "x".repeat(33) }).success).toBe(false);
    expect(watchlistCreateSchema.safeParse({ mediaType: "movie", tmdbId: 550 }).success).toBe(true);
    expect(watchlistCreateSchema.safeParse({ mediaType: "person", tmdbId: 550 }).success).toBe(false);
  });
  it("accepts real dates and rejects impossible calendar dates", () => {
    expect(parseOptionalDateFilter("2026-12-18", "start date")).toBe("2026-12-18");
    expect(() => parseOptionalDateFilter("2026-02-30", "start date")).toThrow();
    expect(() => parseOptionalDateFilter("invalid", "start date")).toThrow();
    expect(parseOptionalDateFilter(undefined, "start date")).toBeUndefined();
  });
  it("validates language, region and image quality settings", () => {
    expect(settingsUpdateSchema.safeParse({ languageTag: "en-US", regionCode: "ZA" }).success).toBe(true);
    expect(settingsUpdateSchema.safeParse({ regionCode: "USA" }).success).toBe(false);
  });
});
