package com.goforer.wallora.ui

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmarks
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Whatshot
import androidx.compose.material.icons.outlined.Bookmarks
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Whatshot
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.adaptive.ExperimentalMaterial3AdaptiveApi
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfo
import androidx.compose.material3.adaptive.layout.calculatePaneScaffoldDirective
import androidx.compose.material3.adaptive.navigation3.rememberListDetailSceneStrategy
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.scene.DialogSceneStrategy
import androidx.navigation3.ui.NavDisplay
import com.goforer.wallora.feature.auth.navigation.authEntry
import com.goforer.wallora.feature.bookmarks.navigation.bookmarksEntry
import com.goforer.wallora.feature.common.detail.photoDetailEntry
import com.goforer.wallora.feature.common.detail.photoInfoDialogEntry
import com.goforer.wallora.feature.common.navigation.AuthRoute
import com.goforer.wallora.feature.common.navigation.BookmarksRoute
import com.goforer.wallora.feature.common.navigation.GalleryRoute
import com.goforer.wallora.feature.common.navigation.LocalResultEventBus
import com.goforer.wallora.feature.common.navigation.NotificationsRoute
import com.goforer.wallora.feature.common.navigation.PhotoDetailRoute
import com.goforer.wallora.feature.common.navigation.PhotoInfoDialogRoute
import com.goforer.wallora.feature.common.navigation.PopularRoute
import com.goforer.wallora.feature.common.navigation.ResultEventBus
import com.goforer.wallora.feature.common.navigation.SettingsRoute
import com.goforer.wallora.feature.common.navigation.TOP_LEVEL_ROUTES
import com.goforer.wallora.feature.common.navigation.rememberNavigationState
import com.goforer.wallora.feature.common.navigation.rememberNavigator
import com.goforer.wallora.feature.common.navigation.toEntries
import com.goforer.wallora.feature.gallery.navigation.galleryEntry
import com.goforer.wallora.feature.notification.navigation.notificationEntry
import com.goforer.wallora.feature.popularphotos.navigation.popularPhotosEntry
import com.goforer.wallora.feature.setting.navigation.settingEntry

private data class TopLevelTab(
    val key: NavKey,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
)

private val TOP_LEVEL_TABS = listOf(
    TopLevelTab(
        key = GalleryRoute,
        label = "Gallery",
        selectedIcon = Icons.Filled.PhotoLibrary,
        unselectedIcon = Icons.Outlined.PhotoLibrary,
    ),
    TopLevelTab(
        key = PopularRoute,
        label = "Popular",
        selectedIcon = Icons.Filled.Whatshot,
        unselectedIcon = Icons.Outlined.Whatshot,
    ),
    TopLevelTab(
        key = BookmarksRoute,
        label = "Archive",
        selectedIcon = Icons.Filled.Bookmarks,
        unselectedIcon = Icons.Outlined.Bookmarks,
    ),
    TopLevelTab(
        key = SettingsRoute,
        label = "Setting",
        selectedIcon = Icons.Filled.Settings,
        unselectedIcon = Icons.Outlined.Settings,
    ),
)

@OptIn(ExperimentalMaterial3AdaptiveApi::class)
@Composable
fun WalloraMainScreen() {
    val navigationState = rememberNavigationState(
        startKey = GalleryRoute,
        topLevelKeys = TOP_LEVEL_ROUTES,
    )
    val navigator = rememberNavigator(navigationState)
    val resultEventBus = remember { ResultEventBus() }

    val windowAdaptiveInfo = currentWindowAdaptiveInfo()
    val paneDirective = calculatePaneScaffoldDirective(windowAdaptiveInfo)
    val isTwoPaneCapable = paneDirective.maxHorizontalPartitions > 1

    val dialogSceneStrategy = remember { DialogSceneStrategy<NavKey>() }
    val listDetailSceneStrategy = rememberListDetailSceneStrategy<NavKey>()
    val sceneStrategy = remember(dialogSceneStrategy, listDetailSceneStrategy) {
        dialogSceneStrategy then listDetailSceneStrategy
    }

    val isSinglePanePhotoDetail =
        navigationState.activeContentKey is PhotoDetailRoute &&
            (!isTwoPaneCapable || !navigationState.isPairedWithListPane)

    val hideNavigationChrome =
        navigationState.isOverlayFullScreenRoute || isSinglePanePhotoDetail

    val entryProvider: (NavKey) -> NavEntry<NavKey> = remember(navigator) {
        entryProvider {
            galleryEntry(
                onPhotoClick = { photoId ->
                    navigator.navigate(PhotoDetailRoute(photoId))
                },
                onOpenNotificationsClick = {
                    navigator.navigate(NotificationsRoute)
                },
                onAuthChipClick = {
                    navigator.navigate(AuthRoute(initialTab = "SIGN_IN"))
                },
            )

            popularPhotosEntry(
                onPhotoClick = { photoId ->
                    navigator.navigate(PhotoDetailRoute(photoId))
                },
                onOpenNotificationsClick = {
                    navigator.navigate(NotificationsRoute)
                },
                onAuthChipClick = {
                    navigator.navigate(AuthRoute(initialTab = "SIGN_IN"))
                },
            )

            bookmarksEntry(
                onPhotoClick = { photoId ->
                    navigator.navigate(PhotoDetailRoute(photoId))
                },
                onNavigateToAutoWallpaperSettings = {
                    navigator.navigate(SettingsRoute)
                },
            )

            settingEntry(
                onOpenNotificationsClick = {
                    navigator.navigate(NotificationsRoute)
                },
                onNavigateToAuth = { initialTab ->
                    navigator.navigate(AuthRoute(initialTab = initialTab))
                },
            )

            authEntry(
                currentKeyProvider = { navigationState.currentKey },
                onNavigateBack = { navigator.goBack() },
            )

            notificationEntry(
                onBackClick = { navigator.goBack() },
                onPhotoClick = { photoId ->
                    navigator.navigate(PhotoDetailRoute(photoId))
                },
            )

            photoDetailEntry(
                onBackClick = { navigator.goBack() },
                onOpenPhotoInfoClick = { photoId ->
                    navigator.navigate(PhotoInfoDialogRoute(photoId))
                },
                onNavigateToAuth = { initialTab, resultKey ->
                    navigator.navigate(
                        AuthRoute(
                            initialTab = initialTab,
                            resultKey = resultKey,
                        )
                    )
                },
            )

            photoInfoDialogEntry(
                onDismiss = { navigator.goBack() },
            )
        }
    }

    CompositionLocalProvider(LocalResultEventBus provides resultEventBus) {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            bottomBar = {
                if (!hideNavigationChrome && !isTwoPaneCapable) {
                    NavigationBar {
                        TOP_LEVEL_TABS.forEach { tab ->
                            val isSelected = navigationState.currentTopLevelKey == tab.key
                            NavigationBarItem(
                                selected = isSelected,
                                onClick = { navigator.navigate(tab.key) },
                                icon = {
                                    Icon(
                                        imageVector = if (isSelected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label,
                                    )
                                },
                                label = { Text(tab.label) },
                            )
                        }
                    }
                }
            },
        ) { innerPadding ->
            val entries = navigationState.toEntries(entryProvider = entryProvider)

            if (!hideNavigationChrome && isTwoPaneCapable) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                ) {
                    NavigationRail(modifier = Modifier.fillMaxHeight()) {
                        Spacer(Modifier.weight(1f))
                        TOP_LEVEL_TABS.forEach { tab ->
                            val isSelected = navigationState.currentTopLevelKey == tab.key
                            NavigationRailItem(
                                selected = isSelected,
                                onClick = { navigator.navigate(tab.key) },
                                icon = {
                                    Icon(
                                        imageVector = if (isSelected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label,
                                    )
                                },
                                label = { Text(tab.label) },
                            )
                        }
                        Spacer(Modifier.weight(1f))
                    }

                    NavDisplay(
                        entries = entries,
                        sceneStrategy = sceneStrategy,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                        onBack = { navigator.goBack() },
                    )
                }
            } else {
                NavDisplay(
                    entries = entries,
                    sceneStrategy = sceneStrategy,
                    modifier = if (isSinglePanePhotoDetail) {
                        Modifier.fillMaxSize()
                    } else {
                        Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    },
                    onBack = { navigator.goBack() },
                )
            }
        }
    }
}
