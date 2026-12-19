import { Hono } from "hono";
import type { ContentfulStatusCode } from "hono/utils/http-status";
import type { AppEnv } from "./env";
import { HttpError } from "./env";
import { createAuth } from "./auth";
import { requireSession } from "./middleware/auth";
import { adminRoutes } from "./routes/admin";
import { catalogRoutes } from "./routes/catalog";
import { profileRoutes } from "./routes/profiles";
import { settingsRoutes } from "./routes/settings";
import { watchlistRoutes } from "./routes/watchlist";

const app = new Hono<AppEnv>();
const api = new Hono<AppEnv>();

app.use("*", async (c, next) => {
  c.header("X-Content-Type-Options", "nosniff");
  c.header("Referrer-Policy", "no-referrer");
  await next();
});

app.use("/api/*", async (c, next) => {
  c.header("Cache-Control", "private, no-store, max-age=0");
  c.header("Pragma", "no-cache");
  c.header("Vary", "Authorization, Cookie, Origin");
  await next();
});

app.use("*", async (c, next) => {
  const requestId = c.req.header("cf-ray") ?? crypto.randomUUID();
  c.set("requestId", requestId);
  const origin = c.req.header("Origin");
  const allowed = new Set(
    (c.env.ALLOWED_ORIGINS ?? "").split(",").map((value) => value.trim()).filter(Boolean)
  );
  if (c.env.BETTER_AUTH_URL) {
    try { allowed.add(new URL(c.env.BETTER_AUTH_URL).origin); } catch { /* reported by auth config */ }
  }
  if (origin && allowed.has(origin)) {
    c.header("Access-Control-Allow-Origin", origin);
    c.header("Access-Control-Allow-Credentials", "true");
    c.header("Access-Control-Allow-Headers", "Authorization, Content-Type, X-Requested-With, X-Admin-Bootstrap-Secret");
    c.header("Access-Control-Allow-Methods", "GET, POST, PUT, PATCH, DELETE, OPTIONS");
    c.header("Vary", "Origin");
  }
  if (c.req.method === "OPTIONS") return c.body(null, 204);
  await next();
});

app.get("/", (c) => c.json({ service: "netflix-api", status: "ok" }));
app.get("/healthz", (c) => c.json({ status: "ok", service: "netflix-api" }));

app.onError((error, c) => {
  if (error instanceof HttpError) {
    return c.json({
      error: { code: error.code, message: error.message },
      requestId: c.get("requestId")
    }, error.status as ContentfulStatusCode);
  }
  console.error("Unhandled API exception", {
    requestId: c.get("requestId"),
    name: error instanceof Error ? error.name : "UnknownError"
  });
  return c.json({
    error: { code: "INTERNAL_ERROR", message: "An unexpected server error occurred." },
    requestId: c.get("requestId")
  }, 500);
});

app.notFound((c) => c.json({
  error: { code: "NOT_FOUND", message: "The requested resource was not found." },
  requestId: c.get("requestId")
}, 404));

app.on(["GET", "POST"], "/api/auth/*", async (c) => {
  if (!c.env.DB || !c.env.BETTER_AUTH_SECRET) {
    return c.json({
      error: { code: "AUTH_NOT_CONFIGURED", message: "The account service is not configured." },
      requestId: c.get("requestId")
    }, 503);
  }
  return createAuth(c.env, new URL(c.req.url).origin).handler(c.req.raw);
});

api.use("*", async (c, next) => {
  if (c.req.path.endsWith("/admin/bootstrap") && c.req.method === "POST") return next();
  return requireSession(c, next);
});
api.get("/status", (c) => c.json({
  status: "ok",
  authenticated: true,
  userId: c.get("principal").userId
}));

api.route("/", catalogRoutes);
api.route("/", profileRoutes);
api.route("/", watchlistRoutes);
api.route("/", settingsRoutes);
api.route("/", adminRoutes);
app.route("/api/v1", api);

export default app;
