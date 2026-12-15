package com.goforer.wallora.feature.gallery.navigation

import androidx.compose.material3.adaptive.ExperimentalMaterial3AdaptiveApi
import androidx.compose.material3.adaptive.navigation3.ListDetailSceneStrategy
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import com.goforer.wallora.feature.common.detail.WalloraDetailPlaceholder
import com.goforer.wallora.feature.common.navigation.GalleryRoute
import com.goforer.wallora.feature.gallery.GalleryRouteScreen

@OptIn(ExperimentalMaterial3AdaptiveApi::class)
fun EntryProviderScope<NavKey>.galleryEntry(
    onPhotoClick: (String) -> Unit,
    onOpenNotificationsClick: () -> Unit,
    onAuthChipClick: () -> Unit,
) {
    entry<GalleryRoute>(
        metadata = ListDetailSceneStrategy.listPane(
            detailPlaceholder = {
                WalloraDetailPlaceholder(
                    title = "갤러리에서 배경화면을 선택하세요",
                    description = "검색어 또는 세로 비율 필터로 원하는 배경화면을 찾은 뒤 사진을 탭하면, 오른쪽 패널에서 4K 미리보기와 잠금화면 시계 오버레이를 바로 확인할 수 있습니다.",
                )
            },
        ),
    ) {
        GalleryRouteScreen(
            onPhotoClick = onPhotoClick,
            onOpenNotificationsClick = onOpenNotificationsClick,
            onAuthChipClick = onAuthChipClick,
        )
    }
}
