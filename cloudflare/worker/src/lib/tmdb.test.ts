import { afterEach, describe, expect, it, vi } from "vitest";
import type { Context } from "hono";
import type { AppEnv } from "../env";
import { HttpError } from "../env";
import { buildTmdbUrl, fetchTmdbJson } from "./tmdb";

function createContext(token?: string): Context<AppEnv> {
  return {
    env: { TMDB_READ_ACCESS_TOKEN: token } as AppEnv["Bindings"],
    executionCtx: { waitUntil: () => undefined },
    req: { url: "https://netflix.example.workers.dev/api/v1/test" }
  } as unknown as Context<AppEnv>;
}

afterEach(() => {
  vi.unstubAllGlobals();
});

describe("TMDB request construction", () => {
  it("uses the v3 API origin and preserves request parameters", () => {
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

  it("never puts credentials in upstream query parameters", () => {
    const url = buildTmdbUrl("/configuration");
    expect(url.searchParams.has("api_key")).toBe(false);
    expect(url.searchParams.has("access_token")).toBe(false);
  });

  it("sends the TMDB token only in the Authorization Bearer header", async () => {
    vi.stubGlobal("caches", undefined);
    const secret = "test-token-never-real";
    let requestUrl = "";
    let authorization: string | null = null;
    vi.stubGlobal("fetch", async (input: RequestInfo | URL, init?: RequestInit) => {
      requestUrl = String(input);
      authorization = new Headers(init?.headers).get("Authorization");
      return new Response(JSON.stringify({ images: { secure_base_url: "https://image.tmdb.org/" } }), {
        status: 200,
        headers: { "Content-Type": "application/json" }
      });
    });

    const result = await fetchTmdbJson(createContext(secret), "/configuration");
    expect(result.images).toBeDefined();
    expect(authorization).toBe(`Bearer ${secret}`);
    expect(requestUrl).toBe("https://api.themoviedb.org/3/configuration");
    expect(requestUrl).not.toContain(secret);
  });

  it("fails closed if the Worker secret is missing", async () => {
    vi.stubGlobal("fetch", vi.fn());
    await expect(fetchTmdbJson(createContext(), "/configuration"))
      .rejects.toMatchObject({ status: 503, code: "TMDB_NOT_CONFIGURED" } satisfies Partial<HttpError>);
  });

  it("maps rejected upstream credentials to a sanitized error", async () => {
    vi.stubGlobal("caches", undefined);
    vi.stubGlobal("fetch", async () => new Response("private provider error", { status: 401 }));
    await expect(fetchTmdbJson(createContext("invalid-test-token"), "/configuration"))
      .rejects.toMatchObject({ status: 502, code: "TMDB_AUTH_FAILED" });
  });
});
