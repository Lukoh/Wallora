package com.goforer.wallora.feature.bookmarks

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bookmarks
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Smartphone
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.goforer.wallora.core.ui.component.PhotoStaggeredCard
import com.goforer.wallora.core.ui.theme.WalloraDesignSystem

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BookmarksRouteScreen(
    onPhotoClick: (String) -> Unit,
    onNavigateToAutoWallpaperSettings: () -> Unit,
    viewModel: BookmarksViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    Column(modifier = Modifier.fillMaxSize()) {
        TopAppBar(
            title = {
                Column {
                    Text(
                        text = "My Wallpaper Archive",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = "${uiState.photos.size} saved wallpapers · Studio offline support",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            },
            actions = {
                if (uiState.photos.isNotEmpty()) {
                    IconButton(onClick = viewModel::onClearAllBookmarks) {
                        Icon(
                            imageVector = Icons.Default.DeleteSweep,
                            contentDescription = "Clear entire archive",
                        )
                    }
                }
            }
        )

        // Auto wallpaper scheduler integration banner card
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = WalloraDesignSystem.spacing.large, vertical = WalloraDesignSystem.spacing.compact),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.secondaryContainer,
            ),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = WalloraDesignSystem.spacing.large, vertical = WalloraDesignSystem.spacing.medium),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(WalloraDesignSystem.spacing.medium),
                ) {
                    Icon(
                        imageVector = Icons.Default.AutoAwesome,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSecondaryContainer,
                    )
                    Column {
                        Text(
                            text = if (uiState.isBookmarkAutoWallpaperActive) {
                                "Archive auto wallpaper running (${uiState.autoIntervalLabel})"
                            } else {
                                "Set auto wallpaper using archive photos"
                            },
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                        )
                        Text(
                            text = "Automatically rotates your phone wallpaper using archive photos at set intervals.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.8f),
                        )
                    }
                }

                TextButton(onClick = onNavigateToAutoWallpaperSettings) {
                    Text("Settings")
                }
            }
        }

        Row(
            modifier = Modifier.padding(horizontal = WalloraDesignSystem.spacing.large, vertical = WalloraDesignSystem.spacing.extraSmall),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            FilterChip(
                selected = uiState.portraitOnly,
                onClick = viewModel::onTogglePortraitFilter,
                label = { Text("Show portrait wallpapers only") },
                leadingIcon = { Icon(Icons.Default.Smartphone, contentDescription = null) },
            )
        }

        if (uiState.photos.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(WalloraDesignSystem.spacing.mega),
                contentAlignment = Alignment.Center,
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Default.Bookmarks,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.6f),
                        modifier = Modifier.size(WalloraDesignSystem.spacing.avatarLarge),
                    )
                    Spacer(Modifier.height(WalloraDesignSystem.spacing.semiLarge))
                    Text(
                        text = "No wallpapers saved in archive yet",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Spacer(Modifier.height(WalloraDesignSystem.spacing.extraSmall))
                    Text(
                        text = "Tap the bookmark icon on any photo in Gallery or Popular tabs to build your custom wallpaper collection.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        } else {
            LazyVerticalStaggeredGrid(
                columns = StaggeredGridCells.Adaptive(minSize = WalloraDesignSystem.spacing.gridMinSize),
                contentPadding = PaddingValues(WalloraDesignSystem.spacing.medium),
                horizontalArrangement = Arrangement.spacedBy(WalloraDesignSystem.spacing.gridSpacing),
                verticalItemSpacing = WalloraDesignSystem.spacing.gridSpacing,
                modifier = Modifier.fillMaxSize(),
            ) {
                items(
                    items = uiState.photos,
                    key = { it.id },
                ) { photo ->
                    PhotoStaggeredCard(
                        photo = photo,
                        isBookmarked = true,
                        onBookmarkToggle = { viewModel.onRemoveBookmark(photo.id) },
                        onClick = { onPhotoClick(photo.id) },
                    )
                }
            }
        }
    }
}
