package com.goforer.wallora.core.database.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.goforer.wallora.core.model.Photo
import com.goforer.wallora.core.model.PhotoUrls
import com.goforer.wallora.core.model.PhotoUser
import com.goforer.wallora.core.model.WallpaperActionType
import com.goforer.wallora.core.model.WallpaperHistoryLog

@Entity(tableName = "popular_photos")
data class PopularPhotoEntity(
    @PrimaryKey val id: String,
    val orderIndex: Int,
    val width: Int,
    val height: Int,
    val colorHex: String,
    val description: String?,
    val likes: Int,
    val rawUrl: String,
    val fullUrl: String,
    val regularUrl: String,
    val smallUrl: String,
    val thumbUrl: String,
    val userId: String,
    val username: String,
    val userFullName: String,
    val userProfileUrl: String?,
    val downloadLocation: String,
    val cameraInfo: String? = null,
    val locationName: String? = null,
) {
    fun toExternalModel(isBookmarked: Boolean = false): Photo = Photo(
        id = id,
        width = width,
        height = height,
        colorHex = colorHex,
        description = description,
        likes = likes,
        urls = PhotoUrls(
            raw = rawUrl,
            full = fullUrl,
            regular = regularUrl,
            small = smallUrl,
            thumb = thumbUrl,
        ),
        user = PhotoUser(
            id = userId,
            username = username,
            name = userFullName,
            profileImageUrl = userProfileUrl,
        ),
        downloadLocation = downloadLocation,
        cameraInfo = cameraInfo,
        locationName = locationName,
        isBookmarked = isBookmarked,
    )
}

@Entity(tableName = "popular_remote_keys")
data class PopularRemoteKeyEntity(
    @PrimaryKey val photoId: String,
    val prevKey: Int?,
    val nextKey: Int?,
)

@Entity(tableName = "search_history")
data class SearchHistoryEntity(
    @PrimaryKey val query: String,
    val searchedAt: Long,
)

@Entity(tableName = "bookmarked_photos", primaryKeys = ["owner", "id"])
data class BookmarkPhotoEntity(
    val owner: String = "",
    val id: String,
    val width: Int,
    val height: Int,
    val colorHex: String,
    val description: String?,
    val likes: Int,
    val rawUrl: String,
    val fullUrl: String,
    val regularUrl: String,
    val smallUrl: String,
    val thumbUrl: String,
    val userId: String,
    val username: String,
    val userFullName: String,
    val userProfileUrl: String?,
    val downloadLocation: String,
    val cameraInfo: String?,
    val locationName: String?,
    val bookmarkedAt: Long,
) {
    fun toExternalModel(): Photo = Photo(
        id = id,
        width = width,
        height = height,
        colorHex = colorHex,
        description = description,
        likes = likes,
        urls = PhotoUrls(
            raw = rawUrl,
            full = fullUrl,
            regular = regularUrl,
            small = smallUrl,
            thumb = thumbUrl,
        ),
        user = PhotoUser(
            id = userId,
            username = username,
            name = userFullName,
            profileImageUrl = userProfileUrl,
        ),
        downloadLocation = downloadLocation,
        cameraInfo = cameraInfo,
        locationName = locationName,
        isBookmarked = true,
    )

    companion object {
        fun fromExternalModel(photo: Photo, timestamp: Long = System.currentTimeMillis()) =
            BookmarkPhotoEntity(
                id = photo.id,
                width = photo.width,
                height = photo.height,
                colorHex = photo.colorHex,
                description = photo.description,
                likes = photo.likes,
                rawUrl = photo.urls.raw,
                fullUrl = photo.urls.full,
                regularUrl = photo.urls.regular,
                smallUrl = photo.urls.small,
                thumbUrl = photo.urls.thumb,
                userId = photo.user.id,
                username = photo.user.username,
                userFullName = photo.user.name,
                userProfileUrl = photo.user.profileImageUrl,
                downloadLocation = photo.downloadLocation,
                cameraInfo = photo.cameraInfo,
                locationName = photo.locationName,
                bookmarkedAt = timestamp,
            )
    }
}

@Entity(tableName = "wallpaper_history_logs")
data class WallpaperHistoryEntity(
    @androidx.room.ColumnInfo(defaultValue = "''") val owner: String = "",
    val downloadId: Long? = null,
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val photoId: String,
    val photoThumbUrl: String,
    val photographerName: String,
    val actionTypeName: String,
    val detailMessage: String,
    val actorAccountLabel: String = "Guest",
    val createdAtMillis: Long,
) {
    fun toExternalModel(): WallpaperHistoryLog = WallpaperHistoryLog(
        id = id,
        photoId = photoId,
        photoThumbUrl = photoThumbUrl,
        photographerName = photographerName,
        actionType = runCatching { WallpaperActionType.valueOf(actionTypeName) }
            .getOrDefault(WallpaperActionType.DOWNLOAD),
        detailMessage = detailMessage,
        actorAccountLabel = actorAccountLabel,
        createdAtMillis = createdAtMillis,
    )
}

@Entity(
    tableName = "user_accounts",
    indices = [
        Index(value = ["loginId"], unique = true),
        Index(value = ["email"]),
    ]
)
data class UserAccountEntity(
    @PrimaryKey val accountId: String,
    val loginId: String,
    val email: String,
    val displayName: String,
    val avatarUrl: String?,
    val passwordHash: String?,
    val passwordSalt: String?,
    val socialProviderName: String?,
    val socialProviderUserId: String?,
    val unsplashUsername: String,
    val unsplashAccessToken: String?,
    val unsplashId: String? = null,
    val createdAtMillis: Long,
)
