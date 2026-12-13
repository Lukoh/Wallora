package com.goforer.wallora.core.data.worker

import android.content.Context
import com.goforer.wallora.core.model.WallpaperRules
import kotlinx.coroutines.sync.withLock
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.goforer.wallora.core.data.notification.WallpaperNotificationHelper
import com.goforer.wallora.core.data.repository.UserSettingsRepository
import com.goforer.wallora.core.data.repository.WallpaperRepository
import com.goforer.wallora.core.database.WalloraDatabase
import com.goforer.wallora.core.model.AutoWallpaperSource
import com.goforer.wallora.core.model.Photo
import com.goforer.wallora.core.model.WallpaperActionType
import com.goforer.wallora.core.network.api.UnsplashApiService
import com.goforer.wallora.core.network.demo.DemoWallpaperCatalog
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import kotlinx.coroutines.flow.first
import javax.inject.Named

@HiltWorker
class AutoWallpaperWorker @AssistedInject constructor(
    @Assisted private val appContext: Context,
    @Assisted workerParams: WorkerParameters,
    private val userSettingsRepository: UserSettingsRepository,
    private val wallpaperRepository: WallpaperRepository,
    private val sessions: com.goforer.wallora.core.datastore.WalloraPreferencesDataSource,
    private val database: WalloraDatabase,
    private val apiService: UnsplashApiService,
    @Named("hasUnsplashApiKey") private val hasApiKey: Boolean,
    private val notificationHelper: WallpaperNotificationHelper,
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result = gate.withLock { runOnce() }

    private suspend fun runOnce(): Result {
        val session = sessions.authSession.first()
        val identity = inputData.getString("session") ?: return Result.failure()
        val periodic = inputData.getBoolean("periodic", true)
        val settings = userSettingsRepository.userSettings.first()
        if (!WallpaperRules.canRun(session, identity, periodic, settings.autoWallpaperInterval)) return Result.failure()
        val lastPhotoId = settings.lastAutoWallpaperPhotoId

        val candidatePool: List<Photo> = when (settings.autoWallpaperSource) {
            AutoWallpaperSource.BOOKMARKS_FIRST -> {
                val bookmarks = database.bookmarkPhotoDao().getAllBookmarksSnapshot(session.accountId)
                    .map { it.toExternalModel() }
                bookmarks.filter { hasApiKey || DemoWallpaperCatalog.findById(it.id) != null }
                    .ifEmpty { fetchPopularPool() }
            }
            AutoWallpaperSource.POPULAR_FEED -> fetchPopularPool()
        }

        if (candidatePool.isEmpty()) return if (runAttemptCount < 3) Result.retry() else Result.failure()
        val selectedPhoto = WallpaperRules.candidates(candidatePool, lastPhotoId).random()
        val (widthPx, heightPx) = com.goforer.wallora.core.common.ScreenSize.current(appContext)
        if (isStopped || sessions.authSession.first().workIdentity != identity) return Result.failure()
        return wallpaperRepository.applyPhoneWallpaper(
            photo = selectedPhoto,
            target = settings.autoWallpaperTarget,
            screenWidthPx = widthPx,
            screenHeightPx = heightPx,
            actionType = WallpaperActionType.AUTO_WALLPAPER,
            expectedIdentity = identity,
        ).fold(
            onSuccess = {
                if (sessions.authSession.first().workIdentity != identity) return Result.success()
                userSettingsRepository.setLastAutoWallpaperPhotoId(selectedPhoto.id)
                runCatching {
                notificationHelper.showAutoWallpaperChangedNotification(
                    photographerName = selectedPhoto.user.name,
                    targetLabel = settings.autoWallpaperTarget.label,
                )
                }
                Result.success()
            },
            onFailure = {
                if (runAttemptCount < 3) Result.retry() else Result.failure()
            }
        )
    }

    companion object { private val gate = kotlinx.coroutines.sync.Mutex() }

    private suspend fun fetchPopularPool(): List<Photo> {
        val cached = database.popularPhotoDao().getSnapshot(30).map { it.toExternalModel() }
        if (cached.isNotEmpty()) return cached

        return if (hasApiKey) {
            runCatching {
                apiService.getPopularPhotos(page = 1, perPage = 20).map { it.toExternalModel() }
            }.getOrElse { if (it is kotlin.coroutines.cancellation.CancellationException) throw it else emptyList() }
        } else {
            DemoWallpaperCatalog.allPhotos
        }
    }
}
