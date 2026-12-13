package com.goforer.wallora.core.database.dao

import androidx.paging.PagingSource
import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.goforer.wallora.core.database.entity.BookmarkPhotoEntity
import com.goforer.wallora.core.database.entity.PopularPhotoEntity
import com.goforer.wallora.core.database.entity.PopularRemoteKeyEntity
import com.goforer.wallora.core.database.entity.SearchHistoryEntity
import com.goforer.wallora.core.database.entity.UserAccountEntity
import com.goforer.wallora.core.database.entity.WallpaperHistoryEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface PopularPhotoDao {
    @Query("SELECT id FROM popular_photos")
    suspend fun ids(): List<String>

    @Query("SELECT * FROM popular_photos ORDER BY orderIndex ASC")
    fun pagingSource(): PagingSource<Int, PopularPhotoEntity>

    @Query("SELECT * FROM popular_photos ORDER BY orderIndex ASC LIMIT :limit")
    suspend fun getSnapshot(limit: Int = 30): List<PopularPhotoEntity>

    @Query("SELECT * FROM popular_photos WHERE id = :photoId LIMIT 1")
    suspend fun getPhotoById(photoId: String): PopularPhotoEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(photos: List<PopularPhotoEntity>)

    @Query("DELETE FROM popular_photos")
    suspend fun clearAll()
}

@Dao
interface PopularRemoteKeyDao {
    @Query("SELECT * FROM popular_remote_keys ORDER BY rowid DESC LIMIT 1")
    suspend fun tail(): PopularRemoteKeyEntity?

    @Query("SELECT * FROM popular_remote_keys WHERE photoId = :photoId")
    suspend fun remoteKeyByPhotoId(photoId: String): PopularRemoteKeyEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(remoteKeys: List<PopularRemoteKeyEntity>)

    @Query("DELETE FROM popular_remote_keys")
    suspend fun clearAll()
}

@Dao
interface SearchHistoryDao {
    @Query("SELECT query FROM search_history ORDER BY searchedAt DESC, rowid DESC LIMIT 10")
    fun observeRecentQueries(): Flow<List<String>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertQuery(entity: SearchHistoryEntity)

    @Query("DELETE FROM search_history WHERE rowid NOT IN (SELECT rowid FROM search_history ORDER BY searchedAt DESC, rowid DESC LIMIT 10)")
    suspend fun trimToTen()

    @Query("DELETE FROM search_history WHERE query = :query")
    suspend fun deleteQuery(query: String)

    @Query("DELETE FROM search_history")
    suspend fun clearAll()
}

@Dao
interface BookmarkPhotoDao {
    @Query("SELECT * FROM bookmarked_photos WHERE owner = :owner ORDER BY bookmarkedAt DESC")
    fun observeAllBookmarks(owner: String): Flow<List<BookmarkPhotoEntity>>

    @Query("SELECT id FROM bookmarked_photos WHERE owner = :owner")
    fun observeBookmarkedIds(owner: String): Flow<List<String>>

    @Query("SELECT EXISTS(SELECT 1 FROM bookmarked_photos WHERE owner = :owner AND id = :photoId)")
    fun observeIsBookmarked(photoId: String, owner: String): Flow<Boolean>

    @Query("SELECT EXISTS(SELECT 1 FROM bookmarked_photos WHERE owner = :owner AND id = :photoId)")
    suspend fun isBookmarked(photoId: String, owner: String): Boolean

    @Query("SELECT * FROM bookmarked_photos WHERE owner = :owner AND id = :photoId LIMIT 1")
    suspend fun getBookmarkById(photoId: String, owner: String): BookmarkPhotoEntity?

    @Query("SELECT * FROM bookmarked_photos WHERE owner = :owner ORDER BY bookmarkedAt DESC")
    suspend fun getAllBookmarksSnapshot(owner: String): List<BookmarkPhotoEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertBookmark(entity: BookmarkPhotoEntity)

    @Query("DELETE FROM bookmarked_photos WHERE owner = :owner AND id = :photoId")
    suspend fun deleteBookmarkById(photoId: String, owner: String)

    @Query("DELETE FROM bookmarked_photos WHERE owner = :owner")
    suspend fun clearAll(owner: String)
}

@Dao
interface WallpaperHistoryDao {
    @Query("SELECT EXISTS(SELECT 1 FROM wallpaper_history_logs WHERE downloadId = :downloadId AND owner = :owner)")
    suspend fun hasDownload(downloadId: Long, owner: String): Boolean

    @Query("SELECT * FROM wallpaper_history_logs WHERE owner = :owner ORDER BY createdAtMillis DESC LIMIT 100")
    fun observeHistoryLogs(owner: String): Flow<List<WallpaperHistoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLog(entity: WallpaperHistoryEntity)

    @Query("DELETE FROM wallpaper_history_logs WHERE owner = :owner")
    suspend fun clearAll(owner: String)
}

@Dao
interface UserAccountDao {
    @Query("SELECT * FROM user_accounts WHERE LOWER(loginId) = LOWER(:identifier) OR LOWER(email) = LOWER(:identifier) ORDER BY CASE WHEN LOWER(loginId) = LOWER(:identifier) THEN 0 ELSE 1 END LIMIT 1")
    suspend fun findByLoginIdOrEmail(identifier: String): UserAccountEntity?

    @Query("SELECT * FROM user_accounts WHERE socialProviderName = :providerName AND socialProviderUserId = :providerUserId LIMIT 1")
    suspend fun findBySocialIdentity(providerName: String, providerUserId: String): UserAccountEntity?

    @Query("SELECT * FROM user_accounts WHERE unsplashId = :uid LIMIT 1")
    suspend fun forUnsplash(uid: String): UserAccountEntity?

    @Query("SELECT * FROM user_accounts WHERE accountId = :accountId LIMIT 1")
    suspend fun findById(accountId: String): UserAccountEntity?

    @androidx.room.Upsert
    suspend fun upsertAccount(entity: UserAccountEntity)
}
