package com.goforer.wallora.feature.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.goforer.wallora.core.domain.GetOAuthConfigurationUseCase
import com.goforer.wallora.core.domain.ObserveAuthSessionUseCase
import com.goforer.wallora.core.domain.RegisterUnsplashAccountUseCase
import com.goforer.wallora.core.domain.SignInWithIdPasswordUseCase
import com.goforer.wallora.core.model.AuthProvider
import com.goforer.wallora.core.model.AuthSession
import com.goforer.wallora.core.model.SignUpRequest
import com.goforer.wallora.core.model.SocialSignUpProfile
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

enum class AuthTab(val title: String) {
    SIGN_IN("로그인"),
    SIGN_UP("SNS · Unsplash 회원가입"),
}

data class SocialDialogPrompt(
    val provider: AuthProvider,
    val forSignUpFormOnly: Boolean,
)

data class AuthUiState(
    val selectedTab: AuthTab = AuthTab.SIGN_IN,
    val isLoading: Boolean = false,
    // Sign-In fields
    val signInIdentifier: String = "",
    val signInPassword: String = "",
    // Sign-Up fields
    val verifiedSocialProfile: SocialSignUpProfile? = null,
    val signUpLoginId: String = "",
    val signUpEmail: String = "",
    val signUpDisplayName: String = "",
    val signUpPassword: String = "",
    val signUpPasswordConfirm: String = "",
    // Interactive Social Auth Sheet (when OAuth console keys aren't set yet)
    val socialDialogPrompt: SocialDialogPrompt? = null,
)

sealed interface AuthEffect {
    data class ShowMessage(val message: String) : AuthEffect
    data class OpenCustomTab(val url: String) : AuthEffect
    data class LaunchGoogleCredentialManager(
        val webClientId: String,
        val nonce: String,
        val forSignUpFormOnly: Boolean,
    ) : AuthEffect
}

@HiltViewModel
class AuthViewModel @Inject constructor(
    observeAuthSessionUseCase: ObserveAuthSessionUseCase,
    private val registerUnsplashAccountUseCase: RegisterUnsplashAccountUseCase,
    private val signInWithIdPasswordUseCase: SignInWithIdPasswordUseCase,
    private val getOAuthConfigUseCase: GetOAuthConfigurationUseCase,
) : ViewModel() {

    val authSession: StateFlow<AuthSession> = observeAuthSessionUseCase()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = AuthSession(),
        )

    private val _uiState = MutableStateFlow(AuthUiState())
    val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

    private val _effect = Channel<AuthEffect>(Channel.BUFFERED)
    val effect = _effect.receiveAsFlow()

    fun setInitialTab(tabName: String) {
        val tab = if (tabName.equals("SIGN_UP", ignoreCase = true)) {
            AuthTab.SIGN_UP
        } else {
            AuthTab.SIGN_IN
        }
        _uiState.update { if (it.verifiedSocialProfile != null) it else it.copy(selectedTab = tab) }
    }

    fun onSelectTab(tab: AuthTab) {
        _uiState.update { it.copy(selectedTab = tab) }
    }

    fun onSignInIdentifierChange(value: String) {
        _uiState.update { it.copy(signInIdentifier = value) }
    }

    fun onSignInPasswordChange(value: String) {
        _uiState.update { it.copy(signInPassword = value) }
    }

    fun onSignUpLoginIdChange(value: String) {
        _uiState.update { it.copy(signUpLoginId = value) }
    }

    fun onSignUpEmailChange(value: String) {
        _uiState.update { it.copy(signUpEmail = value) }
    }

    fun onSignUpDisplayNameChange(value: String) {
        _uiState.update { it.copy(signUpDisplayName = value) }
    }

    fun onSignUpPasswordChange(value: String) {
        _uiState.update { it.copy(signUpPassword = value) }
    }

    fun onSignUpPasswordConfirmChange(value: String) {
        _uiState.update { it.copy(signUpPasswordConfirm = value) }
    }

    fun onDismissSocialDialog() {
        _uiState.update { it.copy(socialDialogPrompt = null) }
    }

    /** ID / Password 로그인 실행 */
    fun onSubmitIdPasswordSignIn() {
        val state = _uiState.value
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            signInWithIdPasswordUseCase(
                identifier = state.signInIdentifier,
                rawPassword = state.signInPassword,
            ).onSuccess { session ->
                _effect.send(AuthEffect.ShowMessage("${session.displayName}님, 환영합니다!"))
                }.onFailure { e ->
                _effect.send(AuthEffect.ShowMessage(e.localizedMessage ?: "로그인에 실패했습니다."))
            }
            _uiState.update { it.copy(isLoading = false) }
        }
    }

    /** SNS 소셜 인증 + ID/Password 회원가입 제출 */
    fun onSubmitSignUp() {
        val state = _uiState.value
        if (state.signUpPassword != state.signUpPasswordConfirm) {
            viewModelScope.launch {
                _effect.send(AuthEffect.ShowMessage("비밀번호와 비밀번호 확인이 일치하지 않습니다."))
            }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            registerUnsplashAccountUseCase(
                SignUpRequest(
                    loginId = state.signUpLoginId,
                    rawPassword = state.signUpPassword,
                    email = state.signUpEmail,
                    displayName = state.signUpDisplayName,
                    verifiedSocialProfile = state.verifiedSocialProfile,
                )
            ).onSuccess { session ->
                val socialNote = session.signUpSocialProvider?.let { " (${it.badgeText} 연동)" }.orEmpty()
                _effect.send(
                    AuthEffect.ShowMessage(
                        "회원가입 완료$socialNote! 이제 배경화면 다운로드 및 적용이 가능합니다."
                    )
                )
                if (!session.isUnsplashBearerConnected && getOAuthConfigUseCase.hasLiveConfig(AuthProvider.UNSPLASH_OAUTH)) {
                    val unsplashUrl = getOAuthConfigUseCase.authorizeUrl(
                        provider = AuthProvider.UNSPLASH_OAUTH,
                        signup = false,
                        owner = session.accountId,
                    )
                    if (unsplashUrl != null) {
                        _effect.send(AuthEffect.OpenCustomTab(unsplashUrl))
                    }
                }
            }.onFailure { e ->
                _effect.send(AuthEffect.ShowMessage(e.localizedMessage ?: "회원가입에 실패했습니다."))
            }
            _uiState.update { it.copy(isLoading = false) }
        }
    }

    /**
     * Google / Facebook / 카카오톡 소셜 버튼 클릭 처리
     * - forSignUpFormOnly == true: 회원가입 탭에서 소셜 본인인증 수행 후 ID/PW 가입 폼 자동 채움
     * - forSignUpFormOnly == false: 로그인 탭에서 소셜 계정으로 즉시 로그인 (또는 간편 가입)
     */
    init {
        viewModelScope.launch {
            getOAuthConfigUseCase.verified.collect { profile ->
                if (profile != null) {
                    _uiState.update {
                        it.copy(selectedTab = AuthTab.SIGN_UP, verifiedSocialProfile = profile,
                            signUpEmail = profile.email, signUpDisplayName = profile.displayName,
                            signUpLoginId = profile.email.substringBefore("@").lowercase())
                    }
                }
            }
        }
    }

    fun cancel() = getOAuthConfigUseCase.cancel()

    fun onSocialButtonClicked(provider: AuthProvider, forSignUpFormOnly: Boolean) {
        if (_uiState.value.isLoading) return
        viewModelScope.launch {
            when {
                provider == AuthProvider.GOOGLE && getOAuthConfigUseCase.hasLiveConfig(provider) ->
                    _effect.send(AuthEffect.LaunchGoogleCredentialManager(
                        getOAuthConfigUseCase.googleWebClientId(), getOAuthConfigUseCase.challenge(forSignUpFormOnly), forSignUpFormOnly
                    ))
                getOAuthConfigUseCase.hasLiveConfig(provider) -> {
                    val url = getOAuthConfigUseCase.authorizeUrl(provider, forSignUpFormOnly)
                    if (url != null) _effect.send(AuthEffect.OpenCustomTab(url))
                }
                getOAuthConfigUseCase.demo && provider.isSocialProvider ->
                    _uiState.update { it.copy(socialDialogPrompt = SocialDialogPrompt(provider, forSignUpFormOnly)) }
                else -> _effect.send(AuthEffect.ShowMessage("이 로그인 수단은 아직 설정되지 않았습니다."))
            }
        }
    }

    fun onGoogleCancelled() {
        cancel()
        viewModelScope.launch { _effect.send(AuthEffect.ShowMessage("Google 인증을 완료하지 못했습니다. 다시 시도하세요.")) }
    }

    fun onSocialProfileVerified(profile: SocialSignUpProfile, forSignUpFormOnly: Boolean, nonce: String = "") {
        _uiState.update { it.copy(socialDialogPrompt = null, isLoading = true) }
        viewModelScope.launch {
            getOAuthConfigUseCase.verify(profile, forSignUpFormOnly, nonce)
                .onSuccess {
                    if (!forSignUpFormOnly) {
                        val session = authSession.value
                        if (session.isAuthenticated && !session.isUnsplashBearerConnected &&
                            getOAuthConfigUseCase.hasLiveConfig(AuthProvider.UNSPLASH_OAUTH)
                        ) {
                            val unsplashUrl = getOAuthConfigUseCase.authorizeUrl(
                                provider = AuthProvider.UNSPLASH_OAUTH,
                                signup = false,
                                owner = session.accountId,
                            )
                            if (unsplashUrl != null) {
                                _effect.send(
                                    AuthEffect.ShowMessage(
                                        "${profile.provider.badgeText} 로그인 성공! Unsplash OAuth 계정을 연동합니다."
                                    )
                                )
                                _effect.send(AuthEffect.OpenCustomTab(unsplashUrl))
                            }
                        } else if (session.isAuthenticated) {
                            val unsplashInfo = if (session.isUnsplashBearerConnected) {
                                " (Unsplash 계정 @${session.unsplashUsername} 연동 완료)"
                            } else ""
                            _effect.send(
                                AuthEffect.ShowMessage(
                                    "${session.displayName}님, ${session.activeProvider.badgeText} 소셜 로그인 성공!$unsplashInfo"
                                )
                            )
                        }
                    }
                }
                .onFailure { _effect.send(AuthEffect.ShowMessage("소셜 인증 실패 또는 기존 가입 계정입니다. 로그인 탭을 확인하세요.")) }
            _uiState.update { it.copy(isLoading = false) }
        }
    }

    fun onOpenUnsplashOfficialJoinWeb() {
        viewModelScope.launch {
            _effect.send(AuthEffect.OpenCustomTab(getOAuthConfigUseCase.unsplashJoinUrl()))
        }
    }
}
