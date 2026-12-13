package com.goforer.wallora.core.model

enum class WallpaperQuality(val title: String, val subtitle: String) {
    DEVICE_PORTRAIT_FIT(
        title = "휴대폰 화면 맞춤 (추천)",
        subtitle = "현재 기기 해상도에 맞춰 여백 없이 선명하게 크롭"
    ),
    ORIGINAL_UHD(
        title = "원본 비율 · 최대 해상도",
        subtitle = "원본 크기로 저장합니다. 4K 지원은 이미지별로 다릅니다."
    )
}

enum class WallpaperTarget(val label: String) {
    HOME_SCREEN("홈 화면"),
    LOCK_SCREEN("잠금 화면"),
    BOTH("홈 + 잠금 화면 모두")
}

enum class AutoWallpaperInterval(val hours: Long, val label: String) {
    OFF(0L, "사용 안 함"),
    HOURS_1(1L, "1시간마다"),
    HOURS_6(6L, "6시간마다"),
    HOURS_12(12L, "12시간마다"),
    HOURS_24(24L, "하루(24시간)마다");

    companion object {
        fun fromHours(hours: Long): AutoWallpaperInterval =
            entries.firstOrNull { it.hours == hours } ?: OFF
    }
}

enum class AutoWallpaperSource(val title: String, val description: String) {
    BOOKMARKS_FIRST(
        title = "내 보관함(즐겨찾기) 우선",
        description = "보관함에 저장된 배경화면을 순환 적용합니다 (비어있으면 인기 피드 사용)"
    ),
    POPULAR_FEED(
        title = "인기 배경화면 피드",
        description = "현재 피드의 배경화면 중 새로운 사진을 자동으로 적용합니다"
    )
}

enum class ThemeMode(val label: String) {
    SYSTEM("시스템 기본값"),
    LIGHT("라이트 모드"),
    DARK("다크 모드")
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
    DOWNLOAD("다운로드"),
    MANUAL_APPLY("직접 적용"),
    AUTO_WALLPAPER("자동 변경")
}

data class WallpaperHistoryLog(
    val id: Long = 0L,
    val photoId: String,
    val photoThumbUrl: String,
    val photographerName: String,
    val actionType: WallpaperActionType,
    val detailMessage: String,
    val actorAccountLabel: String = "게스트",
    val createdAtMillis: Long,
)
