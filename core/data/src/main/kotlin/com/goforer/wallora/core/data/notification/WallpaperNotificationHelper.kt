package com.goforer.wallora.core.data.notification

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class WallpaperNotificationHelper @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    fun ensureChannelCreated() {
        val channel = NotificationChannel(
            CHANNEL_ID,
            "Wallora Wallpaper Updates",
            NotificationManager.IMPORTANCE_DEFAULT,
        ).apply {
            description = "Provides notifications for automatic wallpaper updates and download status."
        }
        val manager = context.getSystemService(NotificationManager::class.java)
        manager?.createNotificationChannel(channel)
    }

    fun showAutoWallpaperChangedNotification(
        photographerName: String,
        targetLabel: String,
    ) {
        ensureChannelCreated()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return
        }

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_menu_gallery)
            .setContentTitle("Wallora Auto Wallpaper Updated")
            .setContentText("Photo by ${photographerName} was applied to ${targetLabel}.")
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .build()

        NotificationManagerCompat.from(context)
            .notify(AUTO_WALLPAPER_NOTIFICATION_ID, notification)
    }

    companion object {
        const val CHANNEL_ID = "wallora_wallpaper_events"
        private const val AUTO_WALLPAPER_NOTIFICATION_ID = 2026
    }
}
