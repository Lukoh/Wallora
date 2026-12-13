package com.goforer.wallora.core.network.model

import com.goforer.wallora.core.model.Photo
import com.goforer.wallora.core.model.PhotoUrls
import com.goforer.wallora.core.model.PhotoUser
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class SearchPhotosResponseDto(
    @SerialName("total") val total: Int,
    @SerialName("total_pages") val totalPages: Int,
    @SerialName("results") val results: List<PhotoDto>,
)

@Serializable
data class PhotoDto(
    @SerialName("id") val id: String,
    @SerialName("width") val width: Int,
    @SerialName("height") val height: Int,
    @SerialName("color") val color: String? = "#1E1E2E",
    @SerialName("description") val description: String? = null,
    @SerialName("alt_description") val altDescription: String? = null,
    @SerialName("likes") val likes: Int = 0,
    @SerialName("urls") val urls: PhotoUrlsDto,
    @SerialName("links") val links: PhotoLinksDto,
    @SerialName("user") val user: PhotoUserDto,
    @SerialName("exif") val exif: ExifDto? = null,
    @SerialName("location") val location: LocationDto? = null,
) {
    fun toExternalModel(isBookmarked: Boolean = false): Photo = Photo(
        id = id,
        width = width,
        height = height,
        colorHex = color ?: "#1E1E2E",
        description = description ?: altDescription,
        likes = likes,
        urls = PhotoUrls(
            raw = urls.raw,
            full = urls.full,
            regular = urls.regular,
            small = urls.small,
            thumb = urls.thumb,
        ),
        user = PhotoUser(
            id = user.id,
            username = user.username,
            name = user.name,
            profileImageUrl = user.profileImage?.medium,
        ),
        downloadLocation = links.downloadLocation,
        cameraInfo = exif?.name,
        locationName = location?.name,
        isBookmarked = isBookmarked,
    )
}

@Serializable
data class PhotoUrlsDto(
    @SerialName("raw") val raw: String,
    @SerialName("full") val full: String,
    @SerialName("regular") val regular: String,
    @SerialName("small") val small: String,
    @SerialName("thumb") val thumb: String,
)

@Serializable
data class PhotoLinksDto(
    @SerialName("download_location") val downloadLocation: String,
)

@Serializable
data class PhotoUserDto(
    @SerialName("id") val id: String,
    @SerialName("username") val username: String,
    @SerialName("name") val name: String,
    @SerialName("profile_image") val profileImage: ProfileImageDto? = null,
)

@Serializable
data class ProfileImageDto(
    @SerialName("medium") val medium: String? = null,
)

@Serializable
data class ExifDto(
    @SerialName("name") val name: String? = null,
)

@Serializable
data class LocationDto(
    @SerialName("name") val name: String? = null,
)

@Serializable
data class DownloadTrackResponseDto(
    @SerialName("url") val url: String? = null,
)
