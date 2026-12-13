package com.goforer.wallora.core.domain

import android.net.Uri
import androidx.paging.PagingData
import com.goforer.wallora.core.data.repository.BookmarkRepository
import com.goforer.wallora.core.data.repository.PhotoRepository
import com.goforer.wallora.core.data.repository.UserSettingsRepository
import com.goforer.wallora.core.data.repository.WallpaperHistoryRepository
import com.goforer.wallora.core.data.repository.WallpaperRepository
import com.goforer.wallora.core.data.worker.AutoWallpaperScheduler
import com.goforer.wallora.core.model.AutoWallpaperInterval
import com.goforer.wallora.core.model.AutoWallpaperSource
import com.goforer.wallora.core.model.Photo
import com.goforer.wallora.core.model.ThemeMode
import com.goforer.wallora.core.model.UserSettings
import com.goforer.wallora.core.model.WallpaperHistoryLog
import com.goforer.wallora.core.model.WallpaperQuality
import com.goforer.wallora.core.model.WallpaperTarget
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import javax.inject.Inject

class SearchPhotosUseCase @Inject constructor(
    private val photoRepository: PhotoRepository,
) {
    operator fun invoke(query: String, portraitOnly: Boolean): Flow<PagingData<Photo>> =
        photoRepository.searchPhotos(query = query, portraitOnly = portraitOnly)
}

class GetPopularPhotosUseCase @Inject constructor(
    private val photoRepository: PhotoRepository,
) {
    operator fun invoke(): Flow<PagingData<Photo>> =
        photoRepository.getPopularPhotos()
}

class GetPhotoDetailUseCase @Inject constructor(
    private val photoRepository: PhotoRepository,
) {
    operator fun invoke(photoId: String): Flow<Photo> =
        photoRepository.getPhotoDetail(photoId)
}

class ManageSearchHistoryUseCase @Inject constructor(
    private val photoRepository: PhotoRepository,
) {
    fun observe(): Flow<List<String>> = photoRepository.observeRecentSearches()
    suspend fun save(query: String) = photoRepository.saveSearchQuery(query)
    suspend fun delete(query: String) = photoRepository.deleteSearchQuery(query)
}

class ManageBookmarksUseCase @Inject constructor(
    private val bookmarkRepository: BookmarkRepository,
) {
    fun observePhotos(): Flow<List<Photo>> = bookmarkRepository.observeBookmarkedPhotos()
    fun observeIds(): Flow<Set<String>> = bookmarkRepository.observeBookmarkedIds()
    fun observeIsBookmarked(photoId: String): Flow<Boolean> =
        bookmarkRepository.observeIsBookmarked(photoId)

    suspend fun toggle(photo: Photo): Boolean = bookmarkRepository.toggleBookmark(photo)
    suspend fun remove(photoId: String) = bookmarkRepository.removeBookmark(photoId)
    suspend fun clearAll() = bookmarkRepository.clearAllBookmarks()
}

class ObserveUserSettingsUseCase @Inject constructor(
    private val userSettingsRepository: UserSettingsRepository,
) {
    operator fun invoke(): Flow<UserSettings> = userSettingsRepository.userSettings
}

class UpdateUserSettingsUseCase @Inject constructor(
    private val userSettingsRepository: UserSettingsRepository,
    private val autoWallpaperScheduler: AutoWallpaperScheduler,
    private val auth: ObserveAuthSessionUseCase,
) {
    suspend fun updateThemeMode(mode: ThemeMode) =
        userSettingsRepository.setThemeMode(mode)

    suspend fun updateDynamicColor(enabled: Boolean) =
        userSettingsRepository.setUseDynamicColor(enabled)

    suspend fun updateDefaultQuality(quality: WallpaperQuality) =
        userSettingsRepository.setDefaultQuality(quality)

    suspend fun updateAutoWallpaperInterval(interval: AutoWallpaperInterval) {
        val session = auth().first()
        if (!session.isAuthenticated && interval != AutoWallpaperInterval.OFF) return
        userSettingsRepository.setAutoWallpaperInterval(interval)
        val current = userSettingsRepository.userSettings.first()
        autoWallpaperScheduler.schedulePeriodicAutoWallpaper(
            interval = interval,
            wifiOnly = current.autoWallpaperWifiOnly, identity = session.workIdentity,
        )
    }

    suspend fun updateAutoWallpaperSource(source: AutoWallpaperSource) =
        userSettingsRepository.setAutoWallpaperSource(source)

    suspend fun updateAutoWallpaperTarget(target: WallpaperTarget) =
        userSettingsRepository.setAutoWallpaperTarget(target)

    suspend fun updateAutoWallpaperWifiOnly(wifiOnly: Boolean) {
        userSettingsRepository.setAutoWallpaperWifiOnly(wifiOnly)
        val current = userSettingsRepository.userSettings.first()
        val session = auth().first()
        if (session.isAuthenticated && current.autoWallpaperInterval != AutoWallpaperInterval.OFF) {
            autoWallpaperScheduler.schedulePeriodicAutoWallpaper(
                interval = current.autoWallpaperInterval,
                wifiOnly = wifiOnly, identity = session.workIdentity,
            )
        }
    }

    suspend fun triggerInstantAutoWallpaper(): Boolean {
        val session = auth().first()
        if (!session.isAuthenticated) return false
        autoWallpaperScheduler.triggerInstantAutoWallpaper(
            userSettingsRepository.userSettings.first().autoWallpaperWifiOnly, session.workIdentity
        )
        return true
    }
}

class DownloadWallpaperUseCase @Inject constructor(
    private val wallpaperRepository: WallpaperRepository,
) {
    suspend fun enqueueDownload(
        photo: Photo,
        quality: WallpaperQuality,
        screenWidthPx: Int,
        screenHeightPx: Int,
    ): Result<Long> = wallpaperRepository.enqueueWallpaperDownload(
        photo = photo,
        quality = quality,
        screenWidthPx = screenWidthPx,
        screenHeightPx = screenHeightPx,
    )

    suspend fun saveForSystemCrop(
        photo: Photo,
        quality: WallpaperQuality,
        screenWidthPx: Int,
        screenHeightPx: Int,
    ): Result<Uri> = wallpaperRepository.saveWallpaperToMediaStore(
        photo = photo,
        quality = quality,
        screenWidthPx = screenWidthPx,
        screenHeightPx = screenHeightPx,
    )
}

class ApplyPhoneWallpaperUseCase @Inject constructor(
    private val wallpaperRepository: WallpaperRepository,
) {
    suspend operator fun invoke(
        photo: Photo,
        target: WallpaperTarget,
        screenWidthPx: Int,
        screenHeightPx: Int,
    ): Result<Unit> = wallpaperRepository.applyPhoneWallpaper(
        photo = photo,
        target = target,
        screenWidthPx = screenWidthPx,
        screenHeightPx = screenHeightPx,
    )
}

class ManageWallpaperHistoryUseCase @Inject constructor(
    private val historyRepository: WallpaperHistoryRepository,
) {
    fun observeLogs(): Flow<List<WallpaperHistoryLog>> = historyRepository.observeHistoryLogs()
    suspend fun clearAll() = historyRepository.clearHistory()
}
