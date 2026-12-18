import { Hono, type Context } from "hono";
import type { AppEnv, Principal } from "../env";
import { HttpError } from "../env";
import { createAuth } from "../auth";
import { parseQueryNumber } from "../lib/validation";

export const adminRoutes = new Hono<AppEnv>();

function audit(
  db: D1Database,
  actorUserId: string,
  action: string,
  targetUserId: string | null,
  metadata: Record<string, unknown> = {}
) {
  return db.prepare(
    "INSERT INTO admin_audit_logs (id, actorUserId, action, targetUserId, metadataJson, createdAt) VALUES (?, ?, ?, ?, ?, ?)"
  ).bind(crypto.randomUUID(), actorUserId, action, targetUserId, JSON.stringify(metadata), Date.now());
}

async function requireTargetUser(c: Context<AppEnv>, userId: string): Promise<{ id: string; role: string }> {
  const user = await c.env.DB.prepare("SELECT id, role FROM user WHERE id = ?")
    .bind(userId).first<{ id: string; role: string }>();
  if (!user) throw new HttpError(404, "USER_NOT_FOUND", "The requested user was not found.");
  return user;
}

async function assertAdmin(c: Context<AppEnv>): Promise<Principal> {
  const principal = c.get("principal");
  if (principal.role !== "admin") {
    throw new HttpError(403, "ADMIN_REQUIRED", "Administrator access is required.");
  }
  if (!principal.twoFactorEnabled) {
    throw new HttpError(403, "ADMIN_MFA_ENROLMENT_REQUIRED", "Enable and verify an authenticator before using administrator tools.");
  }

  const verified = await c.env.DB.prepare(
    "SELECT sessionId FROM admin_mfa_sessions WHERE sessionId = ? AND userId = ? AND expiresAt > ?"
  ).bind(principal.sessionId, principal.userId, Date.now()).first<{ sessionId: string }>();
  if (!verified) {
    throw new HttpError(403, "ADMIN_MFA_REQUIRED", "Verify your authenticator for this session before using administrator tools.");
  }
  return principal;
}

function parseBootstrapBody(value: unknown): { email: string; name: string; password: string } {
  if (!value || typeof value !== "object") throw new HttpError(400, "INVALID_BODY", "A valid JSON body is required.");
  const body = value as Record<string, unknown>;
  const email = typeof body.email === "string" ? body.email.trim().toLowerCase() : "";
  const name = typeof body.name === "string" ? body.name.trim() : "";
  const password = typeof body.password === "string" ? body.password : "";
  if (!/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(email) || name.length < 1 || name.length > 80 || password.length < 12 || password.length > 128) {
    throw new HttpError(400, "INVALID_BOOTSTRAP_INPUT", "Provide a valid email, name, and password of at least 12 characters.");
  }
  return { email, name, password };
}

async function constantTimeSecretMatch(expected: string, supplied: string): Promise<boolean> {
  const encoder = new TextEncoder();
  const [aHash, bHash] = await Promise.all([
    crypto.subtle.digest("SHA-256", encoder.encode(expected)),
    crypto.subtle.digest("SHA-256", encoder.encode(supplied))
  ]);
  const a = new Uint8Array(aHash);
  const b = new Uint8Array(bHash);
  let diff = 0;
  for (let index = 0; index < a.length; index += 1) diff |= a[index] ^ b[index];
  return diff === 0;
}

/** Explicit step-up proof. Social sign-in does not automatically run Better Auth's credential 2FA challenge. */
adminRoutes.post("/admin/mfa/verify", async (c) => {
  const principal = c.get("principal");
  if (principal.role !== "admin") throw new HttpError(403, "ADMIN_REQUIRED", "Administrator access is required.");
  if (!principal.twoFactorEnabled) {
    throw new HttpError(403, "ADMIN_MFA_ENROLMENT_REQUIRED", "Enable an authenticator before verifying administrator access.");
  }

  const body = await c.req.json().catch(() => ({})) as { code?: unknown; method?: unknown };
  const code = typeof body.code === "string" ? body.code.trim() : "";
  const method = body.method === "backup" ? "backup" : "totp";
  if (code.length < 6 || code.length > 32 || !/^[A-Za-z0-9-]+$/.test(code)) {
    throw new HttpError(400, "INVALID_MFA_CODE", "Enter a valid authenticator or backup code.");
  }

  const now = Date.now();
  const attempts = await c.env.DB.prepare(
    "SELECT failedAttempts, windowStartedAt, lockedUntil FROM admin_mfa_attempts WHERE userId = ?"
  ).bind(principal.userId).first<{ failedAttempts: number; windowStartedAt: number; lockedUntil: number | null }>();
  if (attempts?.lockedUntil && attempts.lockedUntil > now) {
    const retryAfter = Math.ceil((attempts.lockedUntil - now) / 1000);
    return c.json({
      error: { code: "ADMIN_MFA_LOCKED", message: "Administrator verification is temporarily locked. Try again after the lockout expires." },
      requestId: c.get("requestId"),
      retryAfterSeconds: retryAfter
    }, 429, { "Retry-After": String(retryAfter) });
  }

  const auth = createAuth(c.env, new URL(c.req.url).origin);
  try {
    if (method === "backup") {
      await auth.api.verifyBackupCode({
        body: { code, trustDevice: false },
        headers: c.req.raw.headers
      });
    } else {
      if (!/^\d{6}$/.test(code)) {
        throw new HttpError(400, "INVALID_MFA_CODE", "Authenticator codes must contain six digits.");
      }
      await auth.api.verifyTOTP({
        body: { code, trustDevice: false },
        headers: c.req.raw.headers
      });
    }
  } catch (error) {
    if (error instanceof HttpError) throw error;

    const failedAt = Date.now();
    const resetBefore = failedAt - 15 * 60 * 1000;
    const lockUntil = failedAt + 15 * 60 * 1000;
    await c.env.DB.prepare(
      "INSERT INTO admin_mfa_attempts (userId, failedAttempts, windowStartedAt, lockedUntil) VALUES (?, 1, ?, NULL) ON CONFLICT(userId) DO UPDATE SET failedAttempts = CASE WHEN admin_mfa_attempts.windowStartedAt <= ? THEN 1 ELSE admin_mfa_attempts.failedAttempts + 1 END, windowStartedAt = CASE WHEN admin_mfa_attempts.windowStartedAt <= ? THEN excluded.windowStartedAt ELSE admin_mfa_attempts.windowStartedAt END, lockedUntil = CASE WHEN admin_mfa_attempts.windowStartedAt <= ? THEN NULL WHEN admin_mfa_attempts.failedAttempts + 1 >= 5 THEN ? ELSE admin_mfa_attempts.lockedUntil END"
    ).bind(principal.userId, failedAt, resetBefore, resetBefore, resetBefore, lockUntil).run();
    const failedState = await c.env.DB.prepare(
      "SELECT failedAttempts, lockedUntil FROM admin_mfa_attempts WHERE userId = ?"
    ).bind(principal.userId).first<{ failedAttempts: number; lockedUntil: number | null }>();
    const isLocked = Boolean(failedState?.lockedUntil && failedState.lockedUntil > failedAt);
    await audit(c.env.DB, principal.userId, "admin.mfa.failed", null, {
      method,
      failedAttempts: failedState?.failedAttempts ?? 1,
      locked: isLocked
    }).run();

    if (isLocked && failedState?.lockedUntil) {
      const retryAfter = Math.ceil((failedState.lockedUntil - failedAt) / 1000);
      return c.json({
        error: { code: "ADMIN_MFA_LOCKED", message: "Administrator verification is temporarily locked. Try again after the lockout expires." },
        requestId: c.get("requestId"),
        retryAfterSeconds: retryAfter
      }, 429, { "Retry-After": String(retryAfter) });
    }
    return c.json({
      error: { code: "ADMIN_MFA_INVALID", message: "The authenticator code was not accepted." },
      requestId: c.get("requestId")
    }, 401);
  }

  const verifiedAtNow = Date.now();
  await c.env.DB.prepare("DELETE FROM admin_mfa_attempts WHERE userId = ?").bind(principal.userId).run();
  const expiresAt = verifiedAtNow + 8 * 60 * 60 * 1000;
  await c.env.DB.prepare(
    "INSERT INTO admin_mfa_sessions (sessionId, userId, verifiedAt, expiresAt) VALUES (?, ?, ?, ?) ON CONFLICT(sessionId) DO UPDATE SET userId = excluded.userId, verifiedAt = excluded.verifiedAt, expiresAt = excluded.expiresAt"
  ).bind(principal.sessionId, principal.userId, verifiedAtNow, expiresAt).run();
  await audit(c.env.DB, principal.userId, "admin.mfa.verified", null, { expiresAt }).run();
  return c.json({ verified: true, expiresAt });
});

/** One-time bootstrap. There is no public role-promotion endpoint. */
adminRoutes.post("/admin/bootstrap", async (c) => {
  const expected = c.env.ADMIN_BOOTSTRAP_SECRET;
  const supplied = c.req.header("x-admin-bootstrap-secret") ?? "";
  if (!expected || !supplied || !await constantTimeSecretMatch(expected, supplied)) {
    throw new HttpError(404, "NOT_FOUND", "The requested resource was not found.");
  }

  const bootstrapNow = Date.now();
  await c.env.DB.prepare(
    "INSERT OR IGNORE INTO admin_bootstrap_state (id, completed, inProgress, startedAt) VALUES ('primary', 0, 0, NULL)"
  ).run();
  const claim = await c.env.DB.prepare(
    "UPDATE admin_bootstrap_state SET inProgress = 1, startedAt = ? WHERE id = 'primary' AND completed = 0 AND (inProgress = 0 OR startedAt IS NULL OR startedAt < ?)"
  ).bind(bootstrapNow, bootstrapNow - 10 * 60 * 1000).run();
  if (claim.meta.changes !== 1) {
    throw new HttpError(409, "ADMIN_BOOTSTRAP_CLOSED", "Administrator bootstrap has already been claimed or completed.");
  }

  let createdUserId: string | null = null;
  try {
    const existingAdmins = await c.env.DB.prepare("SELECT COUNT(*) AS count FROM user WHERE role = 'admin'")
      .first<{ count: number }>();
    if ((existingAdmins?.count ?? 0) > 0) {
      throw new HttpError(409, "ADMIN_ALREADY_PROVISIONED", "An administrator already exists.");
    }

    const { email, name, password } = parseBootstrapBody(await c.req.json());
    const auth = createAuth(c.env, new URL(c.req.url).origin);
    const created = await auth.api.signUpEmail({
      body: { email, name, password },
      headers: c.req.raw.headers
    }) as { user?: { id: string } };
    if (!created.user?.id) {
      throw new HttpError(409, "ADMIN_CREATION_FAILED", "The administrator account could not be created.");
    }
    createdUserId = created.user.id;

    const now = Date.now();
    await c.env.DB.batch([
      c.env.DB.prepare("UPDATE user SET role = 'admin', emailVerified = 1, updatedAt = ? WHERE id = ?")
        .bind(now, createdUserId),
      c.env.DB.prepare("UPDATE admin_bootstrap_state SET completed = 1, inProgress = 0, startedAt = NULL WHERE id = 'primary'")
    ]);
    await audit(c.env.DB, createdUserId, "admin.bootstrap", createdUserId).run();

    return c.json({
      status: "created",
      userId: createdUserId,
      nextStep: "Sign in, enable and verify TOTP, then call /api/v1/admin/mfa/verify. Remove ADMIN_BOOTSTRAP_SECRET afterwards."
    }, 201);
  } catch (error) {
    if (createdUserId) {
      await c.env.DB.prepare("DELETE FROM user WHERE id = ? AND role = 'user'")
        .bind(createdUserId).run();
    }
    await c.env.DB.prepare(
      "UPDATE admin_bootstrap_state SET inProgress = 0, startedAt = NULL WHERE id = 'primary' AND completed = 0"
    ).run();
    throw error;
  }
});

adminRoutes.get("/admin/overview", async (c) => {
  const actor = await assertAdmin(c);
  const [users, suspended, profiles, watchlist, recent] = await Promise.all([
    c.env.DB.prepare("SELECT COUNT(*) AS count FROM user").first<{ count: number }>(),
    c.env.DB.prepare("SELECT COUNT(*) AS count FROM user WHERE banned = 1 AND (banExpires IS NULL OR banExpires > ?)")
      .bind(Date.now()).first<{ count: number }>(),
    c.env.DB.prepare("SELECT COUNT(*) AS count FROM profiles").first<{ count: number }>(),
    c.env.DB.prepare("SELECT COUNT(*) AS count FROM watchlist_items").first<{ count: number }>(),
    c.env.DB.prepare("SELECT COUNT(*) AS count FROM user WHERE createdAt >= ?")
      .bind(Date.now() - 30 * 86_400_000).first<{ count: number }>()
  ]);
  await audit(c.env.DB, actor.userId, "admin.overview.read", null).run();
  return c.json({
    users: users?.count ?? 0,
    suspendedUsers: suspended?.count ?? 0,
    profiles: profiles?.count ?? 0,
    watchlistItems: watchlist?.count ?? 0,
    newUsersLast30Days: recent?.count ?? 0
  });
});

adminRoutes.get("/admin/users", async (c) => {
  const actor = await assertAdmin(c);
  const query = (c.req.query("query") ?? "").trim().slice(0, 100);
  const limit = parseQueryNumber(c.req.query("limit"), 25, 1, 100);
  const offset = parseQueryNumber(c.req.query("offset"), 0, 0, 1_000_000);
  const result = await c.env.DB.prepare(
    "SELECT id, name, email, emailVerified, role, banned, banReason, banExpires, createdAt, updatedAt FROM user WHERE (? = '' OR email LIKE '%' || ? || '%' OR name LIKE '%' || ? || '%') ORDER BY createdAt DESC LIMIT ? OFFSET ?"
  ).bind(query, query, query, limit, offset).all();
  await audit(c.env.DB, actor.userId, "admin.users.search", null, { query, limit, offset }).run();
  return c.json({ users: result.results, limit, offset });
});

adminRoutes.get("/admin/users/:userId", async (c) => {
  const actor = await assertAdmin(c);
  const targetId = c.req.param("userId");
  const user = await c.env.DB.prepare(
    "SELECT id, name, email, emailVerified, role, banned, banReason, banExpires, twoFactorEnabled, createdAt, updatedAt FROM user WHERE id = ?"
  ).bind(targetId).first();
  if (!user) throw new HttpError(404, "USER_NOT_FOUND", "The requested user was not found.");

  const [profiles, sessions, items] = await Promise.all([
    c.env.DB.prepare("SELECT COUNT(*) AS count FROM profiles WHERE userId = ?").bind(targetId).first<{ count: number }>(),
    c.env.DB.prepare("SELECT COUNT(*) AS count FROM session WHERE userId = ? AND expiresAt > ?").bind(targetId, Date.now()).first<{ count: number }>(),
    c.env.DB.prepare("SELECT COUNT(*) AS count FROM watchlist_items WHERE userId = ?").bind(targetId).first<{ count: number }>()
  ]);
  await audit(c.env.DB, actor.userId, "admin.user.read", targetId).run();
  return c.json({
    user,
    profileCount: profiles?.count ?? 0,
    activeSessionCount: sessions?.count ?? 0,
    watchlistCount: items?.count ?? 0
  });
});

adminRoutes.post("/admin/users/:userId/suspend", async (c) => {
  const actor = await assertAdmin(c);
  const targetId = c.req.param("userId");
  if (targetId === actor.userId) throw new HttpError(400, "CANNOT_SUSPEND_SELF", "An administrator cannot suspend their own account.");
  await requireTargetUser(c, targetId);

  const body = await c.req.json().catch(() => ({})) as { reason?: unknown; expiresInSeconds?: unknown };
  const reason = typeof body.reason === "string" ? body.reason.trim().slice(0, 300) : "Suspended by administrator";
  const expires = typeof body.expiresInSeconds === "number" && Number.isFinite(body.expiresInSeconds)
    ? Math.max(60, Math.min(body.expiresInSeconds, 31_536_000))
    : null;
  const banExpires = expires === null ? null : Date.now() + expires * 1000;

  await c.env.DB.batch([
    c.env.DB.prepare("UPDATE user SET banned = 1, banReason = ?, banExpires = ?, updatedAt = ? WHERE id = ?")
      .bind(reason, banExpires, Date.now(), targetId),
    c.env.DB.prepare("DELETE FROM session WHERE userId = ?").bind(targetId)
  ]);
  await audit(c.env.DB, actor.userId, "user.suspend", targetId, { reason, banExpires }).run();
  return c.json({ status: "suspended" });
});

adminRoutes.post("/admin/users/:userId/restore", async (c) => {
  const actor = await assertAdmin(c);
  const targetId = c.req.param("userId");
  await requireTargetUser(c, targetId);
  await c.env.DB.prepare(
    "UPDATE user SET banned = 0, banReason = NULL, banExpires = NULL, updatedAt = ? WHERE id = ?"
  ).bind(Date.now(), targetId).run();
  await audit(c.env.DB, actor.userId, "user.restore", targetId).run();
  return c.json({ status: "restored" });
});

adminRoutes.post("/admin/users/:userId/revoke-sessions", async (c) => {
  const actor = await assertAdmin(c);
  const targetId = c.req.param("userId");
  if (targetId === actor.userId) throw new HttpError(400, "CANNOT_REVOKE_SELF", "Use sign-out to end your current administrator session.");
  await requireTargetUser(c, targetId);
  await c.env.DB.prepare("DELETE FROM session WHERE userId = ?").bind(targetId).run();
  await audit(c.env.DB, actor.userId, "user.sessions.revoke", targetId).run();
  return c.json({ status: "revoked" });
});

adminRoutes.delete("/admin/users/:userId", async (c) => {
  const actor = await assertAdmin(c);
  const targetId = c.req.param("userId");
  if (targetId === actor.userId) throw new HttpError(400, "CANNOT_DELETE_SELF", "An administrator cannot delete their own account.");

  const target = await c.env.DB.prepare("SELECT role FROM user WHERE id = ?")
    .bind(targetId).first<{ role: string }>();
  if (!target) throw new HttpError(404, "USER_NOT_FOUND", "The requested user was not found.");
  if (target.role === "admin") {
    const count = await c.env.DB.prepare("SELECT COUNT(*) AS count FROM user WHERE role = 'admin'")
      .first<{ count: number }>();
    if ((count?.count ?? 0) <= 1) throw new HttpError(409, "LAST_ADMIN", "The last administrator cannot be deleted.");
  }

  await audit(c.env.DB, actor.userId, "user.delete", targetId).run();
  await c.env.DB.prepare("DELETE FROM user WHERE id = ?").bind(targetId).run();
  return c.json({ status: "deleted" });
});

adminRoutes.get("/admin/audit-logs", async (c) => {
  const actor = await assertAdmin(c);
  const limit = parseQueryNumber(c.req.query("limit"), 50, 1, 200);
  const result = await c.env.DB.prepare(
    "SELECT id, actorUserId, action, targetUserId, metadataJson, createdAt FROM admin_audit_logs ORDER BY createdAt DESC LIMIT ?"
  ).bind(limit).all();
  await audit(c.env.DB, actor.userId, "admin.audit.read", null, { limit }).run();
  return c.json({ logs: result.results });
});

adminRoutes.get("/admin/system-health", async (c) => {
  const actor = await assertAdmin(c);
  const database = await c.env.DB.prepare("SELECT 1 AS ok").first<{ ok: number }>();
  const health = {
    database: database?.ok === 1 ? "ok" : "unavailable",
    tmdb: c.env.TMDB_READ_ACCESS_TOKEN?.trim() ? "configured" : "missing_secret",
    googleOAuth: c.env.GOOGLE_WEB_CLIENT_ID && c.env.GOOGLE_CLIENT_SECRET ? "configured" : "missing_configuration",
    timestamp: new Date().toISOString()
  };
  await audit(c.env.DB, actor.userId, "admin.system_health.read", null).run();
  return c.json(health);
});
