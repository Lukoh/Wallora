package com.goforer.wallora.feature.popularphotos.navigation

import androidx.compose.material3.adaptive.ExperimentalMaterial3AdaptiveApi
import androidx.compose.material3.adaptive.navigation3.ListDetailSceneStrategy
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import com.goforer.wallora.feature.common.detail.WalloraDetailPlaceholder
import com.goforer.wallora.feature.common.navigation.PopularRoute
import com.goforer.wallora.feature.popularphotos.PopularPhotosRouteScreen

@OptIn(ExperimentalMaterial3AdaptiveApi::class)
fun EntryProviderScope<NavKey>.popularPhotosEntry(
    onPhotoClick: (String) -> Unit,
    onOpenNotificationsClick: () -> Unit,
    onAuthChipClick: () -> Unit,
) {
    entry<PopularRoute>(
        metadata = ListDetailSceneStrategy.listPane(
            detailPlaceholder = {
                WalloraDetailPlaceholder(
                    title = "인기 피드에서 배경화면을 선택하세요",
                    description = "추천 순서 및 인기 순위 목록에서 마음에 드는 사진을 탭하면, 오른쪽 패널에서 화질별 저장 및 휴대폰 배경화면 즉시 적용을 진행할 수 있습니다.",
                )
            },
        ),
    ) {
        PopularPhotosRouteScreen(
            onPhotoClick = onPhotoClick,
            onOpenNotificationsClick = onOpenNotificationsClick,
            onAuthChipClick = onAuthChipClick,
        )
    }
}
