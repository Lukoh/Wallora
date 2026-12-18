package com.goforer.wallora.core.data.repository

import com.goforer.wallora.core.datastore.WalloraPreferencesDataSource
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import androidx.room.withTransaction
import androidx.paging.ExperimentalPagingApi
import androidx.paging.Pager
import androidx.paging.PagingConfig
import androidx.paging.PagingData
import androidx.paging.map
import com.goforer.wallora.core.common.AppDispatchers
import com.goforer.wallora.core.common.Dispatcher
import com.goforer.wallora.core.data.paging.PopularPhotosRemoteMediator
import com.goforer.wallora.core.data.paging.SearchPhotosPagingSource
import com.goforer.wallora.core.database.WalloraDatabase
import com.goforer.wallora.core.database.entity.SearchHistoryEntity
import com.goforer.wallora.core.model.Photo
import com.goforer.wallora.core.network.api.UnsplashApiService
import com.goforer.wallora.core.network.demo.DemoWallpaperCatalog
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Named
import javax.inject.Singleton

interface PhotoRepository {
    fun searchPhotos(query: String, portraitOnly: Boolean): Flow<PagingData<Photo>>
    fun getPopularPhotos(): Flow<PagingData<Photo>>
    fun getPhotoDetail(photoId: String): Flow<Photo>
    fun observeRecentSearches(): Flow<List<String>>
    suspend fun saveSearchQuery(query: String)
    suspend fun deleteSearchQuery(query: String)
}

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
@Singleton
class PhotoRepositoryImpl @Inject constructor(
    private val preferences: WalloraPreferencesDataSource,
    private val apiService: UnsplashApiService,
    @Named("hasUnsplashApiKey") private val hasApiKey: Boolean,
    private val database: WalloraDatabase,
    @Dispatcher(AppDispatchers.IO) private val ioDispatcher: CoroutineDispatcher,
) : PhotoRepository {

    override fun searchPhotos(
        query: String,
        portraitOnly: Boolean,
    ): Flow<PagingData<Photo>> = Pager(
        config = PagingConfig(
            pageSize = PAGE_SIZE,
            prefetchDistance = 6,
            initialLoadSize = PAGE_SIZE,
            enablePlaceholders = false,
        ),
        pagingSourceFactory = {
            SearchPhotosPagingSource(
                apiService = apiService,
                hasApiKey = hasApiKey,
                query = query,
                portraitOnly = portraitOnly,
            )
        },
    ).flow

    @OptIn(ExperimentalPagingApi::class)
    override fun getPopularPhotos(): Flow<PagingData<Photo>> = Pager(
        config = PagingConfig(
            pageSize = PAGE_SIZE,
            prefetchDistance = 6,
            initialLoadSize = PAGE_SIZE,
            enablePlaceholders = false,
        ),
        remoteMediator = PopularPhotosRemoteMediator(
            apiService = apiService,
            hasApiKey = hasApiKey,
            database = database,
        ),
        pagingSourceFactory = { database.popularPhotoDao().pagingSource() },
    ).flow.map { pagingData ->
        pagingData.map { entity -> entity.toExternalModel() }
    }

    override fun getPhotoDetail(photoId: String): Flow<Photo> = flow {
        val owner = preferences.authSession.first().accountId
        val isSaved = database.bookmarkPhotoDao().isBookmarked(photoId, owner)

        // 1) Immediately emit from bookmark archive or popular feed local cache
        val cachedBookmark = database.bookmarkPhotoDao().getBookmarkById(photoId, owner)?.toExternalModel()
        val cachedPopular = database.popularPhotoDao().getPhotoById(photoId)?.toExternalModel(isSaved)
        val localHit = cachedBookmark ?: cachedPopular ?: DemoWallpaperCatalog.findById(photoId)
            ?.copy(isBookmarked = isSaved)

        if (localHit != null) {
            emit(localHit)
        }

        // 2) Fetch latest detail info (EXIF, location, etc.) if API key is available and it's a real Unsplash ID
        if (hasApiKey && !photoId.startsWith("wallora-")) {
            val remoteDetail = try {
                apiService.getPhotoDetail(photoId).toExternalModel(isSaved)
            } catch (e: Exception) {
                if (e is kotlin.coroutines.cancellation.CancellationException || localHit == null) throw e
                return@flow
            }
            emit(remoteDetail)
        } else if (localHit == null) {
            throw IllegalStateException("Requested photo ($photoId) not found.")
        }
    }.flowOn(ioDispatcher)

    override fun observeRecentSearches(): Flow<List<String>> =
        database.searchHistoryDao().observeRecentQueries()

    override suspend fun saveSearchQuery(query: String) = withContext(ioDispatcher) {
        val trimmed = query.trim()
        if (trimmed.isNotEmpty()) {
            database.withTransaction {
                val dao = database.searchHistoryDao()
                dao.upsertQuery(SearchHistoryEntity(query = trimmed, searchedAt = System.currentTimeMillis()))
                dao.trimToTen()
            }
        }
    }

    override suspend fun deleteSearchQuery(query: String) = withContext(ioDispatcher) {
        database.searchHistoryDao().deleteQuery(query)
    }

    companion object {
        private const val PAGE_SIZE = 20
    }
}
