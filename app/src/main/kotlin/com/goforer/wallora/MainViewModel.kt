package com.goforer.wallora

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.goforer.wallora.core.domain.HandleOAuthCallbackUseCase
import com.goforer.wallora.core.domain.ObserveUserSettingsUseCase
import com.goforer.wallora.core.model.UserSettings
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class MainViewModel @Inject constructor(
    observeUserSettingsUseCase: ObserveUserSettingsUseCase,
    private val handleOAuthCallbackUseCase: HandleOAuthCallbackUseCase,
) : ViewModel() {

    val userSettings: StateFlow<UserSettings> = observeUserSettingsUseCase()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = UserSettings(),
        )

    private val _oauthEvent = Channel<String>(Channel.BUFFERED)
    val oauthEvent = _oauthEvent.receiveAsFlow()

    fun processIncomingDeepLink(uri: Uri?) {
        if (uri == null || uri.scheme != "wallora" || uri.host != "oauth") return
        viewModelScope.launch {
            handleOAuthCallbackUseCase(uri)
                .onSuccess { session ->
                    val message = when {
                        session.isAuthenticated && session.isUnsplashBearerConnected ->
                            "Welcome ${session.displayName}! Signed in with ${session.activeProvider.badgeText} & Unsplash account (@${session.unsplashUsername}) connected!"
                        session.isAuthenticated ->
                            "Welcome ${session.displayName}! Signed in with ${session.activeProvider.badgeText}!"
                        else ->
                            "Social authentication completed. Please set your login ID and password."
                    }
                    _oauthEvent.send(message)
                }
                .onFailure { err ->
                    _oauthEvent.send("Account authentication was canceled or expired. Please try again.")
                }
        }
    }
}
