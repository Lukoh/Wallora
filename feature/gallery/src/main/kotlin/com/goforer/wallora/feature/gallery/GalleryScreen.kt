package com.goforer.wallora.feature.gallery

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridItemSpan
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.NotificationsNone
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Smartphone
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DockedSearchBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SearchBarDefaults
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.paging.LoadState
import androidx.paging.compose.LazyPagingItems
import androidx.paging.compose.collectAsLazyPagingItems
import androidx.paging.compose.itemKey
import com.goforer.wallora.core.model.Photo
import com.goforer.wallora.core.ui.component.PhotoStaggeredCard
import com.goforer.wallora.core.ui.component.TopBarAuthStatusChip
import com.goforer.wallora.core.ui.theme.WalloraDesignSystem

@Composable
fun GalleryRouteScreen(
    onPhotoClick: (String) -> Unit,
    onOpenNotificationsClick: () -> Unit,
    onAuthChipClick: () -> Unit,
    viewModel: GalleryViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val pagedPhotos = viewModel.pagedPhotos.collectAsLazyPagingItems()

    GalleryScreen(
        uiState = uiState,
        pagedPhotos = pagedPhotos,
        onSearchInputChange = viewModel::onSearchInputChanged,
        onSearchSubmit = viewModel::onSearchSubmitted,
        onTogglePortraitFilter = viewModel::onTogglePortraitOnly,
        onDeleteHistory = viewModel::onDeleteRecentSearch,
        onToggleBookmark = viewModel::onToggleBookmark,
        onPhotoClick = onPhotoClick,
        onOpenNotificationsClick = onOpenNotificationsClick,
        onAuthChipClick = onAuthChipClick,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun GalleryScreen(
    uiState: GalleryUiState,
    pagedPhotos: LazyPagingItems<Photo>,
    onSearchInputChange: (String) -> Unit,
    onSearchSubmit: (String) -> Unit,
    onTogglePortraitFilter: () -> Unit,
    onDeleteHistory: (String) -> Unit,
    onToggleBookmark: (Photo) -> Unit,
    onPhotoClick: (String) -> Unit,
    onOpenNotificationsClick: () -> Unit,
    onAuthChipClick: () -> Unit,
) {
    var searchExpanded by rememberSaveable { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize()) {
        TopAppBar(
            title = {
                Text(
                    text = "Wallora",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.ExtraBold,
                )
            },
            actions = {
                TopBarAuthStatusChip(
                    authSession = uiState.authSession,
                    onClick = onAuthChipClick,
                )
                IconButton(onClick = onOpenNotificationsClick) {
                    Icon(
                        imageVector = Icons.Default.NotificationsNone,
                        contentDescription = "Activity & wallpaper history",
                    )
                }
            }
        )

        DockedSearchBar(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = WalloraDesignSystem.spacing.large, vertical = WalloraDesignSystem.spacing.extraSmall),
            inputField = {
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.CenterEnd,
                ) {
                    SearchBarDefaults.InputField(
                        query = uiState.searchInput,
                        onQueryChange = onSearchInputChange,
                        onSearch = { query ->
                            onSearchSubmit(query)
                            searchExpanded = false
                        },
                        expanded = searchExpanded,
                        onExpandedChange = { searchExpanded = it },
                        placeholder = { Text("Search Minimal Wallpaper (e.g. Aurora, City)") },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Search") },
                        modifier = Modifier.fillMaxWidth(),
                    )

                    if (uiState.searchInput.isNotEmpty()) {
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            shape = WalloraDesignSystem.shapes.pill,
                            modifier = Modifier
                                .padding(end = WalloraDesignSystem.spacing.semiLarge)
                                .size(WalloraDesignSystem.spacing.avatarSmall)
                                .clickable { onSearchInputChange("") },
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Clear search query",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(WalloraDesignSystem.spacing.iconSmall),
                                )
                            }
                        }
                    }
                }
            },
            expanded = searchExpanded,
            onExpandedChange = { searchExpanded = it },
        ) {
            if (uiState.recentSearches.isEmpty()) {
                Text(
                    text = "No recent search history.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(WalloraDesignSystem.spacing.large),
                )
            } else {
                LazyColumn(modifier = Modifier.fillMaxWidth()) {
                    items(uiState.recentSearches, key = { it }) { recentQuery ->
                        ListItem(
                            headlineContent = { Text(recentQuery) },
                            leadingContent = {
                                Icon(Icons.Default.History, contentDescription = null)
                            },
                            trailingContent = {
                                IconButton(onClick = { onDeleteHistory(recentQuery) }) {
                                    Icon(Icons.Default.Close, contentDescription = "Delete history")
                                }
                            },
                            modifier = Modifier.clickable {
                                onSearchSubmit(recentQuery)
                                searchExpanded = false
                            },
                        )
                    }
                }
            }
        }

        LazyRow(
            contentPadding = PaddingValues(horizontal = WalloraDesignSystem.spacing.large, vertical = WalloraDesignSystem.spacing.compact),
            horizontalArrangement = Arrangement.spacedBy(WalloraDesignSystem.spacing.small),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            item {
                FilterChip(
                    selected = uiState.portraitOnly,
                    onClick = onTogglePortraitFilter,
                    label = { Text("Portrait ratio only") },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.Smartphone,
                            contentDescription = null,
                        )
                    },
                )
            }
            items(uiState.suggestedCategories) { category ->
                SuggestionChip(
                    onClick = { onSearchSubmit(category) },
                    label = { Text(category) },
                )
            }
        }

        Box(modifier = Modifier.fillMaxSize()) {
            when (val refreshState = pagedPhotos.loadState.refresh) {
                is LoadState.Loading -> {
                    CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
                }
                is LoadState.Error -> {
                    Column(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(WalloraDesignSystem.spacing.huge),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(WalloraDesignSystem.spacing.medium),
                    ) {
                        Text(
                            text = "Failed to load search results.\n${refreshState.error.localizedMessage ?: ""}",
                            style = MaterialTheme.typography.bodyMedium,
                        )
                        Button(onClick = { pagedPhotos.retry() }) {
                            Text("Retry")
                        }
                    }
                }
                is LoadState.NotLoading -> {
                    if (pagedPhotos.itemCount == 0) {
                        Text(
                            text = "No results found for '${uiState.activeQuery}'.",
                            style = MaterialTheme.typography.bodyLarge,
                            modifier = Modifier.align(Alignment.Center),
                        )
                    } else {
                        LazyVerticalStaggeredGrid(
                            columns = StaggeredGridCells.Adaptive(minSize = WalloraDesignSystem.spacing.gridMinSize),
                            contentPadding = PaddingValues(WalloraDesignSystem.spacing.medium),
                            horizontalArrangement = Arrangement.spacedBy(WalloraDesignSystem.spacing.gridSpacing),
                            verticalItemSpacing = WalloraDesignSystem.spacing.gridSpacing,
                            modifier = Modifier.fillMaxSize(),
                        ) {
                            items(
                                count = pagedPhotos.itemCount,
                                key = pagedPhotos.itemKey { it.id },
                            ) { index ->
                                pagedPhotos[index]?.let { photo ->
                                    PhotoStaggeredCard(
                                        photo = photo,
                                        isBookmarked = photo.id in uiState.bookmarkedIds,
                                        onBookmarkToggle = { onToggleBookmark(photo) },
                                        onClick = { onPhotoClick(photo.id) },
                                    )
                                }
                            }

                            if (pagedPhotos.loadState.append is LoadState.Error) {
                                item(span = StaggeredGridItemSpan.FullLine) {
                                    androidx.compose.material3.TextButton(onClick = { pagedPhotos.retry() }) { Text("Retry loading next page") }
                                }
                            }
                            if (pagedPhotos.loadState.append is LoadState.Loading) {
                                item(span = StaggeredGridItemSpan.FullLine) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(WalloraDesignSystem.spacing.large),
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
}
