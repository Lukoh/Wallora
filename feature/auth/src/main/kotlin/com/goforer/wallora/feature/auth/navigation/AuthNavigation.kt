package com.goforer.wallora.feature.auth.navigation

import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import com.goforer.wallora.feature.auth.AuthRouteScreen
import com.goforer.wallora.feature.common.navigation.AuthNavigationResult
import com.goforer.wallora.feature.common.navigation.AuthRoute
import com.goforer.wallora.feature.common.navigation.LocalResultEventBus

fun EntryProviderScope<NavKey>.authEntry(
    currentKeyProvider: () -> NavKey,
    onNavigateBack: () -> Unit,
) {
    entry<AuthRoute> { key ->
        val resultBus = LocalResultEventBus.current
        AuthRouteScreen(
            initialTab = key.initialTab,
            onBackClick = {
                if (currentKeyProvider() == key) {
                    key.resultKey?.let { targetKey ->
                        resultBus.sendResult(
                            resultKey = targetKey,
                            result = AuthNavigationResult(isAuthenticated = false),
                        )
                    }
                    onNavigateBack()
                }
            },
            onAuthSuccess = {
                if (currentKeyProvider() == key) {
                    key.resultKey?.let { targetKey ->
                        resultBus.sendResult(
                            resultKey = targetKey,
                            result = AuthNavigationResult(isAuthenticated = true),
                        )
                    }
                    onNavigateBack()
                }
            },
        )
    }
}
