package com.goforer.wallora.feature.bookmarks.navigation

import androidx.compose.material3.adaptive.ExperimentalMaterial3AdaptiveApi
import androidx.compose.material3.adaptive.navigation3.ListDetailSceneStrategy
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import com.goforer.wallora.feature.bookmarks.BookmarksRouteScreen
import com.goforer.wallora.feature.common.detail.WalloraDetailPlaceholder
import com.goforer.wallora.feature.common.navigation.BookmarksRoute

@OptIn(ExperimentalMaterial3AdaptiveApi::class)
fun EntryProviderScope<NavKey>.bookmarksEntry(
    onPhotoClick: (String) -> Unit,
    onNavigateToAutoWallpaperSettings: () -> Unit,
) {
    entry<BookmarksRoute>(
        metadata = ListDetailSceneStrategy.listPane(
            detailPlaceholder = {
                WalloraDetailPlaceholder(
                    title = "보관함 배경화면을 선택하세요",
                    description = "저장해 둔 컬렉션 사진을 탭하면 오른쪽 상세 화면에서 잠금화면 미리보기와 홈·잠금화면 즉시 적용을 실행할 수 있습니다.",
                )
            },
        ),
    ) {
        BookmarksRouteScreen(
            onPhotoClick = onPhotoClick,
            onNavigateToAutoWallpaperSettings = onNavigateToAutoWallpaperSettings,
        )
    }
}
