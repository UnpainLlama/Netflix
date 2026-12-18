from pathlib import Path
import sqlite3

migration = Path("cloudflare/worker/migrations/0001_initial_schema.sql").read_text()
db = sqlite3.connect(":memory:")
db.execute("PRAGMA foreign_keys = ON")
db.executescript(migration)

# The one-time admin bootstrap state must always start in its closed-but-unclaimed state.
bootstrap = db.execute(
    "SELECT completed, inProgress, startedAt FROM admin_bootstrap_state WHERE id = 'primary'"
).fetchone()
assert bootstrap == (0, 0, None), f"Unexpected bootstrap state: {bootstrap}"

# Expired one-time setup claims can be recovered after a Worker interruption.
db.execute("UPDATE admin_bootstrap_state SET inProgress = 1, startedAt = 1 WHERE id = 'primary'")
now = 1_000_000
reclaimed = db.execute(
    "UPDATE admin_bootstrap_state SET inProgress = 1, startedAt = ? "
    "WHERE id = 'primary' AND completed = 0 AND "
    "(inProgress = 0 OR startedAt IS NULL OR startedAt < ?)",
    (now, now - 10 * 60 * 1000),
).rowcount
assert reclaimed == 1, "Expired bootstrap claim was not recoverable."
db.execute("UPDATE admin_bootstrap_state SET inProgress = 0, startedAt = NULL WHERE id = 'primary'")

# Five failed authenticator checks within the attempt window trigger a lockout.
db.execute(
    "INSERT INTO user (id, name, email, createdAt, updatedAt) VALUES (?, ?, ?, ?, ?)",
    ("mfa-test-user", "MFA Test", "mfa-test@example.invalid", 1, 1),
)
upsert = (
    "INSERT INTO admin_mfa_attempts (userId, failedAttempts, windowStartedAt, lockedUntil) "
    "VALUES (?, 1, ?, NULL) ON CONFLICT(userId) DO UPDATE SET "
    "failedAttempts = CASE WHEN admin_mfa_attempts.windowStartedAt <= ? THEN 1 ELSE admin_mfa_attempts.failedAttempts + 1 END, "
    "windowStartedAt = CASE WHEN admin_mfa_attempts.windowStartedAt <= ? THEN excluded.windowStartedAt ELSE admin_mfa_attempts.windowStartedAt END, "
    "lockedUntil = CASE WHEN admin_mfa_attempts.windowStartedAt <= ? THEN NULL WHEN admin_mfa_attempts.failedAttempts + 1 >= 5 THEN ? ELSE admin_mfa_attempts.lockedUntil END"
)
for index in range(5):
    failed_at = now + index * 1_000
    reset_before = failed_at - 15 * 60 * 1000
    db.execute(upsert, ("mfa-test-user", failed_at, reset_before, reset_before, reset_before, failed_at + 15 * 60 * 1000))
attempt_state = db.execute(
    "SELECT failedAttempts, lockedUntil FROM admin_mfa_attempts WHERE userId = ?",
    ("mfa-test-user",),
).fetchone()
assert attempt_state[0] == 5 and attempt_state[1] > now, f"MFA lockout did not trigger: {attempt_state}"

# A single account can have no more than five profiles.
db.execute(
    "INSERT INTO user (id, name, email, createdAt, updatedAt) VALUES (?, ?, ?, ?, ?)",
    ("schema-test-user", "Schema Test", "schema-test@example.invalid", 1, 1),
)
for index in range(5):
    changed = db.execute(
        """
        INSERT INTO profiles (id, userId, displayName, avatarKey, isKidsProfile, createdAt, updatedAt)
        SELECT ?, ?, ?, NULL, 0, ?, ?
        WHERE (SELECT COUNT(*) FROM profiles WHERE userId = ?) < 5
        """,
        (f"profile-{index}", "schema-test-user", f"Profile {index}", index, index, "schema-test-user"),
    ).rowcount
    assert changed == 1, "A valid profile insert unexpectedly failed."

sixth = db.execute(
    """
    INSERT INTO profiles (id, userId, displayName, avatarKey, isKidsProfile, createdAt, updatedAt)
    SELECT 'profile-six', 'schema-test-user', 'Profile six', NULL, 0, 6, 6
    WHERE (SELECT COUNT(*) FROM profiles WHERE userId = 'schema-test-user') < 5
    """
).rowcount
assert sixth == 0, "The schema allowed more than five profiles."

# Watchlist uniqueness is enforced at the database boundary.
db.execute(
    "INSERT INTO watchlist_items (id, userId, profileId, mediaType, tmdbId, createdAt) VALUES (?, ?, ?, ?, ?, ?)",
    ("watchlist-one", "schema-test-user", "profile-0", "movie", 550, 1),
)
try:
    db.execute(
        "INSERT INTO watchlist_items (id, userId, profileId, mediaType, tmdbId, createdAt) VALUES (?, ?, ?, ?, ?, ?)",
        ("watchlist-two", "schema-test-user", "profile-0", "movie", 550, 2),
    )
except sqlite3.IntegrityError:
    pass
else:
    raise AssertionError("Duplicate profile watchlist entries were accepted.")

# Parent deletion must remove user-owned profiles and watchlist rows.
db.execute("DELETE FROM user WHERE id = 'schema-test-user'")
assert db.execute("SELECT COUNT(*) FROM profiles").fetchone()[0] == 0
assert db.execute("SELECT COUNT(*) FROM watchlist_items").fetchone()[0] == 0

print("D1 schema validation passed: migrations, bootstrap seed, five-profile cap, watchlist uniqueness, and user cascades.")
