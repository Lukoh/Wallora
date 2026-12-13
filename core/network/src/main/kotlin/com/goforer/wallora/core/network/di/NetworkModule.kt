package com.goforer.wallora.core.network.di

import com.goforer.wallora.core.network.BuildConfig
import com.goforer.wallora.core.network.api.OAuthApiService
import com.goforer.wallora.core.network.api.UnsplashApiService
import com.goforer.wallora.core.network.auth.OAuthTokenProvider
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import kotlinx.serialization.json.Json
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import java.util.concurrent.TimeUnit
import javax.inject.Named
import javax.inject.Singleton

data class SocialOAuthClientConfig(
    val unsplashAccessKey: String,
    val bridge: String,
    val demo: Boolean,
    val googleWebClientId: String,
    val facebookAppId: String,
    val kakaoRestApiKey: String,
) {
    val hasUnsplashOAuth: Boolean
        get() = unsplashAccessKey.isNotBlank() && bridge.isNotEmpty()
    val hasGoogleClientId: Boolean
        get() = googleWebClientId.isNotBlank() && bridge.isNotEmpty()
    val hasFacebookOAuth: Boolean
        get() = facebookAppId.isNotBlank() && bridge.isNotEmpty()
    val hasKakaoOAuth: Boolean
        get() = kakaoRestApiKey.isNotBlank() && bridge.isNotEmpty()
}

@Module
@InstallIn(SingletonComponent::class)
object NetworkModule {

    private const val BASE_URL = "https://api.unsplash.com/"

    @Provides
    @Named("hasUnsplashApiKey")
    fun providesHasUnsplashApiKey(): Boolean =
        BuildConfig.USE_UNSPLASH && BuildConfig.UNSPLASH_ACCESS_KEY.isNotBlank()

    @Provides
    @Singleton
    fun providesSocialOAuthClientConfig(): SocialOAuthClientConfig = SocialOAuthClientConfig(
        unsplashAccessKey = if (providesHasUnsplashApiKey()) BuildConfig.UNSPLASH_ACCESS_KEY else "",
        bridge = BuildConfig.AUTH_BRIDGE.trimEnd('/').takeIf { it.startsWith("https://") }.orEmpty(),
        demo = BuildConfig.DEBUG && BuildConfig.AUTH_BRIDGE.isBlank(),
        googleWebClientId = BuildConfig.GOOGLE_WEB_CLIENT_ID,
        facebookAppId = BuildConfig.FACEBOOK_APP_ID,
        kakaoRestApiKey = BuildConfig.KAKAO_REST_API_KEY,
    )

    @Provides
    @Singleton
    fun providesJson(): Json = Json {
        ignoreUnknownKeys = true
        coerceInputValues = true
        isLenient = true
    }

    @Provides
    @Singleton
    fun providesOkHttpClient(
        oAuthTokenProvider: OAuthTokenProvider,
    ): OkHttpClient {
        val authInterceptor = Interceptor { chain ->
            val original = chain.request()
            val requestBuilder = original.newBuilder()

            if (original.url.isHttps && original.url.host == "api.unsplash.com" && BuildConfig.USE_UNSPLASH &&
                original.header("Authorization") == null
            ) {
                requestBuilder.addHeader("Accept-Version", "v1")
                val bearerToken = oAuthTokenProvider.unsplashBearerToken
                when {
                    !bearerToken.isNullOrBlank() -> {
                        requestBuilder.addHeader("Authorization", "Bearer $bearerToken")
                    }
                    BuildConfig.USE_UNSPLASH && BuildConfig.UNSPLASH_ACCESS_KEY.isNotBlank() -> {
                        requestBuilder.addHeader(
                            "Authorization",
                            "Client-ID ${BuildConfig.UNSPLASH_ACCESS_KEY}"
                        )
                    }
                }
            }
            chain.proceed(requestBuilder.build())
        }

        return OkHttpClient.Builder()
            .addInterceptor(authInterceptor)
            .followSslRedirects(false)
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(25, TimeUnit.SECONDS)
            .build()
    }

    @Provides
    @Singleton
    fun providesRetrofit(
        okHttpClient: OkHttpClient,
        json: Json,
    ): Retrofit = Retrofit.Builder()
        .baseUrl(BASE_URL)
        .client(okHttpClient)
        .addConverterFactory(json.asConverterFactory("application/json; charset=UTF8".toMediaType()))
        .build()

    @Provides
    @Singleton
    fun providesUnsplashApiService(retrofit: Retrofit): UnsplashApiService =
        retrofit.create(UnsplashApiService::class.java)

    @Provides
    @Singleton
    fun providesOAuthApiService(retrofit: Retrofit): OAuthApiService =
        retrofit.create(OAuthApiService::class.java)
}
