package com.goforer.wallora.feature.popularphotos

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridItemSpan
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.NotificationsNone
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.paging.LoadState
import androidx.paging.compose.LazyPagingItems
import androidx.paging.compose.collectAsLazyPagingItems
import androidx.paging.compose.itemKey
import com.goforer.wallora.core.model.AuthSession
import com.goforer.wallora.core.model.Photo
import com.goforer.wallora.core.ui.component.PhotoStaggeredCard
import com.goforer.wallora.core.ui.component.TopBarAuthStatusChip

@Composable
fun PopularPhotosRouteScreen(
    onPhotoClick: (String) -> Unit,
    onOpenNotificationsClick: () -> Unit,
    onAuthChipClick: () -> Unit,
    viewModel: PopularPhotosViewModel = hiltViewModel(),
) {
    val popularPhotos = viewModel.popularPhotos.collectAsLazyPagingItems()
    val bookmarkedIds by viewModel.bookmarkedIds.collectAsStateWithLifecycle()
    val authSession by viewModel.authSession.collectAsStateWithLifecycle()

    PopularPhotosScreen(
        popularPhotos = popularPhotos,
        bookmarkedIds = bookmarkedIds,
        authSession = authSession,
        onToggleBookmark = viewModel::onToggleBookmark,
        onPhotoClick = onPhotoClick,
        onOpenNotificationsClick = onOpenNotificationsClick,
        onAuthChipClick = onAuthChipClick,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun PopularPhotosScreen(
    popularPhotos: LazyPagingItems<Photo>,
    bookmarkedIds: Set<String>,
    authSession: AuthSession,
    onToggleBookmark: (Photo) -> Unit,
    onPhotoClick: (String) -> Unit,
    onOpenNotificationsClick: () -> Unit,
    onAuthChipClick: () -> Unit,
) {
    val isRefreshing =
        popularPhotos.loadState.refresh is LoadState.Loading && popularPhotos.itemCount > 0

    Column(modifier = Modifier.fillMaxSize()) {
        TopAppBar(
            title = {
                Column {
                    Text(
                        text = "Popular",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = if (popularPhotos.itemSnapshotList.items.firstOrNull()?.user?.id == "studio") "Wallora Studio · 추천 순서" else "인기 배경화면",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            },
            actions = {
                TopBarAuthStatusChip(
                    authSession = authSession,
                    onClick = onAuthChipClick,
                )
                IconButton(onClick = onOpenNotificationsClick) {
                    Icon(
                        imageVector = Icons.Default.NotificationsNone,
                        contentDescription = "변경 이력",
                    )
                }
            }
        )

        PullToRefreshBox(
            isRefreshing = isRefreshing,
            onRefresh = { popularPhotos.refresh() },
            modifier = Modifier.fillMaxSize(),
        ) {
            when {
                popularPhotos.loadState.refresh is LoadState.Loading && popularPhotos.itemCount == 0 -> {
                    CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
                }
                popularPhotos.loadState.refresh is LoadState.Error && popularPhotos.itemCount == 0 -> {
                    val error = (popularPhotos.loadState.refresh as LoadState.Error).error
                    Column(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text(
                            text = "인기 사진 목록을 불러올 수 없습니다.\n${error.localizedMessage ?: ""}",
                            style = MaterialTheme.typography.bodyMedium,
                        )
                        Button(onClick = { popularPhotos.retry() }) {
                            Text("다시 시도")
                        }
                    }
                }
                else -> {
                    LazyVerticalStaggeredGrid(
                        columns = StaggeredGridCells.Adaptive(minSize = 160.dp),
                        contentPadding = PaddingValues(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalItemSpacing = 10.dp,
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        items(
                            count = popularPhotos.itemCount,
                            key = popularPhotos.itemKey { it.id },
                        ) { index ->
                            popularPhotos[index]?.let { photo ->
                                PhotoStaggeredCard(
                                    photo = photo,
                                    isBookmarked = photo.id in bookmarkedIds,
                                    onBookmarkToggle = { onToggleBookmark(photo) },
                                    rankBadge = index + 1,
                                    onClick = { onPhotoClick(photo.id) },
                                )
                            }
                        }

                        if (popularPhotos.loadState.append is LoadState.Error || popularPhotos.loadState.refresh is LoadState.Error) {
                            item(span = StaggeredGridItemSpan.FullLine) {
                                androidx.compose.material3.TextButton(onClick = { popularPhotos.retry() }) {
                                    Text("저장된 목록입니다 · 다시 연결")
                                }
                            }
                        }
                        if (popularPhotos.loadState.append is LoadState.Loading) {
                            item(span = StaggeredGridItemSpan.FullLine) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(16.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    CircularProgressIndicator()
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
