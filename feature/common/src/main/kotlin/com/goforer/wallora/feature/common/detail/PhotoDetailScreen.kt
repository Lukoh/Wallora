package com.goforer.wallora.feature.common.detail

import android.app.WallpaperManager
import android.net.Uri
import android.content.Intent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.CropFree
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.LockPerson
import androidx.compose.material.icons.filled.Smartphone
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.Wallpaper
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import coil3.compose.LocalPlatformContext
import coil3.request.ImageRequest
import coil3.request.crossfade
import com.goforer.wallora.core.model.WallpaperQuality
import com.goforer.wallora.core.model.WallpaperTarget
import com.goforer.wallora.core.ui.theme.WalloraDesignSystem
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun PhotoDetailRouteScreen(
    onBackClick: () -> Unit,
    onNavigateToAuth: (initialTab: String) -> Unit,
    viewModel: PhotoDetailViewModel,
    onOpenPhotoInfoClick: (photoId: String) -> Unit = {},
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current
    var showWallpaperSheet by remember { mutableStateOf(false) }

    val (screenWidthPx, screenHeightPx) = com.goforer.wallora.core.common.ScreenSize.current(context)
    val cropLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val msg = if (result.resultCode == android.app.Activity.RESULT_OK) "System editing completed."
            else "Editing was canceled or application could not be verified."
        android.widget.Toast.makeText(context, msg, android.widget.Toast.LENGTH_SHORT).show()
    }

    LaunchedEffect(Unit) {
        viewModel.effect.collect { effect ->
            when (effect) {
                is PhotoDetailEffect.ShowMessage -> {
                    snackbarHostState.showSnackbar(effect.message)
                }
                is PhotoDetailEffect.LaunchSystemWallpaperCropper -> {
                    runCatching {
                        val intent = WallpaperManager.getInstance(context)
                            .getCropAndSetWallpaperIntent(effect.contentUri)
                            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        cropLauncher.launch(intent)
                    }.onFailure {
                        val fallback = Intent(Intent.ACTION_ATTACH_DATA).apply {
                            addCategory(Intent.CATEGORY_DEFAULT)
                            setDataAndType(effect.contentUri, "image/jpeg")
                            putExtra("mimeType", "image/jpeg")
                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        }
                        runCatching { cropLauncher.launch(Intent.createChooser(fallback, "Set as wallpaper")) }
                            .onFailure { snackbarHostState.showSnackbar("No supported editor found on this device.") }
                    }
                }
            }
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        containerColor = Color.Black,
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black)
        ) {
            val photo = uiState.photo

            if (photo != null) {
                val failed = remember(photo.id) { mutableStateOf(false) }
                AsyncImage(
                    onError = { failed.value = true },
                    onSuccess = { failed.value = false },
                    model = ImageRequest.Builder(LocalPlatformContext.current)
                        .data(photo.urls.full)
                        .placeholderMemoryCacheKey("wallora-thumb:" + photo.id)
                        .crossfade(true)
                        .build(),
                    contentDescription = photo.description,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )

                if (failed.value) Text("Unable to open original image. Please check your connection.", color = Color.White, modifier = Modifier.align(Alignment.Center))
                // Top control bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = WalloraDesignSystem.spacing.large, vertical = WalloraDesignSystem.spacing.medium),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Surface(
                        color = WalloraDesignSystem.colors.overlayBackground,
                        shape = WalloraDesignSystem.shapes.pill,
                    ) {
                        IconButton(onClick = onBackClick) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back",
                                tint = Color.White,
                            )
                        }
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(WalloraDesignSystem.spacing.medium),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Surface(
                            color = WalloraDesignSystem.colors.overlayBackground,
                            shape = WalloraDesignSystem.shapes.heroCard,
                        ) {
                            Row(
                                modifier = Modifier
                                    .clickable(onClick = viewModel::onToggleLockScreenPreview)
                                    .padding(horizontal = WalloraDesignSystem.spacing.semiLarge, vertical = WalloraDesignSystem.spacing.small),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(WalloraDesignSystem.spacing.compact),
                            ) {
                                Icon(
                                    imageVector = if (uiState.isLockScreenPreviewMode) {
                                        Icons.Default.VisibilityOff
                                    } else {
                                        Icons.Default.Visibility
                                    },
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(WalloraDesignSystem.spacing.iconMedium),
                                )
                                Text(
                                    text = if (uiState.isLockScreenPreviewMode) "Exit Preview" else "Lock Screen",
                                    color = Color.White,
                                    style = MaterialTheme.typography.labelLarge,
                                )
                            }
                        }

                        Surface(
                            color = WalloraDesignSystem.colors.overlayBackground,
                            shape = WalloraDesignSystem.shapes.pill,
                        ) {
                            IconButton(onClick = { onOpenPhotoInfoClick(photo.id) }) {
                                Icon(
                                    imageVector = Icons.Outlined.Info,
                                    contentDescription = "Wallpaper specifications",
                                    tint = Color.White,
                                )
                            }
                        }

                        Surface(
                            color = WalloraDesignSystem.colors.overlayBackground,
                            shape = WalloraDesignSystem.shapes.pill,
                        ) {
                            IconButton(onClick = viewModel::onToggleBookmark) {
                                Icon(
                                    imageVector = if (uiState.isBookmarked) {
                                        Icons.Default.Bookmark
                                    } else {
                                        Icons.Default.BookmarkBorder
                                    },
                                    contentDescription = "Save to archive",
                                    tint = if (uiState.isBookmarked) WalloraDesignSystem.colors.goldBookmark else Color.White,
                                )
                            }
                        }
                    }
                }

                AnimatedVisibility(
                    visible = uiState.isLockScreenPreviewMode,
                    enter = fadeIn(),
                    exit = fadeOut(),
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .statusBarsPadding()
                        .padding(top = WalloraDesignSystem.spacing.previewOverlayTopPadding),
                ) {
                    LockScreenClockPreviewOverlay()
                }

                // Bottom metadata + auth status badge + quality selection + download & wallpaper application panel
                AnimatedVisibility(
                    visible = !uiState.isLockScreenPreviewMode,
                    enter = fadeIn(),
                    exit = fadeOut(),
                    modifier = Modifier.align(Alignment.BottomCenter),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        Color.Transparent,
                                        WalloraDesignSystem.colors.scrimDark,
                                        Color.Black.copy(alpha = 0.96f),
                                    )
                                )
                            )
                            .navigationBarsPadding()
                            .padding(horizontal = WalloraDesignSystem.spacing.extraLarge, vertical = WalloraDesignSystem.spacing.extraLarge),
                        verticalArrangement = Arrangement.spacedBy(WalloraDesignSystem.spacing.dialogSpacing),
                    ) {
                        // Current authentication status badge
                        Surface(
                            color = if (uiState.authSession.isAuthenticated) {
                                Color(0xFF1B4332).copy(alpha = 0.9f)
                            } else {
                                Color.White.copy(alpha = 0.16f)
                            },
                            shape = WalloraDesignSystem.shapes.chip,
                            modifier = Modifier.clickable {
                                if (!uiState.authSession.isAuthenticated) {
                                    onNavigateToAuth("SIGN_IN")
                                }
                            },
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = WalloraDesignSystem.spacing.small, vertical = WalloraDesignSystem.spacing.compactSmall),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(WalloraDesignSystem.spacing.compact),
                            ) {
                                Icon(
                                    imageVector = if (uiState.authSession.isAuthenticated) {
                                        Icons.Default.VerifiedUser
                                    } else {
                                        Icons.Default.LockPerson
                                    },
                                    contentDescription = null,
                                    tint = if (uiState.authSession.isAuthenticated) {
                                        Color(0xFF74C69D)
                                    } else {
                                        WalloraDesignSystem.colors.goldBookmark
                                    },
                                    modifier = Modifier.size(WalloraDesignSystem.spacing.iconExtraSmall),
                                )
                                Text(
                                    text = if (uiState.authSession.isAuthenticated) {
                                        "Authenticated: ${uiState.authSession.userSummaryLabel}"
                                    } else {
                                        "Sign in required to download or set wallpaper (Tap to sign in)"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White,
                                )
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(WalloraDesignSystem.spacing.medium),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(enabled = photo.user.id != "studio") {
                                    val url = "https://unsplash.com/@" + Uri.encode(photo.user.username) +
                                        "?utm_source=wallora&utm_medium=referral"
                                    runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
                                }
                        ) {
                            Surface(
                                shape = WalloraDesignSystem.shapes.pill,
                                color = MaterialTheme.colorScheme.primaryContainer,
                                modifier = Modifier.size(WalloraDesignSystem.spacing.avatarMedium)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = photo.user.name.take(1).uppercase(),
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                }
                            }
                            Column {
                                Text(
                                    text = photo.user.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                )
                                Text(
                                    text = if (photo.user.id == "studio") "Wallora Studio Creator" else "@${photo.user.username} · Unsplash",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White.copy(alpha = 0.75f),
                                )
                            }
                        }

                        Text(
                            text = buildString {
                                append("Original ${photo.resolutionLabel}")
                                append(" • My Device ${screenWidthPx}×${screenHeightPx}")
                                photo.locationName?.let { append(" • $it") }
                                photo.cameraInfo?.let { append(" • $it") }
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.78f),
                        )

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(WalloraDesignSystem.spacing.small),
                            verticalArrangement = Arrangement.spacedBy(WalloraDesignSystem.spacing.compact),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            WallpaperQuality.entries.forEach { quality ->
                                FilterChip(
                                    selected = uiState.selectedQuality == quality,
                                    onClick = { viewModel.onSelectQuality(quality) },
                                    label = { Text(quality.title) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        labelColor = Color.White.copy(alpha = 0.85f),
                                        selectedContainerColor = MaterialTheme.colorScheme.primary,
                                        selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                                    ),
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(WalloraDesignSystem.spacing.medium),
                        ) {
                            Button(
                                onClick = {
                                    viewModel.onDownloadWallpaper(screenWidthPx, screenHeightPx)
                                },
                                enabled = !uiState.isActionInProgress,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(WalloraDesignSystem.spacing.buttonHeightLarge),
                                shape = WalloraDesignSystem.shapes.button,
                            ) {
                                Icon(Icons.Default.Download, contentDescription = null)
                                Spacer(Modifier.size(WalloraDesignSystem.spacing.small))
                                Text("Download Wallpaper", fontWeight = FontWeight.SemiBold)
                            }

                            FilledTonalButton(
                                onClick = { showWallpaperSheet = true },
                                enabled = !uiState.isActionInProgress,
                                modifier = Modifier.height(WalloraDesignSystem.spacing.buttonHeightLarge),
                                shape = WalloraDesignSystem.shapes.button,
                            ) {
                                Icon(Icons.Default.Wallpaper, contentDescription = "Set Wallpaper")
                                Spacer(Modifier.size(WalloraDesignSystem.spacing.compact))
                                Text("Apply Now")
                            }
                        }
                    }
                }
            }

            if (uiState.isLoading && photo == null) {
                CircularProgressIndicator(
                    color = Color.White,
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(innerPadding),
                )
            }

            if (uiState.errorMessage != null && photo == null) {
                Column(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(WalloraDesignSystem.spacing.huge),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(WalloraDesignSystem.spacing.medium),
                ) {
                    Text(
                        text = uiState.errorMessage ?: "An error occurred.",
                        color = Color.White,
                    )
                    Button(onClick = viewModel::loadPhotoDetail) {
                        Text("Retry")
                    }
                }
            }

            if (uiState.isActionInProgress) {
                Surface(
                    color = WalloraDesignSystem.colors.overlayBackground,
                    shape = WalloraDesignSystem.shapes.card,
                    modifier = Modifier.align(Alignment.Center),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = WalloraDesignSystem.spacing.extraLarge, vertical = WalloraDesignSystem.spacing.large),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(WalloraDesignSystem.spacing.medium),
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(WalloraDesignSystem.spacing.huge), color = Color.White)
                        Text("Processing Wallora wallpaper...", color = Color.White)
                    }
                }
            }
        }
    }

    // Wallpaper application target selection sheet
    if (showWallpaperSheet) {
        ModalBottomSheet(
            onDismissRequest = { showWallpaperSheet = false },
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(bottom = WalloraDesignSystem.spacing.large),
            ) {
                Text(
                    text = "Set as Phone Wallpaper",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = WalloraDesignSystem.spacing.extraLarge, vertical = WalloraDesignSystem.spacing.medium),
                )

                ListItem(
                    headlineContent = { Text("Download and open in system wallpaper editor") },
                    supportingContent = { Text("Directly drag and zoom to crop the desired area.") },
                    leadingContent = { Icon(Icons.Default.CropFree, contentDescription = null) },
                    modifier = Modifier.clickable {
                        showWallpaperSheet = false
                        viewModel.onDownloadAndOpenSystemWallpaperCropper(screenWidthPx, screenHeightPx)
                    },
                )

                HorizontalDivider(modifier = Modifier.padding(vertical = WalloraDesignSystem.spacing.extraSmall))

                WallpaperTarget.entries.forEach { target ->
                    ListItem(
                        headlineContent = { Text("Apply directly to ${target.label}") },
                        leadingContent = { Icon(Icons.Default.Smartphone, contentDescription = null) },
                        modifier = Modifier.clickable {
                            showWallpaperSheet = false
                            viewModel.onApplyWallpaperDirect(target, screenWidthPx, screenHeightPx)
                        },
                    )
                }
            }
        }
    }

    // Bottom sheet prompting for sign in / social sign up when unauthenticated
    if (uiState.showAuthRequiredSheet) {
        ModalBottomSheet(
            onDismissRequest = viewModel::onDismissAuthRequiredSheet,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = WalloraDesignSystem.spacing.huge, vertical = WalloraDesignSystem.spacing.large),
                verticalArrangement = Arrangement.spacedBy(WalloraDesignSystem.spacing.medium),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(WalloraDesignSystem.spacing.medium),
                ) {
                    Icon(
                        imageVector = Icons.Default.LockPerson,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(WalloraDesignSystem.spacing.extraHuge),
                    )
                    Text(
                        text = "Account Authentication Required",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                    )
                }

                Text(
                    text = "Sign in with your registered ID/Password or social authentication (Google, Facebook, KakaoTalk, Unsplash OAuth) to automatically resume your wallpaper request.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                Button(
                    onClick = {
                        viewModel.onKeepPendingAndNavigateToAuth()
                        onNavigateToAuth("SIGN_IN")
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(WalloraDesignSystem.spacing.buttonHeight),
                    shape = WalloraDesignSystem.shapes.button,
                ) {
                    Text("Sign In with ID/Password or Social Account", fontWeight = FontWeight.Bold)
                }

                OutlinedButton(
                    onClick = {
                        viewModel.onKeepPendingAndNavigateToAuth()
                        onNavigateToAuth("SIGN_UP")
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(WalloraDesignSystem.spacing.buttonHeight),
                    shape = WalloraDesignSystem.shapes.button,
                ) {
                    Text("Sign Up with Google · Facebook · KakaoTalk")
                }

                Spacer(Modifier.height(WalloraDesignSystem.spacing.extraSmall))
            }
        }
    }
}

@Composable
private fun LockScreenClockPreviewOverlay() {
    val now by androidx.compose.runtime.produceState(java.time.LocalDateTime.now()) {
        while (true) {
            value = java.time.LocalDateTime.now()
            kotlinx.coroutines.delay(60_000L - System.currentTimeMillis() % 60_000L)
        }
    }
    val timeText = now.format(DateTimeFormatter.ofPattern("HH:mm"))
    val dateText = now.format(DateTimeFormatter.ofPattern("EEEE, MMMM d", Locale.ENGLISH))

    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = dateText,
            color = Color.White,
            style = MaterialTheme.typography.titleMedium,
        )
        Text(
            text = timeText,
            color = Color.White,
            fontSize = 76.sp,
            fontWeight = FontWeight.Light,
        )
    }
}
