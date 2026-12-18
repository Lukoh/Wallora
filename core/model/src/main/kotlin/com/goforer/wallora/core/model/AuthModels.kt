package com.goforer.wallora.core.model

enum class AuthProvider(
    val label: String,
    val badgeText: String,
    val isSocialProvider: Boolean,
) {
    GOOGLE(label = "Google Social Auth", badgeText = "Google", isSocialProvider = true),
    FACEBOOK(label = "Facebook Social Auth", badgeText = "Facebook", isSocialProvider = true),
    KAKAO(label = "KakaoTalk Social Auth", badgeText = "KakaoTalk", isSocialProvider = true),
    UNSPLASH_OAUTH(label = "Official Unsplash OAuth", badgeText = "Unsplash OAuth", isSocialProvider = false),
    ID_PASSWORD(label = "Wallora ID/PW", badgeText = "ID/PW", isSocialProvider = false);

    companion object {
        fun fromNameOrDefault(name: String?): AuthProvider =
            entries.firstOrNull { it.name == name } ?: ID_PASSWORD
    }
}

data class AuthSession(
    val isAuthenticated: Boolean = false,
    val accountId: String = "",
    val loginId: String = "",
    val email: String = "",
    val displayName: String = "",
    val avatarUrl: String? = null,
    val activeProvider: AuthProvider = AuthProvider.ID_PASSWORD,
    val signUpSocialProvider: AuthProvider? = null,
    val unsplashUsername: String = "",
    val unsplashAccessToken: String? = null,
    val loggedInAtMillis: Long = 0L,
) {
    val workIdentity: String get() = "$accountId:$loggedInAtMillis"
    val isUnsplashBearerConnected: Boolean
        get() = !unsplashAccessToken.isNullOrBlank()

    val userSummaryLabel: String
        get() = if (!isAuthenticated) {
            "Guest"
        } else {
            val namePart = displayName.ifBlank { loginId }
            "$namePart (${activeProvider.badgeText})"
        }
}

data class SocialSignUpProfile(
    val provider: AuthProvider,
    val providerUserId: String,
    val email: String,
    val displayName: String,
    val avatarUrl: String? = null,
    val oauthToken: String? = null,
)

data class SignUpRequest(
    val loginId: String,
    val rawPassword: String,
    val email: String,
    val displayName: String,
    val verifiedSocialProfile: SocialSignUpProfile? = null,
)
