package com.goforer.wallora.core.ui.component

import android.graphics.Color as AndroidColor
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Smartphone
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import coil3.compose.LocalPlatformContext
import coil3.request.ImageRequest
import coil3.request.crossfade
import com.goforer.wallora.core.model.Photo

@Composable
fun PhotoStaggeredCard(
    photo: Photo,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isBookmarked: Boolean = photo.isBookmarked,
    onBookmarkToggle: (() -> Unit)? = null,
    rankBadge: Int? = null,
) {
    val uriHandler = androidx.compose.ui.platform.LocalUriHandler.current
    val placeholderColor = remember(photo.colorHex) {
        runCatching { Color(AndroidColor.parseColor(photo.colorHex)) }
            .getOrDefault(Color(0xFF22222E))
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(photo.aspectRatio)
                .background(placeholderColor)
        ) {
            val failed = androidx.compose.runtime.remember(photo.id) { androidx.compose.runtime.mutableStateOf(false) }
            AsyncImage(
                onError = { failed.value = true },
                onSuccess = { failed.value = false },
                model = ImageRequest.Builder(LocalPlatformContext.current)
                    .data(photo.urls.small)
                    .memoryCacheKey("wallora-thumb:" + photo.id)
                    .crossfade(true)
                    .build(),
                contentDescription = photo.description ?: "${photo.user.name}의 배경화면",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )

            if (failed.value) Text("이미지를 열 수 없습니다.", color = Color.White, modifier = Modifier.align(Alignment.Center))
            // 상단 오버레이: 순위 배지 / 세로 비율 아이콘 / 북마크 토글 버튼
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (rankBadge != null) {
                        Surface(
                            color = Color.Black.copy(alpha = 0.65f),
                            shape = RoundedCornerShape(10.dp),
                        ) {
                            Text(
                                text = "#$rankBadge",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            )
                        }
                    }

                    if (photo.isPortraitWallpaperReady) {
                        Surface(
                            color = Color.Black.copy(alpha = 0.55f),
                            shape = RoundedCornerShape(10.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Default.Smartphone,
                                contentDescription = "세로형 배경화면",
                                tint = Color.White,
                                modifier = Modifier
                                    .padding(5.dp)
                                    .size(13.dp),
                            )
                        }
                    }
                }

                if (onBookmarkToggle != null) {
                    Surface(
                        color = Color.Black.copy(alpha = 0.55f),
                        shape = CircleShape,
                        modifier = Modifier.size(32.dp),
                    ) {
                        IconButton(
                            onClick = onBookmarkToggle,
                            modifier = Modifier.size(32.dp),
                        ) {
                            Icon(
                                imageVector = if (isBookmarked) {
                                    Icons.Default.Bookmark
                                } else {
                                    Icons.Default.BookmarkBorder
                                },
                                contentDescription = "보관함 저장",
                                tint = if (isBookmarked) Color(0xFFFFD166) else Color.White,
                                modifier = Modifier.size(17.dp),
                            )
                        }
                    }
                }
            }

            // 하단 작가명 및 좋아요 오버레이
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.75f))
                        )
                    )
                    .padding(horizontal = 10.dp, vertical = 8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = if (photo.user.id == "studio") photo.user.name else "${photo.user.name} · Unsplash",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f).clickable(enabled = photo.user.id != "studio") {
                            runCatching { uriHandler.openUri("https://unsplash.com/@" + android.net.Uri.encode(photo.user.username) + "?utm_source=wallora&utm_medium=referral") }
                        },
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Default.Favorite,
                            contentDescription = null,
                            tint = Color(0xFFFF6B81),
                            modifier = Modifier.size(12.dp),
                        )
                        Text(
                            text = "${photo.likes}",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                        )
                    }
                }
            }
        }
    }
}
