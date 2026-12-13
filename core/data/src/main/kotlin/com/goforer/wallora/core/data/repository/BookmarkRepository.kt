package com.goforer.wallora.core.data.repository

import com.goforer.wallora.core.datastore.WalloraPreferencesDataSource
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import androidx.room.withTransaction
import com.goforer.wallora.core.common.AppDispatchers
import com.goforer.wallora.core.common.Dispatcher
import com.goforer.wallora.core.database.dao.BookmarkPhotoDao
import com.goforer.wallora.core.database.entity.BookmarkPhotoEntity
import com.goforer.wallora.core.model.Photo
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

interface BookmarkRepository {
    fun observeBookmarkedPhotos(): Flow<List<Photo>>
    fun observeBookmarkedIds(): Flow<Set<String>>
    fun observeIsBookmarked(photoId: String): Flow<Boolean>
    suspend fun toggleBookmark(photo: Photo): Boolean
    suspend fun removeBookmark(photoId: String)
    suspend fun clearAllBookmarks()
}

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
@Singleton
class BookmarkRepositoryImpl @Inject constructor(
    private val preferences: WalloraPreferencesDataSource,
    private val db: com.goforer.wallora.core.database.WalloraDatabase,
    private val bookmarkPhotoDao: BookmarkPhotoDao,
    @Dispatcher(AppDispatchers.IO) private val ioDispatcher: CoroutineDispatcher,
) : BookmarkRepository {

    private val changes = preferences.authSession

    override fun observeBookmarkedPhotos(): Flow<List<Photo>> =
        changes.flatMapLatest { bookmarkPhotoDao.observeAllBookmarks(it.accountId) }
            .map { rows -> rows.map { it.toExternalModel() } }

    override fun observeBookmarkedIds(): Flow<Set<String>> =
        changes.flatMapLatest { bookmarkPhotoDao.observeBookmarkedIds(it.accountId) }.map { it.toSet() }

    override fun observeIsBookmarked(photoId: String): Flow<Boolean> =
        changes.flatMapLatest { bookmarkPhotoDao.observeIsBookmarked(photoId, it.accountId) }

    override suspend fun toggleBookmark(photo: Photo): Boolean = withContext(ioDispatcher) {
        val owner = changes.first().accountId
        db.withTransaction {
            if (bookmarkPhotoDao.isBookmarked(photo.id, owner)) {
                bookmarkPhotoDao.deleteBookmarkById(photo.id, owner)
                false
            } else {
                bookmarkPhotoDao.upsertBookmark(BookmarkPhotoEntity.fromExternalModel(photo).copy(owner = owner))
                true
            }
        }
    }

    override suspend fun removeBookmark(photoId: String) = withContext(ioDispatcher) {
        bookmarkPhotoDao.deleteBookmarkById(photoId, changes.first().accountId)
    }

    override suspend fun clearAllBookmarks() = withContext(ioDispatcher) {
        bookmarkPhotoDao.clearAll(changes.first().accountId)
    }
}
