package com.goforer.wallora.feature.setting

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import coil3.SingletonImageLoader
import com.goforer.wallora.core.domain.GetOAuthConfigurationUseCase
import com.goforer.wallora.core.domain.ManageBookmarksUseCase
import com.goforer.wallora.core.domain.ObserveAuthSessionUseCase
import com.goforer.wallora.core.domain.ObserveUserSettingsUseCase
import com.goforer.wallora.core.domain.SignOutUseCase
import com.goforer.wallora.core.domain.UpdateUserSettingsUseCase
import com.goforer.wallora.core.model.AuthProvider
import com.goforer.wallora.core.model.AuthSession
import com.goforer.wallora.core.model.AutoWallpaperInterval
import com.goforer.wallora.core.model.AutoWallpaperSource
import com.goforer.wallora.core.model.ThemeMode
import com.goforer.wallora.core.model.UserSettings
import com.goforer.wallora.core.model.WallpaperQuality
import com.goforer.wallora.core.model.WallpaperTarget
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale
import javax.inject.Inject

data class SettingUiState(
    val authSession: AuthSession = AuthSession(),
    val settings: UserSettings = UserSettings(),
    val bookmarkCount: Int = 0,
    val cacheSizeLabel: String = "Calculating...",
)

@HiltViewModel
class SettingViewModel @Inject constructor(
    @ApplicationContext private val appContext: Context,
    observeAuthSessionUseCase: ObserveAuthSessionUseCase,
    observeUserSettingsUseCase: ObserveUserSettingsUseCase,
    manageBookmarksUseCase: ManageBookmarksUseCase,
    private val updateUserSettingsUseCase: UpdateUserSettingsUseCase,
    private val getOAuthConfigUseCase: GetOAuthConfigurationUseCase,
    private val signOutUseCase: SignOutUseCase,
) : ViewModel() {

    private val cacheSizeFlow = MutableStateFlow("0.0 MB")

    private val _messageChannel = Channel<String>(Channel.BUFFERED)
    val messages = _messageChannel.receiveAsFlow()

    val uiState: StateFlow<SettingUiState> = combine(
        observeAuthSessionUseCase(),
        observeUserSettingsUseCase(),
        manageBookmarksUseCase.observeIds(),
        cacheSizeFlow,
    ) { authSession, settings, bookmarkedIds, cacheSize ->
        SettingUiState(
            authSession = authSession,
            settings = settings,
            bookmarkCount = bookmarkedIds.size,
            cacheSizeLabel = cacheSize,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = SettingUiState(),
    )

    init {
        refreshCacheSize()
    }

    fun getUnsplashOAuthAuthorizeUrl(): String? =
        getOAuthConfigUseCase.authorizeUrl(AuthProvider.UNSPLASH_OAUTH, owner = uiState.value.authSession.accountId)

    fun onSignOut() {
        viewModelScope.launch {
            signOutUseCase()
            _messageChannel.send("Signed out.")
        }
    }

    fun showInfoMessage(msg: String) {
        viewModelScope.launch { _messageChannel.send(msg) }
    }

    fun refreshCacheSize() {
        viewModelScope.launch {
            val bytes = withContext(Dispatchers.IO) {
                val dir = appContext.cacheDir.resolve("wallora_image_cache")
                calculateDirSize(dir)
            }
            val mb = bytes.toDouble() / (1024.0 * 1024.0)
            cacheSizeFlow.value = String.format(Locale.US, "%.1f MB", mb)
        }
    }

    fun onClearImageCache() {
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                val loader = SingletonImageLoader.get(appContext)
                loader.memoryCache?.clear()
                loader.diskCache?.clear()
            }
            refreshCacheSize()
            _messageChannel.send("Cleared image memory and disk cache.")
        }
    }

    fun onSelectThemeMode(mode: ThemeMode) {
        viewModelScope.launch { updateUserSettingsUseCase.updateThemeMode(mode) }
    }

    fun onToggleDynamicColor(enabled: Boolean) {
        viewModelScope.launch { updateUserSettingsUseCase.updateDynamicColor(enabled) }
    }

    fun onSelectDefaultQuality(quality: WallpaperQuality) {
        viewModelScope.launch { updateUserSettingsUseCase.updateDefaultQuality(quality) }
    }

    fun onSelectAutoInterval(interval: AutoWallpaperInterval) {
        if (!uiState.value.authSession.isAuthenticated && interval != AutoWallpaperInterval.OFF) {
            showInfoMessage("Please sign in to configure auto update.")
            return
        }
        viewModelScope.launch {
            updateUserSettingsUseCase.updateAutoWallpaperInterval(interval)
            val msg = if (interval == AutoWallpaperInterval.OFF) {
                "Auto wallpaper schedule disabled."
            } else {
                "Auto wallpaper update scheduled via WorkManager (${interval.label})."
            }
            _messageChannel.send(msg)
        }
    }

    fun onSelectAutoSource(source: AutoWallpaperSource) {
        viewModelScope.launch { updateUserSettingsUseCase.updateAutoWallpaperSource(source) }
    }

    fun onSelectAutoTarget(target: WallpaperTarget) {
        viewModelScope.launch { updateUserSettingsUseCase.updateAutoWallpaperTarget(target) }
    }

    fun onToggleAutoWifiOnly(wifiOnly: Boolean) {
        viewModelScope.launch { updateUserSettingsUseCase.updateAutoWallpaperWifiOnly(wifiOnly) }
    }

    fun onRunAutoWallpaperNow() {
        viewModelScope.launch {
            _messageChannel.send(if (updateUserSettingsUseCase.triggerInstantAutoWallpaper())
                "Update requested. It will run when network and battery conditions are met."
            else "Please sign in to change wallpaper.")
        }
    }

    private fun calculateDirSize(file: File): Long {
        if (!file.exists()) return 0L
        if (file.isFile) return file.length()
        return file.listFiles()?.sumOf { calculateDirSize(it) } ?: 0L
    }
}
