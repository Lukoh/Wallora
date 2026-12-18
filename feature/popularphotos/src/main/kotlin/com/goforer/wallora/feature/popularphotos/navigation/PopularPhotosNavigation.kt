package com.goforer.wallora.feature.popularphotos.navigation

import androidx.compose.material3.adaptive.ExperimentalMaterial3AdaptiveApi
import androidx.compose.material3.adaptive.navigation3.ListDetailSceneStrategy
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import com.goforer.wallora.feature.common.detail.WalloraDetailPlaceholder
import com.goforer.wallora.feature.common.navigation.PopularRoute
import com.goforer.wallora.feature.popularphotos.PopularPhotosRouteScreen

@OptIn(ExperimentalMaterial3AdaptiveApi::class)
fun EntryProviderScope<NavKey>.popularPhotosEntry(
    onPhotoClick: (String) -> Unit,
    onOpenNotificationsClick: () -> Unit,
    onAuthChipClick: () -> Unit,
) {
    entry<PopularRoute>(
        metadata = ListDetailSceneStrategy.listPane(
            detailPlaceholder = {
                WalloraDetailPlaceholder(
                    title = "Select a wallpaper from the popular feed",
                    description = "Tap any photo from recommended or popular rankings to download by quality and set as phone wallpaper in the right panel.",
                )
            },
        ),
    ) {
        PopularPhotosRouteScreen(
            onPhotoClick = onPhotoClick,
            onOpenNotificationsClick = onOpenNotificationsClick,
            onAuthChipClick = onAuthChipClick,
        )
    }
}
