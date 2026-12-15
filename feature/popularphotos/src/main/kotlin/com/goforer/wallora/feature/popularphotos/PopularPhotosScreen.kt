package com.goforer.wallora.feature.popularphotos

import android.graphics.Color as AndroidColor
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridItemSpan
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.NotificationsNone
import androidx.compose.material.icons.filled.Whatshot
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.paging.LoadState
import androidx.paging.compose.LazyPagingItems
import androidx.paging.compose.collectAsLazyPagingItems
import androidx.paging.compose.itemKey
import coil3.compose.AsyncImage
import coil3.compose.LocalPlatformContext
import coil3.request.ImageRequest
import coil3.request.crossfade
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
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Default.Whatshot,
                            contentDescription = null,
                            tint = Color(0xFFFF6B00),
                            modifier = Modifier.size(22.dp),
                        )
                        Text(
                            text = "Trending & Popular",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.ExtraBold,
                        )
                    }
                    Text(
                        text = if (popularPhotos.itemSnapshotList.items.firstOrNull()?.user?.id == "studio") "Wallora Studio · 실시간 인기" else "Instagram & Unsplash 실시간 랭킹",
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
                        // Today's #1 Trending Hero Banner
                        if (popularPhotos.itemCount > 0) {
                            popularPhotos[0]?.let { heroPhoto ->
                                item(span = StaggeredGridItemSpan.FullLine) {
                                    PopularHeroTrendingBanner(
                                        photo = heroPhoto,
                                        isBookmarked = heroPhoto.id in bookmarkedIds,
                                        onBookmarkToggle = { onToggleBookmark(heroPhoto) },
                                        onClick = { onPhotoClick(heroPhoto.id) },
                                    )
                                }
                            }
                        }

                        // Remaining Trending Grid (Rank #2 onwards)
                        items(
                            count = popularPhotos.itemCount,
                            key = popularPhotos.itemKey { it.id },
                        ) { index ->
                            if (index > 0) {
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

@Composable
private fun PopularHeroTrendingBanner(
    photo: Photo,
    isBookmarked: Boolean,
    onBookmarkToggle: () -> Unit,
    onClick: () -> Unit,
) {
    val placeholderColor = remember(photo.colorHex) {
        runCatching { Color(AndroidColor.parseColor(photo.colorHex)) }
            .getOrDefault(Color(0xFF22222E))
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .height(240.dp)
            .padding(bottom = 6.dp)
            .clip(RoundedCornerShape(24.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(24.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 6.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(placeholderColor)
        ) {
            AsyncImage(
                model = ImageRequest.Builder(LocalPlatformContext.current)
                    .data(photo.urls.regular)
                    .memoryCacheKey("hero-thumb:" + photo.id)
                    .crossfade(true)
                    .build(),
                contentDescription = photo.description ?: "Today's #1 Trending Wallpaper",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )

            // Top Badges Overlay
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(
                            Brush.horizontalGradient(
                                listOf(Color(0xFFFFD700), Color(0xFFFFA500))
                            )
                        )
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = "👑 TODAY'S #1 TRENDING",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.Black,
                        )
                    }
                }

                Surface(
                    color = Color.Black.copy(alpha = 0.55f),
                    shape = CircleShape,
                    modifier = Modifier.size(36.dp),
                ) {
                    IconButton(onClick = onBookmarkToggle) {
                        Icon(
                            imageVector = if (isBookmarked) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                            contentDescription = "보관함",
                            tint = if (isBookmarked) Color(0xFFFFD166) else Color.White,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }

            // Bottom Hero Meta Info Scrim
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.88f))
                        )
                    )
                    .padding(horizontal = 16.dp, vertical = 14.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = photo.user.name,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                        )
                        Text(
                            text = "Unsplash Featured • ${photo.resolutionLabel}",
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White.copy(alpha = 0.8f),
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Default.Favorite,
                            contentDescription = null,
                            tint = Color(0xFFFF6B81),
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = "${photo.likes}",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                        )
                    }
                }
            }
        }
    }
}
