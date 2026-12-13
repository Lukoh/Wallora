package com.goforer.wallora.core.network.auth

import javax.inject.Inject
import javax.inject.Singleton

/**
 * Unsplash OAuth 2.0 Bearer 토큰을 런타임에 보관하여 OkHttp AuthInterceptor가
 * 로그인된 사용자의 Bearer 토큰으로 Unsplash API를 호출할 수 있도록 합니다.
 */
@Singleton
class OAuthTokenProvider @Inject constructor() {
    @Volatile
    var unsplashBearerToken: String? = null
}
