"""Test the SQL in the actual v2 to v3 Room migration. Run from the project root."""
from pathlib import Path
import sqlite3
import re

src = Path("core/database/src/main/kotlin/com/goforer/wallora/core/database")
ddl = (src / "WalloraDatabase.kt").read_text(encoding="utf-8")
statements = re.findall(r'db\.execSQL\("([^"]+)"\)', ddl)
assert len(statements) >= 10
db = sqlite3.connect(":memory:")
db.executescript("""
CREATE TABLE bookmarked_photos(
  id TEXT PRIMARY KEY, width INTEGER, height INTEGER, colorHex TEXT, description TEXT,
  likes INTEGER, rawUrl TEXT, fullUrl TEXT, regularUrl TEXT, smallUrl TEXT, thumbUrl TEXT,
  userId TEXT, username TEXT, userFullName TEXT, userProfileUrl TEXT,
  downloadLocation TEXT, cameraInfo TEXT, locationName TEXT, bookmarkedAt INTEGER);
INSERT INTO bookmarked_photos VALUES('a',1,2,'#000',NULL,0,'r','f','g','s','t','u','name','author',NULL,'',NULL,NULL,10);
CREATE TABLE wallpaper_history_logs(id INTEGER PRIMARY KEY, actorAccountLabel TEXT);
INSERT INTO wallpaper_history_logs VALUES(1,'@alpha'),(2,'unknown');
CREATE TABLE user_accounts(accountId TEXT PRIMARY KEY, loginId TEXT, socialProviderName TEXT, socialProviderUserId TEXT, unsplashAccessToken TEXT);
INSERT INTO user_accounts VALUES('A','alpha','UNSPLASH_OAUTH','external','old');
CREATE TABLE popular_remote_keys(photoId TEXT PRIMARY KEY);
CREATE TABLE popular_photos(id TEXT PRIMARY KEY);
CREATE TABLE search_history(query TEXT PRIMARY KEY, searchedAt INTEGER);
""")
db.executemany("INSERT INTO search_history VALUES(?,?)", [(f"query{i}",i) for i in range(13)])
with db:
    for statement in statements:
        db.execute(statement)
assert db.execute("SELECT owner,id FROM bookmarked_photos").fetchall() == [("", "a")]
assert db.execute("SELECT owner FROM wallpaper_history_logs ORDER BY id").fetchall() == [("A",),("legacy",)]
assert db.execute("SELECT accountId,unsplashId,unsplashAccessToken FROM user_accounts").fetchone() == ("A","external",None)
assert db.execute("SELECT COUNT(*),MIN(searchedAt) FROM search_history").fetchone() == (10,3)
db.execute("INSERT INTO bookmarked_photos SELECT 'A',id,width,height,colorHex,description,likes,rawUrl,fullUrl,regularUrl,smallUrl,thumbUrl,userId,username,userFullName,userProfileUrl,downloadLocation,cameraInfo,locationName,bookmarkedAt FROM bookmarked_photos")
assert db.execute("SELECT COUNT(*) FROM bookmarked_photos").fetchone()[0] == 2
assert db.execute("PRAGMA integrity_check").fetchone() == ("ok",)
print("v2 to v3 SQL fixture passed",len(statements),"statements")
