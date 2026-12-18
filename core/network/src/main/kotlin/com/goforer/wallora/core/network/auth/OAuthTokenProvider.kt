package com.goforer.wallora.core.network.auth

import javax.inject.Inject
import javax.inject.Singleton

/**
 * Holds the Unsplash OAuth 2.0 Bearer token in runtime so that OkHttp AuthInterceptor
 * can call Unsplash API with the logged-in user's Bearer token.
 */
@Singleton
class OAuthTokenProvider @Inject constructor() {
    @Volatile
    var unsplashBearerToken: String? = null
}
