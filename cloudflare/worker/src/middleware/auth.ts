import type { MiddlewareHandler } from "hono";
import { createAuth } from "../auth";
import type { AppEnv, Principal } from "../env";

export const requireSession: MiddlewareHandler<AppEnv> = async (c, next) => {
  if (!c.env.DB || !c.env.BETTER_AUTH_SECRET) {
    return c.json({
      error: { code: "AUTH_NOT_CONFIGURED", message: "The account service is not configured." },
      requestId: c.get("requestId")
    }, 503);
  }

  const auth = createAuth(c.env, new URL(c.req.url).origin);
  const result = await auth.api.getSession({ headers: c.req.raw.headers });
  if (!result) {
    return c.json({
      error: { code: "UNAUTHENTICATED", message: "Sign in is required." },
      requestId: c.get("requestId")
    }, 401);
  }

  // D1 may return SQLite integer booleans; normalize both representations here.
  const user = result.user as unknown as {
    id: string;
    email: string;
    role?: string;
    banned?: boolean | number;
    banExpires?: number | null;
    twoFactorEnabled?: boolean | number;
  };
  const banned = user.banned === true || user.banned === 1;
  const banExpires = typeof user.banExpires === "number" ? user.banExpires : null;
  if (banned && (banExpires === null || banExpires > Date.now())) {
    return c.json({
      error: { code: "ACCOUNT_SUSPENDED", message: "This account is currently suspended." },
      requestId: c.get("requestId")
    }, 403);
  }
  if (banned && banExpires !== null && banExpires <= Date.now()) {
    await c.env.DB.prepare(
      "UPDATE user SET banned = 0, banReason = NULL, banExpires = NULL, updatedAt = ? WHERE id = ?"
    ).bind(Date.now(), user.id).run();
  }

  const principal: Principal = {
    userId: user.id,
    sessionId: result.session.id,
    email: user.email,
    role: user.role === "admin" ? "admin" : "user",
    twoFactorEnabled: user.twoFactorEnabled === true || user.twoFactorEnabled === 1
  };
  c.set("principal", principal);
  await next();
};
