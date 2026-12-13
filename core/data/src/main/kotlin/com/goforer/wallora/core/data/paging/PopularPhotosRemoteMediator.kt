package com.goforer.wallora.core.data.paging

import androidx.paging.ExperimentalPagingApi
import androidx.paging.LoadType
import androidx.paging.PagingState
import androidx.paging.RemoteMediator
import androidx.room.withTransaction
import com.goforer.wallora.core.database.WalloraDatabase
import com.goforer.wallora.core.database.entity.PopularPhotoEntity
import com.goforer.wallora.core.database.entity.PopularRemoteKeyEntity
import com.goforer.wallora.core.network.api.UnsplashApiService
import com.goforer.wallora.core.network.demo.DemoWallpaperCatalog

@OptIn(ExperimentalPagingApi::class)
class PopularPhotosRemoteMediator(
    private val apiService: UnsplashApiService,
    private val hasApiKey: Boolean,
    private val database: WalloraDatabase,
) : RemoteMediator<Int, PopularPhotoEntity>() {

    private val photoDao = database.popularPhotoDao()
    private val remoteKeyDao = database.popularRemoteKeyDao()

    override suspend fun load(
        loadType: LoadType,
        state: PagingState<Int, PopularPhotoEntity>,
    ): MediatorResult {
        val page = when (loadType) {
            LoadType.REFRESH -> 1
            LoadType.PREPEND -> return MediatorResult.Success(endOfPaginationReached = true)
            LoadType.APPEND -> {
                val remoteKey = remoteKeyDao.tail()
                remoteKey?.nextKey ?: return MediatorResult.Success(
                    endOfPaginationReached = true
                )
            }
        }

        if (!hasApiKey) {
            database.withTransaction {
                if (loadType == LoadType.REFRESH) {
                    remoteKeyDao.clearAll()
                    photoDao.clearAll()
                }
                val demoPhotos = DemoWallpaperCatalog.allPhotos.sortedByDescending { it.likes }
                val entities = demoPhotos.mapIndexed { index, model ->
                    PopularPhotoEntity(
                        id = model.id,
                        orderIndex = index,
                        width = model.width,
                        height = model.height,
                        colorHex = model.colorHex,
                        description = model.description,
                        likes = model.likes,
                        rawUrl = model.urls.raw,
                        fullUrl = model.urls.full,
                        regularUrl = model.urls.regular,
                        smallUrl = model.urls.small,
                        thumbUrl = model.urls.thumb,
                        userId = model.user.id,
                        username = model.user.username,
                        userFullName = model.user.name,
                        userProfileUrl = model.user.profileImageUrl,
                        downloadLocation = model.downloadLocation,
                        cameraInfo = model.cameraInfo,
                        locationName = model.locationName,
                    )
                }
                val keys = demoPhotos.map {
                    PopularRemoteKeyEntity(photoId = it.id, prevKey = null, nextKey = null)
                }
                remoteKeyDao.insertAll(keys)
                photoDao.insertAll(entities)
            }
            return MediatorResult.Success(endOfPaginationReached = true)
        }

        return try {
            val perPage = state.config.pageSize
            val response = apiService.getPopularPhotos(
                page = page,
                perPage = perPage,
                orderBy = "popular",
            )
            val endOfPaginationReached = response.size < perPage

            database.withTransaction {
                if (loadType == LoadType.REFRESH) {
                    remoteKeyDao.clearAll()
                    photoDao.clearAll()
                }

                val prevKey = if (page == 1) null else page - 1
                val nextKey = if (endOfPaginationReached) null else page + 1
                val seen = photoDao.ids().toSet()
                val baseOrderIndex = seen.size
                val fresh = response.distinctBy { it.id }.filterNot { it.id in seen }

                val keys = response.map { dto ->
                    PopularRemoteKeyEntity(
                        photoId = dto.id,
                        prevKey = prevKey,
                        nextKey = nextKey,
                    )
                }

                val entities = fresh.mapIndexed { index, dto ->
                    val model = dto.toExternalModel()
                    PopularPhotoEntity(
                        id = model.id,
                        orderIndex = baseOrderIndex + index,
                        width = model.width,
                        height = model.height,
                        colorHex = model.colorHex,
                        description = model.description,
                        likes = model.likes,
                        rawUrl = model.urls.raw,
                        fullUrl = model.urls.full,
                        regularUrl = model.urls.regular,
                        smallUrl = model.urls.small,
                        thumbUrl = model.urls.thumb,
                        userId = model.user.id,
                        username = model.user.username,
                        userFullName = model.user.name,
                        userProfileUrl = model.user.profileImageUrl,
                        downloadLocation = model.downloadLocation,
                        cameraInfo = model.cameraInfo,
                        locationName = model.locationName,
                    )
                }

                remoteKeyDao.insertAll(keys)
                photoDao.insertAll(entities)
            }

            MediatorResult.Success(endOfPaginationReached = endOfPaginationReached)
        } catch (e: kotlin.coroutines.cancellation.CancellationException) {
            throw e
        } catch (e: Exception) {
            MediatorResult.Error(e)
        }
    }

}
