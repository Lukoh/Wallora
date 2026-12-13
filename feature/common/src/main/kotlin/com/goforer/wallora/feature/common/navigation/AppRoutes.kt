package com.goforer.wallora.feature.common.navigation

import kotlinx.serialization.Serializable

@Serializable
data object GalleryRoute

@Serializable
data object PopularRoute

@Serializable
data object BookmarksRoute

@Serializable
data object SettingsRoute

@Serializable
data object NotificationsRoute

@Serializable
data class AuthRoute(val initialTab: String = "SIGN_IN")

@Serializable
data class PhotoDetailRoute(val photoId: String)
