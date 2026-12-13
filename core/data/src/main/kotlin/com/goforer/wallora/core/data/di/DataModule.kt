package com.goforer.wallora.core.data.di

import com.goforer.wallora.core.data.repository.AuthRepository
import com.goforer.wallora.core.data.repository.AuthRepositoryImpl
import com.goforer.wallora.core.data.repository.BookmarkRepository
import com.goforer.wallora.core.data.repository.BookmarkRepositoryImpl
import com.goforer.wallora.core.data.repository.PhotoRepository
import com.goforer.wallora.core.data.repository.PhotoRepositoryImpl
import com.goforer.wallora.core.data.repository.UserSettingsRepository
import com.goforer.wallora.core.data.repository.UserSettingsRepositoryImpl
import com.goforer.wallora.core.data.repository.WallpaperHistoryRepository
import com.goforer.wallora.core.data.repository.WallpaperHistoryRepositoryImpl
import com.goforer.wallora.core.data.repository.WallpaperRepository
import com.goforer.wallora.core.data.repository.WallpaperRepositoryImpl
import com.goforer.wallora.core.data.worker.AutoWallpaperScheduler
import com.goforer.wallora.core.data.worker.AutoWallpaperSchedulerImpl
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class DataModule {

    @Binds
    @Singleton
    abstract fun bindsAuthRepository(impl: AuthRepositoryImpl): AuthRepository

    @Binds
    @Singleton
    abstract fun bindsPhotoRepository(impl: PhotoRepositoryImpl): PhotoRepository

    @Binds
    @Singleton
    abstract fun bindsBookmarkRepository(impl: BookmarkRepositoryImpl): BookmarkRepository

    @Binds
    @Singleton
    abstract fun bindsUserSettingsRepository(impl: UserSettingsRepositoryImpl): UserSettingsRepository

    @Binds
    @Singleton
    abstract fun bindsWallpaperHistoryRepository(
        impl: WallpaperHistoryRepositoryImpl,
    ): WallpaperHistoryRepository

    @Binds
    @Singleton
    abstract fun bindsWallpaperRepository(impl: WallpaperRepositoryImpl): WallpaperRepository

    @Binds
    @Singleton
    abstract fun bindsAutoWallpaperScheduler(
        impl: AutoWallpaperSchedulerImpl,
    ): AutoWallpaperScheduler
}
