package com.goforer.wallora.feature.bookmarks.navigation

import androidx.compose.material3.adaptive.ExperimentalMaterial3AdaptiveApi
import androidx.compose.material3.adaptive.navigation3.ListDetailSceneStrategy
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import com.goforer.wallora.feature.bookmarks.BookmarksRouteScreen
import com.goforer.wallora.feature.common.detail.WalloraDetailPlaceholder
import com.goforer.wallora.feature.common.navigation.BookmarksRoute

@OptIn(ExperimentalMaterial3AdaptiveApi::class)
fun EntryProviderScope<NavKey>.bookmarksEntry(
    onPhotoClick: (String) -> Unit,
    onNavigateToAutoWallpaperSettings: () -> Unit,
) {
    entry<BookmarksRoute>(
        metadata = ListDetailSceneStrategy.listPane(
            detailPlaceholder = {
                WalloraDetailPlaceholder(
                    title = "Select a wallpaper from archive",
                    description = "Tap a saved collection photo to preview lock screen and set home/lock screen wallpaper in the right detail panel.",
                )
            },
        ),
    ) {
        BookmarksRouteScreen(
            onPhotoClick = onPhotoClick,
            onNavigateToAutoWallpaperSettings = onNavigateToAutoWallpaperSettings,
        )
    }
}
