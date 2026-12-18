package com.goforer.wallora.feature.common.detail

import android.net.Uri
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.goforer.wallora.core.domain.ApplyPhoneWallpaperUseCase
import com.goforer.wallora.core.domain.DownloadWallpaperUseCase
import com.goforer.wallora.core.domain.GetPhotoDetailUseCase
import com.goforer.wallora.core.domain.ManageBookmarksUseCase
import com.goforer.wallora.core.domain.ObserveAuthSessionUseCase
import com.goforer.wallora.core.domain.ObserveUserSettingsUseCase
import com.goforer.wallora.core.model.AuthSession
import com.goforer.wallora.core.model.Photo
import com.goforer.wallora.core.model.WallpaperQuality
import com.goforer.wallora.core.model.WallpaperTarget
import com.goforer.wallora.feature.common.navigation.PhotoDetailRoute
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

sealed interface PendingWallpaperAction {
    data class Download(val widthPx: Int, val heightPx: Int) : PendingWallpaperAction
    data class OpenSystemCropper(val widthPx: Int, val heightPx: Int) : PendingWallpaperAction
    data class ApplyDirect(
        val target: WallpaperTarget,
        val widthPx: Int,
        val heightPx: Int,
    ) : PendingWallpaperAction
}

data class PhotoDetailUiState(
    val isLoading: Boolean = true,
    val photo: Photo? = null,
    val isBookmarked: Boolean = false,
    val authSession: AuthSession = AuthSession(),
    val showAuthRequiredSheet: Boolean = false,
    val errorMessage: String? = null,
    val selectedQuality: WallpaperQuality = WallpaperQuality.DEVICE_PORTRAIT_FIT,
    val isLockScreenPreviewMode: Boolean = false,
    val isActionInProgress: Boolean = false,
)

sealed interface PhotoDetailEffect {
    data class ShowMessage(val message: String) : PhotoDetailEffect
    data class LaunchSystemWallpaperCropper(val contentUri: Uri) : PhotoDetailEffect
}

@HiltViewModel(assistedFactory = PhotoDetailViewModel.Factory::class)
class PhotoDetailViewModel @AssistedInject constructor(
    @Assisted private val route: PhotoDetailRoute,
    private val savedStateHandle: SavedStateHandle,
    private val getPhotoDetailUseCase: GetPhotoDetailUseCase,
    private val manageBookmarksUseCase: ManageBookmarksUseCase,
    private val observeAuthSessionUseCase: ObserveAuthSessionUseCase,
    private val observeUserSettingsUseCase: ObserveUserSettingsUseCase,
    private val downloadWallpaperUseCase: DownloadWallpaperUseCase,
    private val applyPhoneWallpaperUseCase: ApplyPhoneWallpaperUseCase,
) : ViewModel() {

    @AssistedFactory
    interface Factory {
        fun create(route: PhotoDetailRoute): PhotoDetailViewModel
    }

    private val _uiState = MutableStateFlow(PhotoDetailUiState())
    val uiState: StateFlow<PhotoDetailUiState> = _uiState.asStateFlow()

    private val _effect = Channel<PhotoDetailEffect>(Channel.BUFFERED)
    val effect = _effect.receiveAsFlow()

    private var pendingAction: PendingWallpaperAction?
        get() {
            val w = savedStateHandle.get<Int>("pw") ?: return null
            val h = savedStateHandle.get<Int>("ph") ?: return null
            return when (savedStateHandle.get<String>("pending")) {
                "download" -> PendingWallpaperAction.Download(w, h)
                "crop" -> PendingWallpaperAction.OpenSystemCropper(w, h)
                "apply" -> PendingWallpaperAction.ApplyDirect(
                    WallpaperTarget.valueOf(savedStateHandle.get<String>("pt") ?: return null), w, h
                )
                else -> null
            }
        }
        set(action) {
            if (action == null) {
                listOf("pw", "ph", "pt", "pq", "pending", "confirmed").forEach {
                    savedStateHandle.remove<Any>(it)
                }
                return
            }
            val (type, w, h) = when (action) {
                is PendingWallpaperAction.Download -> Triple("download", action.widthPx, action.heightPx)
                is PendingWallpaperAction.OpenSystemCropper -> Triple("crop", action.widthPx, action.heightPx)
                is PendingWallpaperAction.ApplyDirect -> {
                    savedStateHandle["pt"] = action.target.name
                    Triple("apply", action.widthPx, action.heightPx)
                }
            }
            savedStateHandle["pw"] = w
            savedStateHandle["ph"] = h
            savedStateHandle["pq"] = _uiState.value.selectedQuality.name
            savedStateHandle["pending"] = type
        }

    fun onAuthReturn(success: Boolean) {
        if (!success) return onDismissAuthRequiredSheet()
        if (pendingAction != null) savedStateHandle["confirmed"] = true
        resumeIfReady()
    }

    private fun resumeIfReady() {
        val state = _uiState.value
        val action = pendingAction ?: return
        if (savedStateHandle.get<Boolean>("confirmed") != true ||
            state.photo == null ||
            !state.authSession.isAuthenticated
        ) return
        val quality = savedStateHandle.get<String>("pq")?.let { WallpaperQuality.valueOf(it) }
            ?: state.selectedQuality
        pendingAction = null
        onSelectQuality(quality)
        when (action) {
            is PendingWallpaperAction.Download -> executeDownload(action.widthPx, action.heightPx)
            is PendingWallpaperAction.OpenSystemCropper -> executeOpenSystemCropper(action.widthPx, action.heightPx)
            is PendingWallpaperAction.ApplyDirect -> executeApplyDirect(action.target, action.widthPx, action.heightPx)
        }
    }

    init {
        syncDefaultQualityFromSettings()
        observeBookmarkState()
        observeAuthSessionAndResumePendingAction()
        loadPhotoDetail()
    }

    private fun syncDefaultQualityFromSettings() {
        viewModelScope.launch {
            val defaultQuality = observeUserSettingsUseCase().first().defaultQuality
            val choice = savedStateHandle.get<String>("choice")?.let { WallpaperQuality.valueOf(it) }
            _uiState.update { it.copy(selectedQuality = choice ?: defaultQuality) }
        }
    }

    private fun observeBookmarkState() {
        viewModelScope.launch {
            manageBookmarksUseCase.observeIsBookmarked(route.photoId).collect { saved ->
                _uiState.update { it.copy(isBookmarked = saved) }
            }
        }
    }

    /**
     * Automatically resumes pending download/apply actions after returning from sign in/sign up.
     */
    private fun observeAuthSessionAndResumePendingAction() {
        viewModelScope.launch {
            observeAuthSessionUseCase().collect { session ->
                _uiState.update {
                    it.copy(
                        authSession = session,
                        showAuthRequiredSheet = if (session.isAuthenticated) false else it.showAuthRequiredSheet,
                    )
                }
                resumeIfReady()
            }
        }
    }

    fun loadPhotoDetail() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            getPhotoDetailUseCase(route.photoId)
                .catch { e ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = e.localizedMessage ?: "Unable to load detail information.",
                        )
                    }
                }
                .collect { photo ->
                    _uiState.update {
                        it.copy(isLoading = false, photo = photo, errorMessage = null)
                    }
                    resumeIfReady()
                }
        }
    }

    fun onDismissAuthRequiredSheet() {
        pendingAction = null
        _uiState.update { it.copy(showAuthRequiredSheet = false) }
    }

    fun onKeepPendingAndNavigateToAuth() {
        _uiState.update { it.copy(showAuthRequiredSheet = false) }
    }

    fun onToggleBookmark() {
        val currentPhoto = _uiState.value.photo ?: return
        viewModelScope.launch {
            val saved = manageBookmarksUseCase.toggle(currentPhoto)
            val msg = if (saved) "Added wallpaper to archive." else "Removed from archive."
            _effect.send(PhotoDetailEffect.ShowMessage(msg))
        }
    }

    fun onSelectQuality(quality: WallpaperQuality) {
        savedStateHandle["choice"] = quality.name
        _uiState.update { it.copy(selectedQuality = quality) }
    }

    fun onToggleLockScreenPreview() {
        _uiState.update { it.copy(isLockScreenPreviewMode = !it.isLockScreenPreviewMode) }
    }

    fun onDownloadWallpaper(screenWidthPx: Int, screenHeightPx: Int) {
        if (_uiState.value.isActionInProgress) return
        if (!_uiState.value.authSession.isAuthenticated) {
            pendingAction = PendingWallpaperAction.Download(screenWidthPx, screenHeightPx)
            _uiState.update { it.copy(showAuthRequiredSheet = true) }
            return
        }
        executeDownload(screenWidthPx, screenHeightPx)
    }

    fun onDownloadAndOpenSystemWallpaperCropper(screenWidthPx: Int, screenHeightPx: Int) {
        if (_uiState.value.isActionInProgress) return
        if (!_uiState.value.authSession.isAuthenticated) {
            pendingAction = PendingWallpaperAction.OpenSystemCropper(screenWidthPx, screenHeightPx)
            _uiState.update { it.copy(showAuthRequiredSheet = true) }
            return
        }
        executeOpenSystemCropper(screenWidthPx, screenHeightPx)
    }

    fun onApplyWallpaperDirect(
        target: WallpaperTarget,
        screenWidthPx: Int,
        screenHeightPx: Int,
    ) {
        if (_uiState.value.isActionInProgress) return
        if (!_uiState.value.authSession.isAuthenticated) {
            pendingAction = PendingWallpaperAction.ApplyDirect(target, screenWidthPx, screenHeightPx)
            _uiState.update { it.copy(showAuthRequiredSheet = true) }
            return
        }
        executeApplyDirect(target, screenWidthPx, screenHeightPx)
    }

    private fun executeDownload(screenWidthPx: Int, screenHeightPx: Int) {
        val currentPhoto = _uiState.value.photo ?: return
        val quality = _uiState.value.selectedQuality
        val accountLabel = _uiState.value.authSession.userSummaryLabel

        viewModelScope.launch {
            _uiState.update { it.copy(isActionInProgress = true) }
            downloadWallpaperUseCase.enqueueDownload(
                photo = currentPhoto,
                quality = quality,
                screenWidthPx = screenWidthPx,
                screenHeightPx = screenHeightPx,
            ).onSuccess {
                _effect.send(
                    PhotoDetailEffect.ShowMessage(
                        if (it == 0L) "Saved to Pictures/Wallora." else "[$accountLabel] Download requested to system."
                    )
                )
            }.onFailure { e ->
                _effect.send(PhotoDetailEffect.ShowMessage("Download failed: ${e.localizedMessage}"))
            }
            _uiState.update { it.copy(isActionInProgress = false) }
        }
    }

    private fun executeOpenSystemCropper(screenWidthPx: Int, screenHeightPx: Int) {
        val currentPhoto = _uiState.value.photo ?: return
        val quality = _uiState.value.selectedQuality

        viewModelScope.launch {
            _uiState.update { it.copy(isActionInProgress = true) }
            downloadWallpaperUseCase.saveForSystemCrop(
                photo = currentPhoto,
                quality = quality,
                screenWidthPx = screenWidthPx,
                screenHeightPx = screenHeightPx,
            ).onSuccess { uri ->
                _effect.send(PhotoDetailEffect.LaunchSystemWallpaperCropper(uri))
            }.onFailure { e ->
                _effect.send(PhotoDetailEffect.ShowMessage("Failed to save file: ${e.localizedMessage}"))
            }
            _uiState.update { it.copy(isActionInProgress = false) }
        }
    }

    private fun executeApplyDirect(
        target: WallpaperTarget,
        screenWidthPx: Int,
        screenHeightPx: Int,
    ) {
        val currentPhoto = _uiState.value.photo ?: return
        val accountLabel = _uiState.value.authSession.userSummaryLabel

        viewModelScope.launch {
            _uiState.update { it.copy(isActionInProgress = true) }
            applyPhoneWallpaperUseCase(
                photo = currentPhoto,
                target = target,
                screenWidthPx = screenWidthPx,
                screenHeightPx = screenHeightPx,
            ).onSuccess {
                _effect.send(
                    PhotoDetailEffect.ShowMessage(
                        "[$accountLabel] Wallpaper update for ${target.label} completed!"
                    )
                )
            }.onFailure { e ->
                _effect.send(
                    PhotoDetailEffect.ShowMessage("Failed to set wallpaper: ${e.localizedMessage}")
                )
            }
            _uiState.update { it.copy(isActionInProgress = false) }
        }
    }
}
