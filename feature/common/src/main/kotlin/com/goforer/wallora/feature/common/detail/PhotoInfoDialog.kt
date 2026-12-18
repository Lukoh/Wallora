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
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.goforer.wallora.core.common.ScreenSize
import com.goforer.wallora.core.domain.GetPhotoDetailUseCase
import com.goforer.wallora.core.model.Photo
import com.goforer.wallora.core.model.WallpaperRules
import com.goforer.wallora.core.ui.theme.WalloraDesignSystem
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
            .padding(horizontal = WalloraDesignSystem.spacing.huge)
            .widthIn(max = WalloraDesignSystem.spacing.dialogMaxWidth)
            .fillMaxWidth(),
        shape = WalloraDesignSystem.shapes.heroCard,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface,
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = WalloraDesignSystem.spacing.small),
    ) {
        Column(
            modifier = Modifier.padding(WalloraDesignSystem.spacing.extraLarge),
            verticalArrangement = Arrangement.spacedBy(WalloraDesignSystem.spacing.medium),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Wallpaper Specifications",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Close specifications",
                    )
                }
            }

            if (photo == null) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = WalloraDesignSystem.spacing.huge),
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
                    label = "Content Source",
                    value = if (photo.user.id == "studio") {
                        "Wallora Studio (Offline 4K)"
                    } else {
                        "${photo.user.name} (@${photo.user.username})"
                    },
                )
                SpecRow(
                    label = "Original Resolution",
                    value = "${photo.resolutionLabel} (${if (photo.isPortraitWallpaperReady) "Portrait" else "Wide"})",
                )
                SpecRow(
                    label = "Aspect Ratio (W/H)",
                    value = String.format(Locale.US, "%.2f", photo.aspectRatio),
                )
                SpecRow(
                    label = "Device Screen",
                    value = "${screenWidthPx} × ${screenHeightPx} px (Decoded 1/${sampleFactor}x)",
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Dominant Color",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(WalloraDesignSystem.spacing.small),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(WalloraDesignSystem.spacing.iconMedium)
                                .clip(WalloraDesignSystem.shapes.pill)
                                .background(swatchColor)
                                .border(WalloraDesignSystem.spacing.borderThin, MaterialTheme.colorScheme.outlineVariant, CircleShape),
                        )
                        Text(
                            text = photo.colorHex.uppercase(Locale.US),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium,
                        )
                    }
                }

                photo.cameraInfo?.takeIf { it.isNotBlank() }?.let { camera ->
                    SpecRow(label = "Camera (EXIF)", value = camera)
                }
                photo.locationName?.takeIf { it.isNotBlank() }?.let { location ->
                    SpecRow(label = "Location", value = location)
                }

                HorizontalDivider()

                Button(
                    onClick = onDismiss,
                    modifier = Modifier.fillMaxWidth(),
                    shape = WalloraDesignSystem.shapes.button,
                ) {
                    Text("Confirm", fontWeight = FontWeight.SemiBold)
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
        Spacer(Modifier.size(WalloraDesignSystem.spacing.medium))
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
        )
    }
}
