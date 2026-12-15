package com.goforer.wallora.feature.common.detail

import android.graphics.Color as AndroidColor
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.goforer.wallora.core.common.ScreenSize
import com.goforer.wallora.core.domain.GetPhotoDetailUseCase
import com.goforer.wallora.core.model.Photo
import com.goforer.wallora.core.model.WallpaperRules
import com.goforer.wallora.feature.common.navigation.PhotoInfoDialogRoute
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import java.util.Locale
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

@HiltViewModel(assistedFactory = PhotoInfoDialogViewModel.Factory::class)
class PhotoInfoDialogViewModel @AssistedInject constructor(
    @Assisted private val route: PhotoInfoDialogRoute,
    getPhotoDetailUseCase: GetPhotoDetailUseCase,
) : ViewModel() {

    @AssistedFactory
    interface Factory {
        fun create(route: PhotoInfoDialogRoute): PhotoInfoDialogViewModel
    }

    val photo: StateFlow<Photo?> = getPhotoDetailUseCase(route.photoId)
        .map<Photo, Photo?> { it }
        .catch { emit(null) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = null,
        )
}

@Composable
fun PhotoInfoDialogContent(
    viewModel: PhotoInfoDialogViewModel,
    onDismiss: () -> Unit,
) {
    val photo by viewModel.photo.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val (screenWidthPx, screenHeightPx) = ScreenSize.current(context)

    PhotoInfoDialogCard(
        photo = photo,
        screenWidthPx = screenWidthPx,
        screenHeightPx = screenHeightPx,
        onDismiss = onDismiss,
    )
}

@Composable
fun PhotoInfoDialogCard(
    photo: Photo?,
    screenWidthPx: Int,
    screenHeightPx: Int,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier
            .padding(horizontal = 24.dp)
            .widthIn(max = 420.dp)
            .fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface,
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "배경화면 상세 스펙",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "상세 스펙 닫기",
                    )
                }
            }

            if (photo == null) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 24.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator()
                }
            } else {
                val swatchColor = remember(photo.colorHex) {
                    runCatching { Color(AndroidColor.parseColor(photo.colorHex)) }
                        .getOrDefault(Color(0xFF17304A))
                }
                val sampleFactor = remember(photo.width, photo.height, screenWidthPx, screenHeightPx) {
                    runCatching {
                        WallpaperRules.sample(photo.width, photo.height, screenWidthPx, screenHeightPx)
                    }.getOrDefault(1)
                }

                SpecRow(
                    label = "콘텐츠 출처",
                    value = if (photo.user.id == "studio") {
                        "Wallora Studio (오프라인 4K)"
                    } else {
                        "${photo.user.name} (@${photo.user.username})"
                    },
                )
                SpecRow(
                    label = "원본 해상도",
                    value = "${photo.resolutionLabel} (${if (photo.isPortraitWallpaperReady) "세로형" else "와이드"})",
                )
                SpecRow(
                    label = "종횡비 (W/H)",
                    value = String.format(Locale.US, "%.2f", photo.aspectRatio),
                )
                SpecRow(
                    label = "내 기기 화면",
                    value = "${screenWidthPx} × ${screenHeightPx} px (디코딩 1/${sampleFactor}x)",
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "대표 컬러",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(18.dp)
                                .clip(CircleShape)
                                .background(swatchColor)
                                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape),
                        )
                        Text(
                            text = photo.colorHex.uppercase(Locale.US),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium,
                        )
                    }
                }

                photo.cameraInfo?.takeIf { it.isNotBlank() }?.let { camera ->
                    SpecRow(label = "촬영 장비 (EXIF)", value = camera)
                }
                photo.locationName?.takeIf { it.isNotBlank() }?.let { location ->
                    SpecRow(label = "촬영 장소", value = location)
                }

                HorizontalDivider()

                Button(
                    onClick = onDismiss,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                ) {
                    Text("확인", fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
private fun SpecRow(
    label: String,
    value: String,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.size(12.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
        )
    }
}
