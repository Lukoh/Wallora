package com.goforer.wallora.feature.gallery.navigation

import androidx.compose.material3.adaptive.ExperimentalMaterial3AdaptiveApi
import androidx.compose.material3.adaptive.navigation3.ListDetailSceneStrategy
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import com.goforer.wallora.feature.common.detail.WalloraDetailPlaceholder
import com.goforer.wallora.feature.common.navigation.GalleryRoute
import com.goforer.wallora.feature.gallery.GalleryRouteScreen

@OptIn(ExperimentalMaterial3AdaptiveApi::class)
fun EntryProviderScope<NavKey>.galleryEntry(
    onPhotoClick: (String) -> Unit,
    onOpenNotificationsClick: () -> Unit,
    onAuthChipClick: () -> Unit,
) {
    entry<GalleryRoute>(
        metadata = ListDetailSceneStrategy.listPane(
            detailPlaceholder = {
                WalloraDetailPlaceholder(
                    title = "Select a wallpaper from the gallery",
                    description = "Search or filter wallpapers by portrait ratio, then tap a photo to check 4K preview and lock screen clock overlay in the right panel.",
                )
            },
        ),
    ) {
        GalleryRouteScreen(
            onPhotoClick = onPhotoClick,
            onOpenNotificationsClick = onOpenNotificationsClick,
            onAuthChipClick = onAuthChipClick,
        )
    }
}
