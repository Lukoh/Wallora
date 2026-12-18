package com.goforer.wallora.core.ui.component

import android.graphics.Color as AndroidColor
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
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
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import coil3.compose.LocalPlatformContext
import coil3.request.ImageRequest
import coil3.request.crossfade
import com.goforer.wallora.core.model.Photo
import com.goforer.wallora.core.ui.theme.WalloraDesignSystem

@Composable
fun PhotoStaggeredCard(
    photo: Photo,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isBookmarked: Boolean = photo.isBookmarked,
    onBookmarkToggle: (() -> Unit)? = null,
    rankBadge: Int? = null,
) {
    val uriHandler = LocalUriHandler.current
    val placeholderColor = remember(photo.colorHex) {
        runCatching { Color(AndroidColor.parseColor(photo.colorHex)) }
            .getOrDefault(Color(0xFF22222E))
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .clip(WalloraDesignSystem.shapes.card)
            .clickable(onClick = onClick),
        shape = WalloraDesignSystem.shapes.card,
        elevation = CardDefaults.cardElevation(defaultElevation = WalloraDesignSystem.spacing.nano),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(photo.aspectRatio)
                .background(placeholderColor)
        ) {
            val failed = remember(photo.id) { androidx.compose.runtime.mutableStateOf(false) }
            AsyncImage(
                onError = { failed.value = true },
                onSuccess = { failed.value = false },
                model = ImageRequest.Builder(LocalPlatformContext.current)
                    .data(photo.urls.small)
                    .memoryCacheKey("wallora-thumb:" + photo.id)
                    .crossfade(true)
                    .build(),
                contentDescription = photo.description ?: "Wallpaper by ${photo.user.name}",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )

            if (failed.value) {
                Text(
                    text = "Unable to open image.",
                    color = Color.White,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.align(Alignment.Center)
                )
            }

            // Top overlay: Rank badge / Portrait ratio tag / Bookmark toggle button
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(WalloraDesignSystem.spacing.medium),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(WalloraDesignSystem.spacing.extraSmall),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (rankBadge != null) {
                        val rankBrush = when (rankBadge) {
                            1 -> Brush.horizontalGradient(listOf(WalloraDesignSystem.colors.rankGold, WalloraDesignSystem.colors.rankOrange))
                            2 -> Brush.horizontalGradient(listOf(WalloraDesignSystem.colors.rankSilver, Color(0xFF9E9E9E)))
                            3 -> Brush.horizontalGradient(listOf(WalloraDesignSystem.colors.rankBronze, Color(0xFF8B4513)))
                            else -> null
                        }
                        Box(
                            modifier = Modifier
                                .clip(WalloraDesignSystem.shapes.chip)
                                .background(
                                    rankBrush ?: Brush.linearGradient(
                                        listOf(Color.Black.copy(alpha = 0.65f), Color.Black.copy(alpha = 0.65f))
                                    )
                                )
                                .padding(horizontal = WalloraDesignSystem.spacing.chipHorizontalPadding, vertical = WalloraDesignSystem.spacing.extraSmall),
                        ) {
                            Text(
                                text = "#$rankBadge",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = if (rankBadge in 1..3) Color.Black else Color.White,
                            )
                        }
                    }

                    if (photo.isPortraitWallpaperReady) {
                        Surface(
                            color = WalloraDesignSystem.colors.overlayBackground,
                            shape = WalloraDesignSystem.shapes.chip,
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = WalloraDesignSystem.spacing.compact, vertical = WalloraDesignSystem.spacing.extraSmall),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(WalloraDesignSystem.spacing.nano),
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Smartphone,
                                    contentDescription = "Portrait wallpaper",
                                    tint = Color.White,
                                    modifier = Modifier.size(WalloraDesignSystem.spacing.medium),
                                )
                                Text(
                                    text = "9:16",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                )
                            }
                        }
                    }
                }

                if (onBookmarkToggle != null) {
                    Surface(
                        color = WalloraDesignSystem.colors.overlayBackground,
                        shape = WalloraDesignSystem.shapes.pill,
                        modifier = Modifier.size(WalloraDesignSystem.spacing.actionButtonSize),
                    ) {
                        IconButton(
                            onClick = onBookmarkToggle,
                            modifier = Modifier.size(WalloraDesignSystem.spacing.actionButtonSize),
                        ) {
                            Icon(
                                imageVector = if (isBookmarked) {
                                    Icons.Default.Bookmark
                                } else {
                                    Icons.Default.BookmarkBorder
                                },
                                contentDescription = "Save to archive",
                                tint = if (isBookmarked) WalloraDesignSystem.colors.goldBookmark else Color.White,
                                modifier = Modifier.size(WalloraDesignSystem.spacing.iconMedium),
                            )
                        }
                    }
                }
            }

            // Bottom overlay: Creator avatar, name & likes count
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color.Transparent, WalloraDesignSystem.colors.scrimDark)
                        )
                    )
                    .padding(horizontal = WalloraDesignSystem.spacing.medium, vertical = WalloraDesignSystem.spacing.medium)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .clickable(enabled = photo.user.id != "studio") {
                                runCatching {
                                    uriHandler.openUri(
                                        "https://unsplash.com/@" + android.net.Uri.encode(photo.user.username) +
                                            "?utm_source=wallora&utm_medium=referral"
                                    )
                                }
                            },
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        // User Avatar Initial Circle
                        Box(
                            modifier = Modifier
                                .size(WalloraDesignSystem.spacing.avatarSmall)
                                .clip(WalloraDesignSystem.shapes.pill)
                                .background(MaterialTheme.colorScheme.primaryContainer),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = photo.user.name.take(1).uppercase(),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                fontSize = 10.sp,
                            )
                        }
                        Spacer(Modifier.width(WalloraDesignSystem.spacing.extraSmall))
                        Text(
                            text = if (photo.user.id == "studio") photo.user.name else photo.user.name,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(WalloraDesignSystem.spacing.nano),
                    ) {
                        Icon(
                            imageVector = Icons.Default.Favorite,
                            contentDescription = "Likes",
                            tint = WalloraDesignSystem.colors.heartRed,
                            modifier = Modifier.size(WalloraDesignSystem.spacing.iconSmall),
                        )
                        Text(
                            text = "${photo.likes}",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                        )
                    }
                }
            }
        }
    }
}
