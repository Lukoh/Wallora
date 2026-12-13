package com.goforer.wallora.core.data.paging

import androidx.paging.PagingSource
import androidx.paging.PagingState
import com.goforer.wallora.core.model.Photo
import com.goforer.wallora.core.network.api.UnsplashApiService
import com.goforer.wallora.core.network.demo.DemoWallpaperCatalog

class SearchPhotosPagingSource(
    private val apiService: UnsplashApiService,
    private val hasApiKey: Boolean,
    private val query: String,
    private val portraitOnly: Boolean,
) : PagingSource<Int, Photo>() {

    override fun getRefreshKey(state: PagingState<Int, Photo>): Int? {
        return state.anchorPosition?.let { anchor ->
            val page = state.closestPageToPosition(anchor)
            page?.prevKey?.plus(1) ?: page?.nextKey?.minus(1)
        }
    }

    override suspend fun load(params: LoadParams<Int>): LoadResult<Int, Photo> {
        val currentPage = params.key ?: STARTING_PAGE_INDEX
        if (query.isBlank()) {
            return LoadResult.Page(emptyList(), prevKey = null, nextKey = null)
        }

        if (!hasApiKey) {
            val demoResults = if (currentPage == STARTING_PAGE_INDEX) {
                DemoWallpaperCatalog.search(query = query, portraitOnly = portraitOnly)
            } else {
                emptyList()
            }
            return LoadResult.Page(
                data = demoResults,
                prevKey = null,
                nextKey = null,
            )
        }

        return try {
            val response = apiService.searchPhotos(
                query = query,
                page = currentPage,
                perPage = 20,
                orientation = if (portraitOnly) "portrait" else null,
            )
            val photos = response.results.map { it.toExternalModel() }
            val endOfPagination = photos.isEmpty() || currentPage >= response.totalPages

            LoadResult.Page(
                data = photos,
                prevKey = if (currentPage == STARTING_PAGE_INDEX) null else currentPage - 1,
                nextKey = if (endOfPagination) null else currentPage + 1,
            )
        } catch (e: kotlin.coroutines.cancellation.CancellationException) {
            throw e
        } catch (e: Exception) {
            LoadResult.Error(e)
        }
    }

    companion object {
        private const val STARTING_PAGE_INDEX = 1
        private const val MAX_PER_PAGE = 30
    }
}
