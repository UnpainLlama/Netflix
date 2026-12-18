-- Better Auth core tables plus application-owned data.
-- Timestamps are Unix milliseconds, matching Better Auth's D1/SQLite adapter.

CREATE TABLE IF NOT EXISTS user (
  id TEXT PRIMARY KEY NOT NULL,
  name TEXT NOT NULL,
  email TEXT NOT NULL UNIQUE,
  emailVerified INTEGER NOT NULL DEFAULT 0,
  image TEXT,
  createdAt INTEGER NOT NULL,
  updatedAt INTEGER NOT NULL,
  role TEXT NOT NULL DEFAULT 'user' CHECK (role IN ('user', 'admin')),
  banned INTEGER NOT NULL DEFAULT 0,
  banReason TEXT,
  banExpires INTEGER,
  twoFactorEnabled INTEGER NOT NULL DEFAULT 0
);

CREATE TABLE IF NOT EXISTS session (
  id TEXT PRIMARY KEY NOT NULL,
  userId TEXT NOT NULL REFERENCES user(id) ON DELETE CASCADE,
  token TEXT NOT NULL UNIQUE,
  expiresAt INTEGER NOT NULL,
  ipAddress TEXT,
  userAgent TEXT,
  createdAt INTEGER NOT NULL,
  updatedAt INTEGER NOT NULL
);

CREATE TABLE IF NOT EXISTS account (
  id TEXT PRIMARY KEY NOT NULL,
  accountId TEXT NOT NULL,
  providerId TEXT NOT NULL,
  userId TEXT NOT NULL REFERENCES user(id) ON DELETE CASCADE,
  accessToken TEXT,
  refreshToken TEXT,
  idToken TEXT,
  accessTokenExpiresAt INTEGER,
  refreshTokenExpiresAt INTEGER,
  scope TEXT,
  password TEXT,
  createdAt INTEGER NOT NULL,
  updatedAt INTEGER NOT NULL
);

CREATE TABLE IF NOT EXISTS verification (
  id TEXT PRIMARY KEY NOT NULL,
  identifier TEXT NOT NULL,
  value TEXT NOT NULL,
  expiresAt INTEGER NOT NULL,
  createdAt INTEGER,
  updatedAt INTEGER
);

CREATE TABLE IF NOT EXISTS twoFactor (
  id TEXT PRIMARY KEY NOT NULL,
  userId TEXT NOT NULL UNIQUE REFERENCES user(id) ON DELETE CASCADE,
  secret TEXT NOT NULL,
  backupCodes TEXT NOT NULL,
  verified INTEGER NOT NULL DEFAULT 0,
  failedVerificationCount INTEGER NOT NULL DEFAULT 0,
  lockedUntil INTEGER
);

CREATE INDEX IF NOT EXISTS idx_session_user_id ON session(userId);
CREATE INDEX IF NOT EXISTS idx_session_expires_at ON session(expiresAt);
CREATE INDEX IF NOT EXISTS idx_account_user_id ON account(userId);
CREATE INDEX IF NOT EXISTS idx_verification_identifier ON verification(identifier);
CREATE INDEX IF NOT EXISTS idx_two_factor_user_id ON twoFactor(userId);

CREATE TABLE IF NOT EXISTS profiles (
  id TEXT PRIMARY KEY NOT NULL,
  userId TEXT NOT NULL REFERENCES user(id) ON DELETE CASCADE,
  displayName TEXT NOT NULL,
  avatarKey TEXT,
  isKidsProfile INTEGER NOT NULL DEFAULT 0 CHECK (isKidsProfile IN (0, 1)),
  createdAt INTEGER NOT NULL,
  updatedAt INTEGER NOT NULL
);
CREATE INDEX IF NOT EXISTS idx_profiles_user_id ON profiles(userId);

CREATE TABLE IF NOT EXISTS watchlist_items (
  id TEXT PRIMARY KEY NOT NULL,
  userId TEXT NOT NULL REFERENCES user(id) ON DELETE CASCADE,
  profileId TEXT NOT NULL REFERENCES profiles(id) ON DELETE CASCADE,
  mediaType TEXT NOT NULL CHECK (mediaType IN ('movie', 'tv')),
  tmdbId INTEGER NOT NULL CHECK (tmdbId > 0),
  createdAt INTEGER NOT NULL,
  UNIQUE(profileId, mediaType, tmdbId)
);
CREATE INDEX IF NOT EXISTS idx_watchlist_user_profile ON watchlist_items(userId, profileId);
CREATE INDEX IF NOT EXISTS idx_watchlist_created_at ON watchlist_items(createdAt);

CREATE TABLE IF NOT EXISTS user_preferences (
  userId TEXT PRIMARY KEY NOT NULL REFERENCES user(id) ON DELETE CASCADE,
  languageTag TEXT NOT NULL DEFAULT 'en-US',
  regionCode TEXT NOT NULL DEFAULT 'US',
  imageQuality TEXT NOT NULL DEFAULT 'standard' CHECK (imageQuality IN ('low', 'standard', 'high')),
  updatedAt INTEGER NOT NULL
);

CREATE TABLE IF NOT EXISTS admin_bootstrap_state (
  id TEXT PRIMARY KEY NOT NULL CHECK (id = 'primary'),
  completed INTEGER NOT NULL DEFAULT 0,
  inProgress INTEGER NOT NULL DEFAULT 0,
  startedAt INTEGER
);
INSERT OR IGNORE INTO admin_bootstrap_state (id, completed, inProgress, startedAt) VALUES ('primary', 0, 0, NULL);

CREATE TABLE IF NOT EXISTS admin_mfa_sessions (
  sessionId TEXT PRIMARY KEY NOT NULL REFERENCES session(id) ON DELETE CASCADE,
  userId TEXT NOT NULL REFERENCES user(id) ON DELETE CASCADE,
  verifiedAt INTEGER NOT NULL,
  expiresAt INTEGER NOT NULL
);
CREATE INDEX IF NOT EXISTS idx_admin_mfa_user_expires ON admin_mfa_sessions(userId, expiresAt);

-- Account-scoped step-up lockout; this cannot be bypassed by opening a new session.
CREATE TABLE IF NOT EXISTS admin_mfa_attempts (
  userId TEXT PRIMARY KEY NOT NULL REFERENCES user(id) ON DELETE CASCADE,
  failedAttempts INTEGER NOT NULL DEFAULT 0,
  windowStartedAt INTEGER NOT NULL,
  lockedUntil INTEGER
);

CREATE TABLE IF NOT EXISTS admin_audit_logs (
  id TEXT PRIMARY KEY NOT NULL,
  actorUserId TEXT NOT NULL,
  action TEXT NOT NULL,
  targetUserId TEXT,
  metadataJson TEXT NOT NULL DEFAULT '{}',
  createdAt INTEGER NOT NULL
);
CREATE INDEX IF NOT EXISTS idx_admin_audit_created_at ON admin_audit_logs(createdAt);
CREATE INDEX IF NOT EXISTS idx_admin_audit_actor ON admin_audit_logs(actorUserId);
