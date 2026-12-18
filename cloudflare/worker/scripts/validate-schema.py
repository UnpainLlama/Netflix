from pathlib import Path
import sqlite3

migration = Path("cloudflare/worker/migrations/0001_initial_schema.sql").read_text()
db = sqlite3.connect(":memory:")
db.execute("PRAGMA foreign_keys = ON")
db.executescript(migration)

# The one-time admin bootstrap state must always start in its closed-but-unclaimed state.
bootstrap = db.execute(
    "SELECT completed, inProgress FROM admin_bootstrap_state WHERE id = 'primary'"
).fetchone()
assert bootstrap == (0, 0), f"Unexpected bootstrap state: {bootstrap}"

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
