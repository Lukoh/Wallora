package com.goforer.wallora.feature.common.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.remember
import androidx.navigation3.runtime.NavKey

@Stable
class Navigator(
    val state: NavigationState,
) {
    fun navigate(key: NavKey) {
        when (key) {
            state.currentTopLevelKey -> clearSubStack()
            in state.topLevelKeys -> goToTopLevel(key)
            is PhotoDetailRoute -> navigateToPhotoDetail(key)
            else -> goToKey(key)
        }
    }

    fun goBack(): Boolean {
        return when {
            state.currentSubStack.size > 1 -> {
                state.currentSubStack.removeAt(state.currentSubStack.lastIndex)
                true
            }
            state.topLevelStack.size > 1 -> {
                state.topLevelStack.removeAt(state.topLevelStack.lastIndex)
                true
            }
            else -> false
        }
    }

    private fun navigateToPhotoDetail(key: PhotoDetailRoute) {
        state.currentSubStack.apply {
            if (lastOrNull() is PhotoInfoDialogRoute) {
                removeAt(lastIndex)
            }
            when (lastOrNull()) {
                key -> Unit
                is PhotoDetailRoute -> {
                    removeAt(lastIndex)
                    add(key)
                }
                else -> add(key)
            }
        }
    }

    private fun goToKey(key: NavKey) {
        state.currentSubStack.apply {
            if (lastOrNull() != key) {
                add(key)
            }
        }
    }

    private fun goToTopLevel(key: NavKey) {
        state.topLevelStack.apply {
            if (key == state.startKey) {
                clear()
            } else {
                remove(key)
            }
            add(key)
        }
    }

    private fun clearSubStack() {
        state.currentSubStack.run {
            if (size > 1) {
                subList(1, size).clear()
            }
        }
    }
}

@Composable
fun rememberNavigator(state: NavigationState): Navigator =
    remember(state) { Navigator(state) }
