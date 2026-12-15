package com.goforer.wallora.feature.common.navigation

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

@Serializable
data object GalleryRoute : NavKey

@Serializable
data object PopularRoute : NavKey

@Serializable
data object BookmarksRoute : NavKey

@Serializable
data object SettingsRoute : NavKey

@Serializable
data object NotificationsRoute : NavKey

@Serializable
data class AuthRoute(
    val initialTab: String = "SIGN_IN",
    val resultKey: String? = null,
) : NavKey

@Serializable
data class PhotoDetailRoute(
    val photoId: String,
) : NavKey

@Serializable
data class PhotoInfoDialogRoute(
    val photoId: String,
) : NavKey

@Serializable
data class AuthNavigationResult(
    val isAuthenticated: Boolean,
) {
    companion object {
        fun resultKeyForPhoto(photoId: String): String = "wallora_auth_return:$photoId"
    }
}

val TOP_LEVEL_ROUTES: Set<NavKey> = setOf(
    GalleryRoute,
    PopularRoute,
    BookmarksRoute,
    SettingsRoute,
)

val LIST_DETAIL_ROOT_ROUTES: Set<NavKey> = setOf(
    GalleryRoute,
    PopularRoute,
    BookmarksRoute,
)
