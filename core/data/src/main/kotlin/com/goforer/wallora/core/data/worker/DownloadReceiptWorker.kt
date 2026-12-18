package com.goforer.wallora.core.data.worker

import android.app.DownloadManager
import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.room.withTransaction
import androidx.work.*
import com.goforer.wallora.core.database.WalloraDatabase
import com.goforer.wallora.core.database.entity.WallpaperHistoryEntity
import com.goforer.wallora.core.model.*
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.concurrent.TimeUnit

/** An accepted DownloadManager request is not proof of a completed file. */
@HiltWorker
class DownloadReceiptWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val db: WalloraDatabase,
) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        val id = inputData.getLong("download", -1)
        val owner = inputData.getString("owner") ?: return@withContext Result.failure()
        val manager = applicationContext.getSystemService(DownloadManager::class.java)
            ?: return@withContext Result.failure()
        val status = manager.query(DownloadManager.Query().setFilterById(id))?.use { row ->
            if (row.moveToFirst()) row.getInt(row.getColumnIndexOrThrow(DownloadManager.COLUMN_STATUS)) else null
        }
        when (status) {
            DownloadManager.STATUS_SUCCESSFUL -> {
                if (manager.getUriForDownloadedFile(id) == null) return@withContext Result.failure()
                val readable = runCatching { manager.openDownloadedFile(id).use { it.statSize != 0L } }.getOrDefault(false)
                if (!readable) return@withContext Result.failure()
                db.withTransaction {
                    val dao = db.wallpaperHistoryDao()
                    if (!dao.hasDownload(id, owner)) dao.insertLog(WallpaperHistoryEntity(
                        owner = owner, downloadId = id, photoId = inputData.getString("photo").orEmpty(),
                        photoThumbUrl = inputData.getString("thumb").orEmpty(),
                        photographerName = inputData.getString("name").orEmpty(),
                        actionTypeName = WallpaperActionType.DOWNLOAD.name,
                        detailMessage = inputData.getString("quality").orEmpty() + " · Saved to Pictures/Wallora",
                        actorAccountLabel = inputData.getString("actor").orEmpty(),
                        createdAtMillis = System.currentTimeMillis()
                    ))
                }
                Result.success()
            }
            null, DownloadManager.STATUS_FAILED -> Result.failure()
            else -> Result.retry()
        }
    }

    companion object {
        fun schedule(context: Context, id: Long, photo: Photo, session: AuthSession, quality: WallpaperQuality) {
            val work = OneTimeWorkRequestBuilder<DownloadReceiptWorker>()
                .setInputData(workDataOf("download" to id, "owner" to session.accountId, "actor" to "@${session.loginId}",
                    "photo" to photo.id, "thumb" to photo.urls.small, "name" to photo.user.name, "quality" to quality.title))
                .setInitialDelay(3, TimeUnit.SECONDS)
                .setBackoffCriteria(BackoffPolicy.LINEAR, 15, TimeUnit.SECONDS).build()
            WorkManager.getInstance(context).enqueueUniqueWork("receipt_$id", ExistingWorkPolicy.KEEP, work)
        }
    }
}
