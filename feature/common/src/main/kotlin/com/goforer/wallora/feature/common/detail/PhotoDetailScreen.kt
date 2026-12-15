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
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import coil3.compose.LocalPlatformContext
import coil3.request.ImageRequest
import coil3.request.crossfade
import com.goforer.wallora.core.model.WallpaperQuality
import com.goforer.wallora.core.model.WallpaperTarget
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
        val msg = if (result.resultCode == android.app.Activity.RESULT_OK) "시스템 편집을 마쳤습니다."
            else "편집이 취소되었거나 적용 여부를 확인할 수 없습니다."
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
                        runCatching { cropLauncher.launch(Intent.createChooser(fallback, "배경화면으로 설정")) }
                            .onFailure { snackbarHostState.showSnackbar("이 기기에 지원되는 편집기가 없습니다.") }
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

                if (failed.value) Text("원본을 열 수 없습니다. 연결 상태를 확인하세요.", color = Color.White, modifier = Modifier.align(Alignment.Center))
                // 상단 컨트롤 바
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Surface(
                        color = Color.Black.copy(alpha = 0.55f),
                        shape = CircleShape,
                    ) {
                        IconButton(onClick = onBackClick) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "뒤로가기",
                                tint = Color.White,
                            )
                        }
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Surface(
                            color = Color.Black.copy(alpha = 0.55f),
                            shape = RoundedCornerShape(24.dp),
                        ) {
                            Row(
                                modifier = Modifier
                                    .clickable(onClick = viewModel::onToggleLockScreenPreview)
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(
                                    imageVector = if (uiState.isLockScreenPreviewMode) {
                                        Icons.Default.VisibilityOff
                                    } else {
                                        Icons.Default.Visibility
                                    },
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp),
                                )
                                Text(
                                    text = if (uiState.isLockScreenPreviewMode) "미리보기 종료" else "잠금화면",
                                    color = Color.White,
                                    style = MaterialTheme.typography.labelLarge,
                                )
                            }
                        }

                        Surface(
                            color = Color.Black.copy(alpha = 0.55f),
                            shape = CircleShape,
                        ) {
                            IconButton(onClick = { onOpenPhotoInfoClick(photo.id) }) {
                                Icon(
                                    imageVector = Icons.Outlined.Info,
                                    contentDescription = "배경화면 상세 스펙",
                                    tint = Color.White,
                                )
                            }
                        }

                        Surface(
                            color = Color.Black.copy(alpha = 0.55f),
                            shape = CircleShape,
                        ) {
                            IconButton(onClick = viewModel::onToggleBookmark) {
                                Icon(
                                    imageVector = if (uiState.isBookmarked) {
                                        Icons.Default.Bookmark
                                    } else {
                                        Icons.Default.BookmarkBorder
                                    },
                                    contentDescription = "보관함 저장",
                                    tint = if (uiState.isBookmarked) Color(0xFFFFD166) else Color.White,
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
                        .padding(top = 84.dp),
                ) {
                    LockScreenClockPreviewOverlay()
                }

                // 하단 메타데이터 + 계정 인증 상태 배지 + 화질 선택 + 다운로드 & 배경화면 적용 패널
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
                                        Color.Black.copy(alpha = 0.85f),
                                        Color.Black.copy(alpha = 0.96f),
                                    )
                                )
                            )
                            .navigationBarsPadding()
                            .padding(horizontal = 20.dp, vertical = 20.dp),
                        verticalArrangement = Arrangement.spacedBy(11.dp),
                    ) {
                        // 현재 인증 상태 배지
                        Surface(
                            color = if (uiState.authSession.isAuthenticated) {
                                Color(0xFF1B4332).copy(alpha = 0.9f)
                            } else {
                                Color.White.copy(alpha = 0.16f)
                            },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.clickable {
                                if (!uiState.authSession.isAuthenticated) {
                                    onNavigateToAuth("SIGN_IN")
                                }
                            },
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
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
                                        Color(0xFFFFD166)
                                    },
                                    modifier = Modifier.size(15.dp),
                                )
                                Text(
                                    text = if (uiState.authSession.isAuthenticated) {
                                        "인증됨: ${uiState.authSession.userSummaryLabel}"
                                    } else {
                                        "다운로드·배경화면 변경을 위해 로그인 필요 (탭하여 로그인)"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White,
                                )
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(enabled = photo.user.id != "studio") {
                                    val url = "https://unsplash.com/@" + Uri.encode(photo.user.username) +
                                        "?utm_source=wallora&utm_medium=referral"
                                    runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
                                }
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primaryContainer,
                                modifier = Modifier.size(38.dp)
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
                                append("원본 ${photo.resolutionLabel}")
                                append(" • 내 기기 ${screenWidthPx}×${screenHeightPx}")
                                photo.locationName?.let { append(" • $it") }
                                photo.cameraInfo?.let { append(" • $it") }
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.78f),
                        )

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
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
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Button(
                                onClick = {
                                    viewModel.onDownloadWallpaper(screenWidthPx, screenHeightPx)
                                },
                                enabled = !uiState.isActionInProgress,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(52.dp),
                                shape = RoundedCornerShape(14.dp),
                            ) {
                                Icon(Icons.Default.Download, contentDescription = null)
                                Spacer(Modifier.size(8.dp))
                                Text("배경화면 다운로드", fontWeight = FontWeight.SemiBold)
                            }

                            FilledTonalButton(
                                onClick = { showWallpaperSheet = true },
                                enabled = !uiState.isActionInProgress,
                                modifier = Modifier.height(52.dp),
                                shape = RoundedCornerShape(14.dp),
                            ) {
                                Icon(Icons.Default.Wallpaper, contentDescription = "배경화면 설정")
                                Spacer(Modifier.size(6.dp))
                                Text("바로 적용")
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
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(
                        text = uiState.errorMessage ?: "오류가 발생했습니다.",
                        color = Color.White,
                    )
                    Button(onClick = viewModel::loadPhotoDetail) {
                        Text("다시 시도")
                    }
                }
            }

            if (uiState.isActionInProgress) {
                Surface(
                    color = Color.Black.copy(alpha = 0.65f),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.align(Alignment.Center),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(24.dp), color = Color.White)
                        Text("Wallora 배경화면 처리 중...", color = Color.White)
                    }
                }
            }
        }
    }

    // 배경화면 적용 위치 선택 시트
    if (showWallpaperSheet) {
        ModalBottomSheet(
            onDismissRequest = { showWallpaperSheet = false },
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(bottom = 16.dp),
            ) {
                Text(
                    text = "휴대폰 배경화면으로 설정",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
                )

                ListItem(
                    headlineContent = { Text("다운로드 후 시스템 배경화면 편집기로 열기") },
                    supportingContent = { Text("원하는 영역을 직접 드래그·확대하여 크롭할 수 있습니다.") },
                    leadingContent = { Icon(Icons.Default.CropFree, contentDescription = null) },
                    modifier = Modifier.clickable {
                        showWallpaperSheet = false
                        viewModel.onDownloadAndOpenSystemWallpaperCropper(screenWidthPx, screenHeightPx)
                    },
                )

                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))

                WallpaperTarget.entries.forEach { target ->
                    ListItem(
                        headlineContent = { Text("${target.label}에 즉시 적용") },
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

    // 미로그인 시 로그인/SNS 회원가입 요청 바텀시트 (인증 직후 선택한 다운로드/배경화면 변경 자동 재개)
    if (uiState.showAuthRequiredSheet) {
        ModalBottomSheet(
            onDismissRequest = viewModel::onDismissAuthRequiredSheet,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 24.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(
                        imageVector = Icons.Default.LockPerson,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(28.dp),
                    )
                    Text(
                        text = "계정 인증 후 이용 가능합니다",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                    )
                }

                Text(
                    text = "회원가입한 ID/Password 또는 가입 시 사용한 SNS 소셜 인증(Google, Facebook, 카카오톡, Unsplash OAuth)으로 로그인하면 방금 요청하신 배경화면 다운로드·휴대폰 적용이 즉시 자동으로 실행됩니다.",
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
                        .height(50.dp),
                    shape = RoundedCornerShape(14.dp),
                ) {
                    Text("ID/비밀번호 또는 소셜 계정으로 로그인", fontWeight = FontWeight.Bold)
                }

                OutlinedButton(
                    onClick = {
                        viewModel.onKeepPendingAndNavigateToAuth()
                        onNavigateToAuth("SIGN_UP")
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp),
                    shape = RoundedCornerShape(14.dp),
                ) {
                    Text("구글 · Facebook · 카카오톡 인증으로 회원가입")
                }

                Spacer(Modifier.height(4.dp))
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
    val dateText = now.format(DateTimeFormatter.ofPattern("M월 d일 EEEE", Locale.KOREAN))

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
