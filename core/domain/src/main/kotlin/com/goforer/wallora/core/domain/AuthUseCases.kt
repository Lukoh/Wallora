package com.goforer.wallora.core.domain

import android.net.Uri
import com.goforer.wallora.core.data.repository.AuthRepository
import com.goforer.wallora.core.model.AuthProvider
import com.goforer.wallora.core.model.AuthSession
import com.goforer.wallora.core.model.SignUpRequest
import com.goforer.wallora.core.model.SocialSignUpProfile
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

class ObserveAuthSessionUseCase @Inject constructor(
    private val authRepository: AuthRepository,
) {
    operator fun invoke(): Flow<AuthSession> = authRepository.authSession
}

class RegisterUnsplashAccountUseCase @Inject constructor(
    private val authRepository: AuthRepository,
) {
    suspend operator fun invoke(request: SignUpRequest): Result<AuthSession> =
        authRepository.registerAccount(request)
}

class SignInWithIdPasswordUseCase @Inject constructor(
    private val authRepository: AuthRepository,
) {
    suspend operator fun invoke(identifier: String, rawPassword: String): Result<AuthSession> =
        authRepository.signInWithIdPassword(identifier = identifier, rawPassword = rawPassword)
}

class SignInWithSocialUseCase @Inject constructor(
    private val authRepository: AuthRepository,
) {
    suspend operator fun invoke(
        profile: SocialSignUpProfile,
        autoCreateIfNotFound: Boolean = true,
    ): Result<AuthSession> = authRepository.signInWithSocialProfile(
        profile = profile,
        autoCreateIfNotFound = autoCreateIfNotFound,
    )
}

class HandleOAuthCallbackUseCase @Inject constructor(
    private val authRepository: AuthRepository,
) {
    suspend operator fun invoke(uri: Uri): Result<AuthSession> =
        authRepository.handleOAuthCallbackUri(uri)
}

class GetOAuthConfigurationUseCase @Inject constructor(
    private val authRepository: AuthRepository,
) {
    fun googleWebClientId(): String = authRepository.getGoogleWebClientId()
    fun hasLiveConfig(provider: AuthProvider): Boolean =
        authRepository.hasLiveSocialOAuthConfig(provider)
    fun unsplashJoinUrl(): String = authRepository.buildUnsplashWebJoinUrl()
    fun authorizeUrl(provider: AuthProvider, signup: Boolean = false, owner: String = ""): String? =
        authRepository.buildOAuthAuthorizeUrl(provider, signup, owner)
    val verified get() = authRepository.verified
    val demo get() = authRepository.demo
    fun challenge(signup: Boolean) = authRepository.googleChallenge(signup)
    fun cancel() = authRepository.cancelChallenge()
    suspend fun verify(profile: SocialSignUpProfile, signup: Boolean, nonce: String) =
        authRepository.verifyProfile(profile, signup, nonce)
}

class SignOutUseCase @Inject constructor(
    private val authRepository: AuthRepository,
) {
    suspend operator fun invoke() = authRepository.signOut()
}
