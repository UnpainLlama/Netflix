import { describe, expect, it } from "vitest";
import { buildTmdbUrl } from "./tmdb";

describe("TMDB request construction", () => {
  it("uses the v3 API origin and retains validated query parameters", () => {
    const url = buildTmdbUrl("/search/multi", new URLSearchParams({
      query: "The Office", page: "2", language: "en-US"
    }));
    expect(url.origin).toBe("https://api.themoviedb.org");
    expect(url.pathname).toBe("/3/search/multi");
    expect(url.searchParams.get("query")).toBe("The Office");
    expect(url.searchParams.get("page")).toBe("2");
  });

  it("rejects absolute paths and traversal attempts", () => {
    expect(() => buildTmdbUrl("//attacker.example/path")).toThrow();
    expect(() => buildTmdbUrl("/../account")).toThrow();
    expect(() => buildTmdbUrl("/movie/1?api_key=leak")).toThrow();
  });

  it("never adds credentials to query parameters", () => {
    const url = buildTmdbUrl("/configuration");
    expect(url.searchParams.has("api_key")).toBe(false);
    expect(url.searchParams.has("access_token")).toBe(false);
  });
});
