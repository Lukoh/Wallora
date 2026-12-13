package com.goforer.wallora.ui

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
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.goforer.wallora.feature.auth.AuthRouteScreen
import com.goforer.wallora.feature.bookmarks.BookmarksRouteScreen
import com.goforer.wallora.feature.common.detail.PhotoDetailRouteScreen
import com.goforer.wallora.feature.common.navigation.AuthRoute
import com.goforer.wallora.feature.common.navigation.BookmarksRoute
import com.goforer.wallora.feature.common.navigation.GalleryRoute
import com.goforer.wallora.feature.common.navigation.NotificationsRoute
import com.goforer.wallora.feature.common.navigation.PhotoDetailRoute
import com.goforer.wallora.feature.common.navigation.PopularRoute
import com.goforer.wallora.feature.common.navigation.SettingsRoute
import com.goforer.wallora.feature.gallery.GalleryRouteScreen
import com.goforer.wallora.feature.notification.NotificationRouteScreen
import com.goforer.wallora.feature.popularphotos.PopularPhotosRouteScreen
import com.goforer.wallora.feature.setting.SettingRouteScreen
import kotlin.reflect.KClass

private data class TopLevelTab(
    val route: Any,
    val routeClass: KClass<*>,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
)

@Composable
fun WalloraMainScreen() {
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination

    val topLevelTabs = listOf(
        TopLevelTab(
            route = GalleryRoute,
            routeClass = GalleryRoute::class,
            label = "Gallery",
            selectedIcon = Icons.Filled.PhotoLibrary,
            unselectedIcon = Icons.Outlined.PhotoLibrary,
        ),
        TopLevelTab(
            route = PopularRoute,
            routeClass = PopularRoute::class,
            label = "Popular",
            selectedIcon = Icons.Filled.Whatshot,
            unselectedIcon = Icons.Outlined.Whatshot,
        ),
        TopLevelTab(
            route = BookmarksRoute,
            routeClass = BookmarksRoute::class,
            label = "보관함",
            selectedIcon = Icons.Filled.Bookmarks,
            unselectedIcon = Icons.Outlined.Bookmarks,
        ),
        TopLevelTab(
            route = SettingsRoute,
            routeClass = SettingsRoute::class,
            label = "설정",
            selectedIcon = Icons.Filled.Settings,
            unselectedIcon = Icons.Outlined.Settings,
        ),
    )

    val isFullScreenRoute =
        currentDestination?.hasRoute<PhotoDetailRoute>() == true ||
            currentDestination?.hasRoute<NotificationsRoute>() == true ||
            currentDestination?.hasRoute<AuthRoute>() == true

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        bottomBar = {
            if (!isFullScreenRoute) {
                NavigationBar {
                    topLevelTabs.forEach { tab ->
                        val isSelected = currentDestination?.hasRoute(tab.routeClass) == true
                        NavigationBarItem(
                            selected = isSelected,
                            onClick = {
                                navController.navigate(tab.route) {
                                    popUpTo(navController.graph.findStartDestination().id) {
                                        saveState = true
                                    }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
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
        }
    ) { innerPadding ->
        val isEdgeToEdgeDetail = currentDestination?.hasRoute<PhotoDetailRoute>() == true

        NavHost(
            navController = navController,
            startDestination = GalleryRoute,
            modifier = if (isEdgeToEdgeDetail) {
                Modifier.fillMaxSize()
            } else {
                Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            },
        ) {
            composable<GalleryRoute> {
                GalleryRouteScreen(
                    onPhotoClick = { photoId ->
                        navController.navigate(PhotoDetailRoute(photoId))
                    },
                    onOpenNotificationsClick = {
                        navController.navigate(NotificationsRoute)
                    },
                    onAuthChipClick = {
                        navController.navigate(AuthRoute(initialTab = "SIGN_IN"))
                    }
                )
            }

            composable<PopularRoute> {
                PopularPhotosRouteScreen(
                    onPhotoClick = { photoId ->
                        navController.navigate(PhotoDetailRoute(photoId))
                    },
                    onOpenNotificationsClick = {
                        navController.navigate(NotificationsRoute)
                    },
                    onAuthChipClick = {
                        navController.navigate(AuthRoute(initialTab = "SIGN_IN"))
                    }
                )
            }

            composable<BookmarksRoute> {
                BookmarksRouteScreen(
                    onPhotoClick = { photoId ->
                        navController.navigate(PhotoDetailRoute(photoId))
                    },
                    onNavigateToAutoWallpaperSettings = {
                        navController.navigate(SettingsRoute) {
                            popUpTo(navController.graph.findStartDestination().id) {
                                saveState = true
                            }
                            launchSingleTop = true
                            restoreState = true
                        }
                    }
                )
            }

            composable<SettingsRoute> {
                SettingRouteScreen(
                    onOpenNotificationsClick = {
                        navController.navigate(NotificationsRoute)
                    },
                    onNavigateToAuth = { initialTab ->
                        navController.navigate(AuthRoute(initialTab = initialTab))
                    }
                )
            }

            composable<AuthRoute> { backStackEntry ->
                val authRoute = backStackEntry.toRoute<AuthRoute>()
                AuthRouteScreen(
                    initialTab = authRoute.initialTab,
                    onBackClick = {
                        navController.previousBackStackEntry?.savedStateHandle?.set("authReturn", "cancel")
                        navController.popBackStack()
                    },
                    onAuthSuccess = {
                        if (navController.currentBackStackEntry == backStackEntry) {
                            navController.previousBackStackEntry?.savedStateHandle?.set("authReturn", "success")
                            navController.popBackStack()
                        }
                    },
                )
            }

            composable<NotificationsRoute> {
                NotificationRouteScreen(
                    onBackClick = { navController.popBackStack() },
                    onPhotoClick = { photoId ->
                        navController.navigate(PhotoDetailRoute(photoId))
                    }
                )
            }

            composable<PhotoDetailRoute> { entry ->
                val detail: com.goforer.wallora.feature.common.detail.PhotoDetailViewModel =
                    androidx.hilt.navigation.compose.hiltViewModel()
                val result by entry.savedStateHandle.getStateFlow("authReturn", "").collectAsStateWithLifecycle()
                LaunchedEffect(result) {
                    if (result.isNotEmpty()) {
                        detail.onAuthReturn(result == "success")
                        entry.savedStateHandle["authReturn"] = ""
                    }
                }
                PhotoDetailRouteScreen(
                    viewModel = detail,
                    onBackClick = { navController.popBackStack() },
                    onNavigateToAuth = { initialTab ->
                        navController.navigate(AuthRoute(initialTab = initialTab))
                    }
                )
            }
        }
    }
}
