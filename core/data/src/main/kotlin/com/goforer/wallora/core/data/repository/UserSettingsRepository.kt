package com.goforer.wallora.core.data.repository

import com.goforer.wallora.core.datastore.WalloraPreferencesDataSource
import com.goforer.wallora.core.model.AutoWallpaperInterval
import com.goforer.wallora.core.model.AutoWallpaperSource
import com.goforer.wallora.core.model.ThemeMode
import com.goforer.wallora.core.model.UserSettings
import com.goforer.wallora.core.model.WallpaperQuality
import com.goforer.wallora.core.model.WallpaperTarget
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

interface UserSettingsRepository {
    val userSettings: Flow<UserSettings>
    suspend fun setThemeMode(mode: ThemeMode)
    suspend fun setUseDynamicColor(enabled: Boolean)
    suspend fun setDefaultQuality(quality: WallpaperQuality)
    suspend fun setAutoWallpaperInterval(interval: AutoWallpaperInterval)
    suspend fun setAutoWallpaperSource(source: AutoWallpaperSource)
    suspend fun setAutoWallpaperTarget(target: WallpaperTarget)
    suspend fun setAutoWallpaperWifiOnly(wifiOnly: Boolean)
    suspend fun setLastAutoWallpaperPhotoId(photoId: String)
}

@Singleton
class UserSettingsRepositoryImpl @Inject constructor(
    private val preferencesDataSource: WalloraPreferencesDataSource,
) : UserSettingsRepository {

    override val userSettings: Flow<UserSettings> = preferencesDataSource.userSettings

    override suspend fun setThemeMode(mode: ThemeMode) =
        preferencesDataSource.setThemeMode(mode)

    override suspend fun setUseDynamicColor(enabled: Boolean) =
        preferencesDataSource.setUseDynamicColor(enabled)

    override suspend fun setDefaultQuality(quality: WallpaperQuality) =
        preferencesDataSource.setDefaultQuality(quality)

    override suspend fun setAutoWallpaperInterval(interval: AutoWallpaperInterval) =
        preferencesDataSource.setAutoWallpaperInterval(interval)

    override suspend fun setAutoWallpaperSource(source: AutoWallpaperSource) =
        preferencesDataSource.setAutoWallpaperSource(source)

    override suspend fun setAutoWallpaperTarget(target: WallpaperTarget) =
        preferencesDataSource.setAutoWallpaperTarget(target)

    override suspend fun setAutoWallpaperWifiOnly(wifiOnly: Boolean) =
        preferencesDataSource.setAutoWallpaperWifiOnly(wifiOnly)

    override suspend fun setLastAutoWallpaperPhotoId(photoId: String) =
        preferencesDataSource.setLastAutoWallpaperPhotoId(photoId)
}
