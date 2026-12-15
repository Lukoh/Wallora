package com.goforer.wallora.feature.common.detail

import androidx.compose.material3.adaptive.ExperimentalMaterial3AdaptiveApi
import androidx.compose.material3.adaptive.navigation3.ListDetailSceneStrategy
import androidx.compose.ui.window.DialogProperties
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.scene.DialogSceneStrategy
import com.goforer.wallora.feature.common.navigation.AuthNavigationResult
import com.goforer.wallora.feature.common.navigation.PhotoDetailRoute
import com.goforer.wallora.feature.common.navigation.PhotoInfoDialogRoute
import com.goforer.wallora.feature.common.navigation.ResultEffect

@OptIn(ExperimentalMaterial3AdaptiveApi::class)
fun EntryProviderScope<NavKey>.photoDetailEntry(
    onBackClick: () -> Unit,
    onOpenPhotoInfoClick: (photoId: String) -> Unit,
    onNavigateToAuth: (initialTab: String, resultKey: String) -> Unit,
) {
    entry<PhotoDetailRoute>(
        metadata = ListDetailSceneStrategy.detailPane(),
    ) { key ->
        val detailViewModel = hiltViewModel<PhotoDetailViewModel, PhotoDetailViewModel.Factory>(
            key = key.photoId,
            creationCallback = { factory -> factory.create(key) },
        )
        val authResultKey = AuthNavigationResult.resultKeyForPhoto(key.photoId)

        ResultEffect<AuthNavigationResult>(resultKey = authResultKey) { authResult ->
            detailViewModel.onAuthReturn(authResult.isAuthenticated)
        }

        PhotoDetailRouteScreen(
            onBackClick = onBackClick,
            onOpenPhotoInfoClick = onOpenPhotoInfoClick,
            onNavigateToAuth = { initialTab ->
                onNavigateToAuth(initialTab, authResultKey)
            },
            viewModel = detailViewModel,
        )
    }
}

fun EntryProviderScope<NavKey>.photoInfoDialogEntry(
    onDismiss: () -> Unit,
) {
    entry<PhotoInfoDialogRoute>(
        metadata = DialogSceneStrategy.dialog(
            DialogProperties(usePlatformDefaultWidth = false),
        ),
    ) { key ->
        val dialogViewModel = hiltViewModel<PhotoInfoDialogViewModel, PhotoInfoDialogViewModel.Factory>(
            key = "info:${key.photoId}",
            creationCallback = { factory -> factory.create(key) },
        )
        PhotoInfoDialogContent(
            viewModel = dialogViewModel,
            onDismiss = onDismiss,
        )
    }
}
