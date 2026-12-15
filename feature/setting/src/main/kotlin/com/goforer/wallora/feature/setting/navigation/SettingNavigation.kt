package com.goforer.wallora.feature.setting.navigation

import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import com.goforer.wallora.feature.common.navigation.SettingsRoute
import com.goforer.wallora.feature.setting.SettingRouteScreen

fun EntryProviderScope<NavKey>.settingEntry(
    onOpenNotificationsClick: () -> Unit,
    onNavigateToAuth: (initialTab: String) -> Unit,
) {
    entry<SettingsRoute> {
        SettingRouteScreen(
            onOpenNotificationsClick = onOpenNotificationsClick,
            onNavigateToAuth = onNavigateToAuth,
        )
    }
}
