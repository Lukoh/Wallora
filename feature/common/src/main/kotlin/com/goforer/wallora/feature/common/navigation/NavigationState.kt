package com.goforer.wallora.feature.common.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.runtime.toMutableStateList
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.rememberDecoratedNavEntries
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator

@Composable
fun rememberNavigationState(
    startKey: NavKey = GalleryRoute,
    topLevelKeys: Set<NavKey> = TOP_LEVEL_ROUTES,
): NavigationState {
    val topLevelStack = rememberNavBackStack(startKey)
    val subStacks = topLevelKeys.associateWith { key ->
        rememberNavBackStack(key)
    }

    return remember(startKey, topLevelKeys, topLevelStack, subStacks) {
        NavigationState(
            startKey = startKey,
            topLevelStack = topLevelStack,
            subStacks = subStacks,
        )
    }
}

@Stable
class NavigationState(
    val startKey: NavKey,
    val topLevelStack: NavBackStack<NavKey>,
    val subStacks: Map<NavKey, NavBackStack<NavKey>>,
) {
    val currentTopLevelKey: NavKey by derivedStateOf {
        topLevelStack.lastOrNull() ?: startKey
    }

    val topLevelKeys: Set<NavKey>
        get() = subStacks.keys

    val currentSubStack: NavBackStack<NavKey>
        get() = subStacks[currentTopLevelKey]
            ?: error("Sub stack for $currentTopLevelKey does not exist")

    val currentKey: NavKey by derivedStateOf {
        currentSubStack.lastOrNull() ?: currentTopLevelKey
    }

    val activeContentKey: NavKey by derivedStateOf {
        currentSubStack.lastOrNull { it !is PhotoInfoDialogRoute } ?: currentTopLevelKey
    }

    val isOverlayFullScreenRoute: Boolean by derivedStateOf {
        activeContentKey is NotificationsRoute || activeContentKey is AuthRoute
    }

    val isPairedWithListPane: Boolean by derivedStateOf {
        val nonDialogKeys = currentSubStack.filterNot { it is PhotoInfoDialogRoute }
        nonDialogKeys.size >= 2 &&
            nonDialogKeys.last() is PhotoDetailRoute &&
            nonDialogKeys[nonDialogKeys.lastIndex - 1] in LIST_DETAIL_ROOT_ROUTES
    }
}

@Composable
fun NavigationState.toEntries(
    entryProvider: (NavKey) -> NavEntry<NavKey>,
): SnapshotStateList<NavEntry<NavKey>> {
    val decoratedEntries = subStacks.mapValues { (_, stack) ->
        rememberDecoratedNavEntries(
            backStack = stack,
            entryDecorators = listOf(
                rememberSaveableStateHolderNavEntryDecorator(),
                rememberViewModelStoreNavEntryDecorator(),
            ),
            entryProvider = entryProvider,
        )
    }

    return topLevelStack
        .flatMap { decoratedEntries[it] ?: emptyList() }
        .toMutableStateList()
}
