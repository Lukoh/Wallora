package com.goforer.wallora.core.model

enum class WallpaperQuality(val title: String, val subtitle: String) {
    DEVICE_PORTRAIT_FIT(
        title = "Fit Phone Screen (Recommended)",
        subtitle = "Crisply cropped to current device resolution without margins"
    ),
    ORIGINAL_UHD(
        title = "Original Aspect Ratio · Max Resolution",
        subtitle = "Saves in original size. 4K support varies by image."
    )
}

enum class WallpaperTarget(val label: String) {
    HOME_SCREEN("Home Screen"),
    LOCK_SCREEN("Lock Screen"),
    BOTH("Home + Lock Screen")
}

enum class AutoWallpaperInterval(val hours: Long, val label: String) {
    OFF(0L, "Off"),
    HOURS_1(1L, "Every hour"),
    HOURS_6(6L, "Every 6 hours"),
    HOURS_12(12L, "Every 12 hours"),
    HOURS_24(24L, "Every 24 hours");

    companion object {
        fun fromHours(hours: Long): AutoWallpaperInterval =
            entries.firstOrNull { it.hours == hours } ?: OFF
    }
}

enum class AutoWallpaperSource(val title: String, val description: String) {
    BOOKMARKS_FIRST(
        title = "My Archive (Bookmarks) First",
        description = "Rotates through wallpapers saved in your archive (uses popular feed if empty)"
    ),
    POPULAR_FEED(
        title = "Popular Wallpaper Feed",
        description = "Automatically applies new photos from the popular feed"
    )
}

enum class ThemeMode(val label: String) {
    SYSTEM("System Default"),
    LIGHT("Light Mode"),
    DARK("Dark Mode")
}

data class UserSettings(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val useDynamicColor: Boolean = true,
    val defaultQuality: WallpaperQuality = WallpaperQuality.DEVICE_PORTRAIT_FIT,
    val autoWallpaperInterval: AutoWallpaperInterval = AutoWallpaperInterval.OFF,
    val autoWallpaperSource: AutoWallpaperSource = AutoWallpaperSource.BOOKMARKS_FIRST,
    val autoWallpaperTarget: WallpaperTarget = WallpaperTarget.BOTH,
    val autoWallpaperWifiOnly: Boolean = true,
    val lastAutoWallpaperPhotoId: String? = null,
)

enum class WallpaperActionType(val badgeLabel: String) {
    DOWNLOAD("Download"),
    MANUAL_APPLY("Manual Apply"),
    AUTO_WALLPAPER("Auto Update")
}

data class WallpaperHistoryLog(
    val id: Long = 0L,
    val photoId: String,
    val photoThumbUrl: String,
    val photographerName: String,
    val actionType: WallpaperActionType,
    val detailMessage: String,
    val actorAccountLabel: String = "Guest",
    val createdAtMillis: Long,
)
