package com.goforer.wallora.feature.notification.navigation

import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import com.goforer.wallora.feature.common.navigation.NotificationsRoute
import com.goforer.wallora.feature.notification.NotificationRouteScreen

fun EntryProviderScope<NavKey>.notificationEntry(
    onBackClick: () -> Unit,
    onPhotoClick: (String) -> Unit,
) {
    entry<NotificationsRoute> {
        NotificationRouteScreen(
            onBackClick = onBackClick,
            onPhotoClick = onPhotoClick,
        )
    }
}
