package com.goforer.wallora.core.model

data class Photo(
    val id: String,
    val width: Int,
    val height: Int,
    val colorHex: String,
    val description: String?,
    val likes: Int,
    val urls: PhotoUrls,
    val user: PhotoUser,
    val downloadLocation: String,
    val cameraInfo: String? = null,
    val locationName: String? = null,
    val isBookmarked: Boolean = false,
) {
    val aspectRatio: Float
        get() = if (width > 0 && height > 0) {
            (width.toFloat() / height.toFloat()).coerceIn(0.45f, 2.2f)
        } else {
            0.66f
        }

    val isPortraitWallpaperReady: Boolean
        get() = height > width

    val resolutionLabel: String
        get() = "${width} × ${height}"
}

data class PhotoUrls(
    val raw: String,
    val full: String,
    val regular: String,
    val small: String,
    val thumb: String,
)

data class PhotoUser(
    val id: String,
    val username: String,
    val name: String,
    val profileImageUrl: String?,
)
