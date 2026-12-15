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
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.goforer.wallora.core.model.AutoWallpaperInterval
import com.goforer.wallora.core.model.AutoWallpaperSource
import com.goforer.wallora.core.model.ThemeMode
import com.goforer.wallora.core.model.WallpaperQuality
import com.goforer.wallora.core.model.WallpaperTarget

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
                        text = "계정 및 배경화면 설정",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                    )
                },
                actions = {
                    TextButton(onClick = onOpenNotificationsClick) {
                        Icon(Icons.Default.History, contentDescription = null)
                        Spacer(Modifier.size(4.dp))
                        Text("변경 이력")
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
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // 0. 계정 및 SNS / Unsplash 인증 관리 섹션
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                    ),
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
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
                                text = "계정 및 Unsplash · SNS 소셜 인증",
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
                                    append("현재 로그인 수단: ${authSession.activeProvider.label}")
                                    authSession.signUpSocialProvider?.let {
                                        append("\n가입 연동 SNS: ${it.badgeText}")
                                    }
                                    append("\n이메일: ${authSession.email}")
                                    append(
                                        if (authSession.isUnsplashBearerConnected) {
                                            "\nUnsplash 공식 OAuth Bearer 토큰: 연결됨 (@${authSession.unsplashUsername})"
                                        } else {
                                            "\n배경화면 다운로드 & 휴대폰 적용 권한: 활성화됨"
                                        }
                                    )
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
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
                                                    "현재 빌드에서는 Unsplash 계정 연결을 사용할 수 없습니다."
                                                )
                                            }
                                        },
                                        modifier = Modifier.weight(1f),
                                    ) {
                                        Icon(Icons.Default.Link, contentDescription = null)
                                        Spacer(Modifier.size(6.dp))
                                        Text("공식 OAuth 연결")
                                    }
                                }

                                OutlinedButton(
                                    onClick = viewModel::onSignOut,
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null)
                                    Spacer(Modifier.size(6.dp))
                                    Text("로그아웃")
                                }
                            }
                        } else {
                            Text(
                                text = "현재 비로그인 상태입니다. 구글·Facebook·카카오톡 소셜 인증으로 가입하거나 ID/비밀번호로 로그인하면 모든 배경화면을 다운로드하고 휴대폰에 적용할 수 있습니다.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Button(
                                    onClick = { onNavigateToAuth("SIGN_IN") },
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Text("로그인")
                                }
                                OutlinedButton(
                                    onClick = { onNavigateToAuth("SIGN_UP") },
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Text("SNS 회원가입")
                                }
                            }
                        }
                    }
                }
            }

            // 1. WorkManager 기반 자동 배경화면 스케줄러 섹션
            item {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Default.AutoAwesome,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                            )
                            Text(
                                text = "자동 배경화면 주기 변경 (WorkManager)",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                            )
                        }

                        Text(
                            text = "변경 주기",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                        )

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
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
                            text = "자동 변경 사진 출처 (현재 보관함 ${uiState.bookmarkCount}장)",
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
                            text = "적용할 화면",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                        )

                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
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
                                    text = "비과금 네트워크에서만 변경 (Wi-Fi 등)",
                                    style = MaterialTheme.typography.bodyLarge,
                                )
                                Text(
                                    text = "모바일 데이터 소모를 방지합니다.",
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
                            Spacer(Modifier.size(6.dp))
                            Text("지금 즉시 배경화면 랜덤 변경하기")
                        }
                    }
                }
            }

            // 2. 기본 다운로드 화질 설정
            item {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Default.HighQuality,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                            )
                            Text(
                                text = "기본 배경화면 다운로드 화질",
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

            // 3. 테마 및 캐시 관리 섹션
            item {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Default.Palette,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                            )
                            Text(
                                text = "화면 테마 및 저장공간",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                            )
                        }

                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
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
                                    Text("Material You 다이내믹 컬러")
                                    Text(
                                        text = "현재 휴대폰 배경화면 색상에 맞춰 앱 테마 색상을 동기화합니다.",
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
                                text = "이미지 캐시 용량: ${uiState.cacheSizeLabel}",
                                style = MaterialTheme.typography.bodyLarge,
                            )
                            Text(
                                text = "다운로드한 갤러리 사진(Pictures/Wallora)은 삭제되지 않습니다.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }

                        OutlinedButton(
                            onClick = viewModel::onClearImageCache,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Icon(Icons.Default.CleaningServices, contentDescription = null)
                            Spacer(Modifier.size(6.dp))
                            Text("이미지 캐시 비우기")
                        }
                    }
                }
            }
        }
    }
}
