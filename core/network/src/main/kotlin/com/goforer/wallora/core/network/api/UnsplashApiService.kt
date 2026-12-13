package com.goforer.wallora.core.network.api

import com.goforer.wallora.core.network.model.DownloadTrackResponseDto
import com.goforer.wallora.core.network.model.PhotoDto
import com.goforer.wallora.core.network.model.SearchPhotosResponseDto
import com.goforer.wallora.core.network.model.UnsplashMeDto
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.Path
import retrofit2.http.Query
import retrofit2.http.Url

interface UnsplashApiService {

    @GET("search/photos")
    suspend fun searchPhotos(
        @Query("query") query: String,
        @Query("page") page: Int,
        @Query("per_page") perPage: Int,
        @Query("orientation") orientation: String? = null,
        @Query("content_filter") contentFilter: String = "high",
    ): SearchPhotosResponseDto

    @GET("photos")
    suspend fun getPopularPhotos(
        @Query("page") page: Int,
        @Query("per_page") perPage: Int,
        @Query("order_by") orderBy: String = "popular",
    ): List<PhotoDto>

    @GET("photos/{id}")
    suspend fun getPhotoDetail(
        @Path("id") photoId: String,
    ): PhotoDto

    @GET("me")
    suspend fun getCurrentUserProfile(
        @Header("Authorization") bearerHeader: String,
    ): UnsplashMeDto

    @GET
    suspend fun trackPhotoDownload(
        @Url downloadLocation: String,
    ): DownloadTrackResponseDto
}
