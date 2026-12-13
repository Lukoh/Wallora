package com.goforer.wallora.core.data.repository

import com.goforer.wallora.core.datastore.WalloraPreferencesDataSource
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import androidx.room.withTransaction
import com.goforer.wallora.core.common.AppDispatchers
import com.goforer.wallora.core.common.Dispatcher
import com.goforer.wallora.core.database.dao.WallpaperHistoryDao
import com.goforer.wallora.core.database.entity.WallpaperHistoryEntity
import com.goforer.wallora.core.model.Photo
import com.goforer.wallora.core.model.WallpaperActionType
import com.goforer.wallora.core.model.WallpaperHistoryLog
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

interface WallpaperHistoryRepository {
    fun observeHistoryLogs(): Flow<List<WallpaperHistoryLog>>
    suspend fun recordEvent(
        photo: Photo,
        actionType: WallpaperActionType,
        detailMessage: String,
        actorAccountLabel: String,
        owner: String,
    )
    suspend fun clearHistory()
}

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
@Singleton
class WallpaperHistoryRepositoryImpl @Inject constructor(
    private val preferences: WalloraPreferencesDataSource,
    private val historyDao: WallpaperHistoryDao,
    @Dispatcher(AppDispatchers.IO) private val ioDispatcher: CoroutineDispatcher,
) : WallpaperHistoryRepository {

    override fun observeHistoryLogs(): Flow<List<WallpaperHistoryLog>> =
        preferences.authSession.flatMapLatest { historyDao.observeHistoryLogs(it.accountId) }.map { entities ->
            entities.map { it.toExternalModel() }
        }

    override suspend fun recordEvent(
        photo: Photo,
        actionType: WallpaperActionType,
        detailMessage: String,
        actorAccountLabel: String,
        owner: String,
    ) = withContext(ioDispatcher) {
        historyDao.insertLog(
            WallpaperHistoryEntity(
                owner = owner,
                photoId = photo.id,
                photoThumbUrl = photo.urls.small,
                photographerName = photo.user.name,
                actionTypeName = actionType.name,
                detailMessage = detailMessage,
                actorAccountLabel = actorAccountLabel,
                createdAtMillis = System.currentTimeMillis(),
            )
        )
    }

    override suspend fun clearHistory() = withContext(ioDispatcher) {
        historyDao.clearAll(preferences.authSession.first().accountId)
    }
}
