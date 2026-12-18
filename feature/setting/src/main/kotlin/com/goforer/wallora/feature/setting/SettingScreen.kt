package com.goforer.wallora.feature.setting

import android.Manifest
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.browser.customtabs.CustomTabsIntent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.HighQuality
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.goforer.wallora.core.model.AutoWallpaperInterval
import com.goforer.wallora.core.model.AutoWallpaperSource
import com.goforer.wallora.core.model.ThemeMode
import com.goforer.wallora.core.model.WallpaperQuality
import com.goforer.wallora.core.model.WallpaperTarget
import com.goforer.wallora.core.ui.theme.WalloraDesignSystem

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SettingRouteScreen(
    onOpenNotificationsClick: () -> Unit,
    onNavigateToAuth: (initialTab: String) -> Unit,
    viewModel: SettingViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val settings = uiState.settings
    val authSession = uiState.authSession
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
        onResult = { }
    )

    LaunchedEffect(Unit) {
        viewModel.messages.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Account & Wallpaper Settings",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                    )
                },
                actions = {
                    TextButton(onClick = onOpenNotificationsClick) {
                        Icon(Icons.Default.History, contentDescription = null)
                        Spacer(Modifier.size(WalloraDesignSystem.spacing.extraSmall))
                        Text("Update History")
                    }
                }
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(WalloraDesignSystem.spacing.large),
            verticalArrangement = Arrangement.spacedBy(WalloraDesignSystem.spacing.large),
        ) {
            // 0. Account and SNS / Unsplash Auth Management Section
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                    ),
                ) {
                    Column(
                        modifier = Modifier.padding(WalloraDesignSystem.spacing.iconMedium),
                        verticalArrangement = Arrangement.spacedBy(WalloraDesignSystem.spacing.medium),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(WalloraDesignSystem.spacing.small),
                        ) {
                            Icon(
                                imageVector = if (authSession.isAuthenticated) {
                                    Icons.Default.VerifiedUser
                                } else {
                                    Icons.Default.AccountCircle
                                },
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                            )
                            Text(
                                text = "Account & Unsplash / Social Authentication",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                            )
                        }

                        if (authSession.isAuthenticated) {
                            Text(
                                text = "${authSession.displayName} (@${authSession.loginId})",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Text(
                                text = buildString {
                                    append("Current sign-in method: ${authSession.activeProvider.label}")
                                    authSession.signUpSocialProvider?.let {
                                        append("\nLinked SNS: ${it.badgeText}")
                                    }
                                    append("\nEmail: ${authSession.email}")
                                    append(
                                        if (authSession.isUnsplashBearerConnected) {
                                            "\nOfficial Unsplash OAuth Bearer Token: Connected (@${authSession.unsplashUsername})"
                                        } else {
                                            "\nWallpaper download & apply permissions: Active"
                                        }
                                    )
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(WalloraDesignSystem.spacing.small),
                            ) {
                                if (!authSession.isUnsplashBearerConnected) {
                                    OutlinedButton(
                                        onClick = {
                                            val url = viewModel.getUnsplashOAuthAuthorizeUrl()
                                            if (url != null) {
                                                CustomTabsIntent.Builder().build()
                                                    .launchUrl(context, Uri.parse(url))
                                            } else {
                                                viewModel.showInfoMessage(
                                                    "Unsplash account connection is not available in this build."
                                                )
                                            }
                                        },
                                        modifier = Modifier.weight(1f),
                                    ) {
                                        Icon(Icons.Default.Link, contentDescription = null)
                                        Spacer(Modifier.size(WalloraDesignSystem.spacing.compact))
                                        Text("Official OAuth Link")
                                    }
                                }

                                OutlinedButton(
                                    onClick = viewModel::onSignOut,
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null)
                                    Spacer(Modifier.size(WalloraDesignSystem.spacing.compact))
                                    Text("Sign Out")
                                }
                            }
                        } else {
                            Text(
                                text = "You are currently not signed in. Sign up with Google, Facebook, or KakaoTalk social authentication or sign in with your ID/password to download and apply all wallpapers.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(WalloraDesignSystem.spacing.medium),
                            ) {
                                Button(
                                    onClick = { onNavigateToAuth("SIGN_IN") },
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Text("Sign In")
                                }
                                OutlinedButton(
                                    onClick = { onNavigateToAuth("SIGN_UP") },
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Text("SNS Sign Up")
                                }
                            }
                        }
                    }
                }
            }

            // 1. WorkManager-based auto wallpaper scheduler section
            item {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(WalloraDesignSystem.spacing.iconMedium),
                        verticalArrangement = Arrangement.spacedBy(WalloraDesignSystem.spacing.semiLarge),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(WalloraDesignSystem.spacing.small),
                        ) {
                            Icon(
                                imageVector = Icons.Default.AutoAwesome,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                            )
                            Text(
                                text = "Auto Wallpaper Schedule (WorkManager)",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                            )
                        }

                        Text(
                            text = "Update Interval",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                        )

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(WalloraDesignSystem.spacing.small),
                            verticalArrangement = Arrangement.spacedBy(WalloraDesignSystem.spacing.compact),
                        ) {
                            AutoWallpaperInterval.entries.forEach { interval ->
                                FilterChip(
                                    selected = settings.autoWallpaperInterval == interval,
                                    onClick = {
                                        if (interval != AutoWallpaperInterval.OFF &&
                                            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                                        ) {
                                            notificationPermissionLauncher.launch(
                                                Manifest.permission.POST_NOTIFICATIONS
                                            )
                                        }
                                        viewModel.onSelectAutoInterval(interval)
                                    },
                                    label = { Text(interval.label) },
                                )
                            }
                        }

                        HorizontalDivider()

                        Text(
                            text = "Auto Update Photo Source (Current Archive: ${uiState.bookmarkCount})",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                        )

                        AutoWallpaperSource.entries.forEach { source ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                RadioButton(
                                    selected = settings.autoWallpaperSource == source,
                                    onClick = { viewModel.onSelectAutoSource(source) },
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = source.title,
                                        style = MaterialTheme.typography.bodyLarge,
                                        fontWeight = FontWeight.Medium,
                                    )
                                    Text(
                                        text = source.description,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }

                        HorizontalDivider()

                        Text(
                            text = "Target Screen",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                        )

                        FlowRow(horizontalArrangement = Arrangement.spacedBy(WalloraDesignSystem.spacing.small)) {
                            WallpaperTarget.entries.forEach { target ->
                                FilterChip(
                                    selected = settings.autoWallpaperTarget == target,
                                    onClick = { viewModel.onSelectAutoTarget(target) },
                                    label = { Text(target.label) },
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Unmetered networks only (Wi-Fi, etc.)",
                                    style = MaterialTheme.typography.bodyLarge,
                                )
                                Text(
                                    text = "Prevents mobile data usage.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Switch(
                                checked = settings.autoWallpaperWifiOnly,
                                onCheckedChange = viewModel::onToggleAutoWifiOnly,
                            )
                        }

                        Button(
                            onClick = viewModel::onRunAutoWallpaperNow,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Icon(Icons.Default.PlayArrow, contentDescription = null)
                            Spacer(Modifier.size(WalloraDesignSystem.spacing.compact))
                            Text("Randomly change wallpaper now")
                        }
                    }
                }
            }

            // 2. Default download quality settings
            item {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(WalloraDesignSystem.spacing.iconMedium),
                        verticalArrangement = Arrangement.spacedBy(WalloraDesignSystem.spacing.medium),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(WalloraDesignSystem.spacing.small),
                        ) {
                            Icon(
                                imageVector = Icons.Default.HighQuality,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                            )
                            Text(
                                text = "Default Wallpaper Download Quality",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                            )
                        }

                        WallpaperQuality.entries.forEach { quality ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                RadioButton(
                                    selected = settings.defaultQuality == quality,
                                    onClick = { viewModel.onSelectDefaultQuality(quality) },
                                )
                                Column {
                                    Text(
                                        text = quality.title,
                                        style = MaterialTheme.typography.bodyLarge,
                                        fontWeight = FontWeight.Medium,
                                    )
                                    Text(
                                        text = quality.subtitle,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 3. Theme & Storage Management Section
            item {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(WalloraDesignSystem.spacing.iconMedium),
                        verticalArrangement = Arrangement.spacedBy(WalloraDesignSystem.spacing.medium),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(WalloraDesignSystem.spacing.small),
                        ) {
                            Icon(
                                imageVector = Icons.Default.Palette,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                            )
                            Text(
                                text = "App Theme & Storage",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                            )
                        }

                        FlowRow(horizontalArrangement = Arrangement.spacedBy(WalloraDesignSystem.spacing.small)) {
                            ThemeMode.entries.forEach { mode ->
                                FilterChip(
                                    selected = settings.themeMode == mode,
                                    onClick = { viewModel.onSelectThemeMode(mode) },
                                    label = { Text(mode.label) },
                                )
                            }
                        }

                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Material You Dynamic Color")
                                    Text(
                                        text = "Syncs app theme color with current phone wallpaper color.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                Switch(
                                    checked = settings.useDynamicColor,
                                    onCheckedChange = viewModel::onToggleDynamicColor,
                                )
                            }
                        }

                        HorizontalDivider()

                        Column {
                            Text(
                                text = "Image Cache Size: ${uiState.cacheSizeLabel}",
                                style = MaterialTheme.typography.bodyLarge,
                            )
                            Text(
                                text = "Downloaded gallery photos (Pictures/Wallora) will not be deleted.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }

                        OutlinedButton(
                            onClick = viewModel::onClearImageCache,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Icon(Icons.Default.CleaningServices, contentDescription = null)
                            Spacer(Modifier.size(WalloraDesignSystem.spacing.compact))
                            Text("Clear Image Cache")
                        }
                    }
                }
            }
        }
    }
}
