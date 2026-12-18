package com.goforer.wallora.feature.notification

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.goforer.wallora.core.ui.theme.WalloraDesignSystem
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotificationRouteScreen(
    onBackClick: () -> Unit,
    onPhotoClick: (String) -> Unit,
    viewModel: NotificationViewModel = hiltViewModel(),
) {
    val logs by viewModel.logs.collectAsStateWithLifecycle()
    val formatter = remember {
        DateTimeFormatter.ofPattern("MM/dd HH:mm").withZone(ZoneId.systemDefault())
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Wallpaper Downloads & Update History",
                        fontWeight = FontWeight.Bold,
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                        )
                    }
                },
                actions = {
                    if (logs.isNotEmpty()) {
                        IconButton(onClick = viewModel::onClearHistory) {
                            Icon(Icons.Default.DeleteSweep, contentDescription = "Clear history")
                        }
                    }
                }
            )
        }
    ) { innerPadding ->
        if (logs.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(WalloraDesignSystem.spacing.mega),
                contentAlignment = Alignment.Center,
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(WalloraDesignSystem.spacing.medium),
                ) {
                    Icon(
                        imageVector = Icons.Default.NotificationsActive,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.6f),
                        modifier = Modifier.size(WalloraDesignSystem.spacing.buttonHeightSmall),
                    )
                    Text(
                        text = "No recorded wallpaper activity yet.",
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Text(
                        text = "When you download photos or update phone wallpapers with an authenticated account, your activity will be logged here.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentPadding = PaddingValues(vertical = WalloraDesignSystem.spacing.small),
            ) {
                items(logs, key = { it.id }) { log ->
                    ListItem(
                        headlineContent = {
                            Text(
                                text = "Wallpaper by ${log.photographerName}",
                                fontWeight = FontWeight.SemiBold,
                            )
                        },
                        supportingContent = {
                            Text("${log.detailMessage} • Account: ${log.actorAccountLabel}")
                        },
                        overlineContent = {
                            Surface(
                                color = MaterialTheme.colorScheme.primaryContainer,
                                shape = WalloraDesignSystem.shapes.badge,
                            ) {
                                Text(
                                    text = "${log.actionType.badgeLabel} • ${formatter.format(Instant.ofEpochMilli(log.createdAtMillis))}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.padding(horizontal = WalloraDesignSystem.spacing.extraSmall, vertical = WalloraDesignSystem.spacing.micro),
                                )
                            }
                        },
                        leadingContent = {
                            AsyncImage(
                                model = log.photoThumbUrl,
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(WalloraDesignSystem.spacing.avatarLarge)
                                    .clip(WalloraDesignSystem.shapes.chip),
                            )
                        },
                        modifier = Modifier.clickable { onPhotoClick(log.photoId) },
                    )
                    HorizontalDivider()
                }
            }
        }
    }
}
