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
                            "${session.displayName}님, ${session.activeProvider.badgeText} 로그인 & Unsplash 계정(@${session.unsplashUsername}) 연동 완료!"
                        session.isAuthenticated ->
                            "${session.displayName}님, ${session.activeProvider.badgeText} 로그인 완료!"
                        else ->
                            "소셜 인증 완료 · 로그인 ID와 비밀번호를 설정하세요."
                    }
                    _oauthEvent.send(message)
                }
                .onFailure { err ->
                    _oauthEvent.send("계정 인증이 취소되었거나 만료되었습니다. 다시 시도하세요.")
                }
        }
    }
}
