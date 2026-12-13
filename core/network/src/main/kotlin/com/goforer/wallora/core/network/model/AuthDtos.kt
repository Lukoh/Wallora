package com.goforer.wallora.core.network.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class UnsplashTokenResponseDto(
    @SerialName("access_token") val accessToken: String,
    @SerialName("token_type") val tokenType: String = "Bearer",
    @SerialName("scope") val scope: String? = null,
    @SerialName("created_at") val createdAt: Long? = null,
)

@Serializable
data class UnsplashMeDto(
    @SerialName("id") val id: String,
    @SerialName("username") val username: String,
    @SerialName("name") val name: String? = null,
    @SerialName("first_name") val firstName: String? = null,
    @SerialName("last_name") val lastName: String? = null,
    @SerialName("email") val email: String? = null,
    @SerialName("profile_image") val profileImage: ProfileImageDto? = null,
) {
    val resolvedDisplayName: String
        get() = name?.takeIf { it.isNotBlank() }
            ?: listOfNotNull(firstName, lastName).joinToString(" ").takeIf { it.isNotBlank() }
            ?: username
}

@Serializable
data class KakaoTokenResponseDto(
    @SerialName("access_token") val accessToken: String,
    @SerialName("token_type") val tokenType: String? = null,
    @SerialName("refresh_token") val refreshToken: String? = null,
)

@Serializable
data class KakaoUserResponseDto(
    @SerialName("id") val id: Long,
    @SerialName("kakao_account") val kakaoAccount: KakaoAccountDto? = null,
)

@Serializable
data class KakaoAccountDto(
    @SerialName("email") val email: String? = null,
    @SerialName("profile") val profile: KakaoProfileDto? = null,
)

@Serializable
data class KakaoProfileDto(
    @SerialName("nickname") val nickname: String? = null,
    @SerialName("profile_image_url") val profileImageUrl: String? = null,
)

@Serializable
data class FacebookTokenResponseDto(
    @SerialName("access_token") val accessToken: String,
    @SerialName("token_type") val tokenType: String? = null,
)

@Serializable
data class FacebookUserDto(
    @SerialName("id") val id: String,
    @SerialName("name") val name: String? = null,
    @SerialName("email") val email: String? = null,
)
