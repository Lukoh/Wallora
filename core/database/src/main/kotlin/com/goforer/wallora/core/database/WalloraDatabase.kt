package com.goforer.wallora.core.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.goforer.wallora.core.database.dao.BookmarkPhotoDao
import com.goforer.wallora.core.database.dao.PopularPhotoDao
import com.goforer.wallora.core.database.dao.PopularRemoteKeyDao
import com.goforer.wallora.core.database.dao.SearchHistoryDao
import com.goforer.wallora.core.database.dao.UserAccountDao
import com.goforer.wallora.core.database.dao.WallpaperHistoryDao
import com.goforer.wallora.core.database.entity.BookmarkPhotoEntity
import com.goforer.wallora.core.database.entity.PopularPhotoEntity
import com.goforer.wallora.core.database.entity.PopularRemoteKeyEntity
import com.goforer.wallora.core.database.entity.SearchHistoryEntity
import com.goforer.wallora.core.database.entity.UserAccountEntity
import com.goforer.wallora.core.database.entity.WallpaperHistoryEntity
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Database(
    entities = [
        PopularPhotoEntity::class,
        PopularRemoteKeyEntity::class,
        SearchHistoryEntity::class,
        BookmarkPhotoEntity::class,
        WallpaperHistoryEntity::class,
        UserAccountEntity::class,
    ],
    version = 3,
    exportSchema = true,
)
abstract class WalloraDatabase : RoomDatabase() {
    abstract fun popularPhotoDao(): PopularPhotoDao
    abstract fun popularRemoteKeyDao(): PopularRemoteKeyDao
    abstract fun searchHistoryDao(): SearchHistoryDao
    abstract fun bookmarkPhotoDao(): BookmarkPhotoDao
    abstract fun wallpaperHistoryDao(): WallpaperHistoryDao
    abstract fun userAccountDao(): UserAccountDao
}

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun providesWalloraDatabase(
        @ApplicationContext context: Context,
    ): WalloraDatabase = Room.databaseBuilder(
        context,
        WalloraDatabase::class.java,
        "wallora.db",
    ).addMigrations(Migration2To3).build()

    @Provides
    fun providesBookmarkPhotoDao(db: WalloraDatabase): BookmarkPhotoDao = db.bookmarkPhotoDao()

    @Provides
    fun providesWallpaperHistoryDao(db: WalloraDatabase): WallpaperHistoryDao = db.wallpaperHistoryDao()

    @Provides
    fun providesUserAccountDao(db: WalloraDatabase): UserAccountDao = db.userAccountDao()
}

/** Preserve v2 device bookmarks in the guest scope. Never reassign unknown history. */
object Migration2To3 : androidx.room.migration.Migration(2, 3) {
    override fun migrate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
        db.execSQL("CREATE TABLE bookmarks_v3 (owner TEXT NOT NULL, id TEXT NOT NULL, width INTEGER NOT NULL, height INTEGER NOT NULL, colorHex TEXT NOT NULL, description TEXT, likes INTEGER NOT NULL, rawUrl TEXT NOT NULL, fullUrl TEXT NOT NULL, regularUrl TEXT NOT NULL, smallUrl TEXT NOT NULL, thumbUrl TEXT NOT NULL, userId TEXT NOT NULL, username TEXT NOT NULL, userFullName TEXT NOT NULL, userProfileUrl TEXT, downloadLocation TEXT NOT NULL, cameraInfo TEXT, locationName TEXT, bookmarkedAt INTEGER NOT NULL, PRIMARY KEY(owner,id))")
        db.execSQL("INSERT INTO bookmarks_v3 SELECT '', id, width, height, colorHex, description, likes, rawUrl, fullUrl, regularUrl, smallUrl, thumbUrl, userId, username, userFullName, userProfileUrl, downloadLocation, cameraInfo, locationName, bookmarkedAt FROM bookmarked_photos")
        db.execSQL("DROP TABLE bookmarked_photos")
        db.execSQL("ALTER TABLE bookmarks_v3 RENAME TO bookmarked_photos")
        db.execSQL("ALTER TABLE wallpaper_history_logs ADD COLUMN owner TEXT NOT NULL DEFAULT ''")
        db.execSQL("ALTER TABLE wallpaper_history_logs ADD COLUMN downloadId INTEGER")
        db.execSQL("UPDATE wallpaper_history_logs SET owner = COALESCE((SELECT accountId FROM user_accounts WHERE actorAccountLabel = '@' || loginId LIMIT 1), 'legacy')")
        db.execSQL("ALTER TABLE user_accounts ADD COLUMN unsplashId TEXT")
        db.execSQL("UPDATE user_accounts SET unsplashId = socialProviderUserId WHERE socialProviderName = 'UNSPLASH_OAUTH'")
        db.execSQL("UPDATE user_accounts SET unsplashAccessToken = NULL")
        db.execSQL("DELETE FROM search_history WHERE rowid NOT IN (SELECT rowid FROM search_history ORDER BY searchedAt DESC, rowid DESC LIMIT 10)")
        db.execSQL("DELETE FROM popular_remote_keys")
        db.execSQL("DELETE FROM popular_photos")
    }
}
