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
    SIGN_IN("Sign In"),
    SIGN_UP("SNS · Unsplash Sign Up"),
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

    /** Execute ID / Password sign in */
    fun onSubmitIdPasswordSignIn() {
        val state = _uiState.value
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            signInWithIdPasswordUseCase(
                identifier = state.signInIdentifier,
                rawPassword = state.signInPassword,
            ).onSuccess { session ->
                _effect.send(AuthEffect.ShowMessage("Welcome ${session.displayName}!"))
                }.onFailure { e ->
                _effect.send(AuthEffect.ShowMessage(e.localizedMessage ?: "Sign-in failed."))
            }
            _uiState.update { it.copy(isLoading = false) }
        }
    }

    /** Submit SNS social auth + ID/Password sign up */
    fun onSubmitSignUp() {
        val state = _uiState.value
        if (state.signUpPassword != state.signUpPasswordConfirm) {
            viewModelScope.launch {
                _effect.send(AuthEffect.ShowMessage("Passwords do not match."))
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
                val socialNote = session.signUpSocialProvider?.let { " (${it.badgeText} linked)" }.orEmpty()
                _effect.send(
                    AuthEffect.ShowMessage(
                        "Registration completed$socialNote! You can now download and apply wallpapers."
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
                _effect.send(AuthEffect.ShowMessage(e.localizedMessage ?: "Sign-up failed."))
            }
            _uiState.update { it.copy(isLoading = false) }
        }
    }

    /**
     * Google / Facebook / KakaoTalk social button click handler
     * - forSignUpFormOnly == true: Perform social identity verification in Sign Up tab and auto-fill ID/PW form
     * - forSignUpFormOnly == false: Immediately sign in (or quick sign up) with social account in Sign In tab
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
                else -> _effect.send(AuthEffect.ShowMessage("This login method is not configured yet."))
            }
        }
    }

    fun onGoogleCancelled() {
        cancel()
        viewModelScope.launch { _effect.send(AuthEffect.ShowMessage("Failed to complete Google authentication. Please try again.")) }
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
                                        "${profile.provider.badgeText} sign-in successful! Connecting Unsplash OAuth account."
                                    )
                                )
                                _effect.send(AuthEffect.OpenCustomTab(unsplashUrl))
                            }
                        } else if (session.isAuthenticated) {
                            val unsplashInfo = if (session.isUnsplashBearerConnected) {
                                " (Unsplash account @${session.unsplashUsername} connected)"
                            } else ""
                            _effect.send(
                                AuthEffect.ShowMessage(
                                    "Welcome ${session.displayName}! Signed in with ${session.activeProvider.badgeText}!$unsplashInfo"
                                )
                            )
                        }
                    }
                }
                .onFailure { _effect.send(AuthEffect.ShowMessage("Social authentication failed or account already registered. Please check the Sign In tab.")) }
            _uiState.update { it.copy(isLoading = false) }
        }
    }

    fun onOpenUnsplashOfficialJoinWeb() {
        viewModelScope.launch {
            _effect.send(AuthEffect.OpenCustomTab(getOAuthConfigUseCase.unsplashJoinUrl()))
        }
    }
}
