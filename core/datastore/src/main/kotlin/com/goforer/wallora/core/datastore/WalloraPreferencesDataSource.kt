package com.goforer.wallora.core.datastore

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.goforer.wallora.core.model.AuthProvider
import com.goforer.wallora.core.model.AuthSession
import com.goforer.wallora.core.model.AutoWallpaperInterval
import com.goforer.wallora.core.model.AutoWallpaperSource
import com.goforer.wallora.core.model.ThemeMode
import com.goforer.wallora.core.model.UserSettings
import com.goforer.wallora.core.model.WallpaperQuality
import com.goforer.wallora.core.model.WallpaperTarget
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

private val Context.walloraDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "wallora_user_preferences"
)

@Singleton
class WalloraPreferencesDataSource @Inject constructor(
    private val dataStore: DataStore<Preferences>,
) {
    suspend fun retireLegacySession() {
        dataStore.edit { prefs ->
            if (prefs[Keys.AUTH_IS_LOGGED_IN] != true) {
                prefs.remove(Keys.AUTH_UNSPLASH_TOKEN)
                prefs.remove(Keys.AUTO_INTERVAL_HOURS)
                prefs.remove(Keys.LAST_AUTO_PHOTO_ID)
            }
            prefs.remove(booleanPreferencesKey("auth_is_logged_in"))
        }
    }

    val userSettings: Flow<UserSettings> = dataStore.data
        .catch { exception ->
            if (exception is IOException) emit(emptyPreferences()) else throw exception
        }
        .map { prefs ->
            UserSettings(
                themeMode = prefs[Keys.THEME_MODE]
                    ?.let { runCatching { ThemeMode.valueOf(it) }.getOrNull() }
                    ?: ThemeMode.SYSTEM,
                useDynamicColor = prefs[Keys.USE_DYNAMIC_COLOR] ?: true,
                defaultQuality = prefs[Keys.DEFAULT_QUALITY]
                    ?.let { runCatching { WallpaperQuality.valueOf(it) }.getOrNull() }
                    ?: WallpaperQuality.DEVICE_PORTRAIT_FIT,
                autoWallpaperInterval = AutoWallpaperInterval.fromHours(
                    prefs[Keys.AUTO_INTERVAL_HOURS] ?: 0L
                ),
                autoWallpaperSource = prefs[Keys.AUTO_SOURCE]
                    ?.let { runCatching { AutoWallpaperSource.valueOf(it) }.getOrNull() }
                    ?: AutoWallpaperSource.BOOKMARKS_FIRST,
                autoWallpaperTarget = prefs[Keys.AUTO_TARGET]
                    ?.let { runCatching { WallpaperTarget.valueOf(it) }.getOrNull() }
                    ?: WallpaperTarget.BOTH,
                autoWallpaperWifiOnly = prefs[Keys.AUTO_WIFI_ONLY] ?: true,
                lastAutoWallpaperPhotoId = prefs[Keys.LAST_AUTO_PHOTO_ID],
            )
        }

    val authSession: Flow<AuthSession> = dataStore.data
        .catch { exception ->
            if (exception is IOException) emit(emptyPreferences()) else throw exception
        }
        .map { prefs ->
            val isAuth = prefs[Keys.AUTH_IS_LOGGED_IN] == true && !prefs[Keys.AUTH_ACCOUNT_ID].isNullOrBlank()
            if (!isAuth) {
                AuthSession(isAuthenticated = false)
            } else {
                AuthSession(
                    isAuthenticated = true,
                    accountId = prefs[Keys.AUTH_ACCOUNT_ID].orEmpty(),
                    loginId = prefs[Keys.AUTH_LOGIN_ID].orEmpty(),
                    email = prefs[Keys.AUTH_EMAIL].orEmpty(),
                    displayName = prefs[Keys.AUTH_DISPLAY_NAME].orEmpty(),
                    avatarUrl = prefs[Keys.AUTH_AVATAR_URL]?.takeIf { it.isNotBlank() },
                    activeProvider = AuthProvider.fromNameOrDefault(prefs[Keys.AUTH_ACTIVE_PROVIDER]),
                    signUpSocialProvider = prefs[Keys.AUTH_SIGNUP_SOCIAL_PROVIDER]
                        ?.takeIf { it.isNotBlank() }
                        ?.let { AuthProvider.fromNameOrDefault(it) },
                    unsplashUsername = prefs[Keys.AUTH_UNSPLASH_USERNAME].orEmpty(),
                    unsplashAccessToken = SessionCipher.open(prefs[Keys.AUTH_UNSPLASH_TOKEN], prefs[Keys.AUTH_ACCOUNT_ID].orEmpty()),
                    loggedInAtMillis = prefs[Keys.AUTH_LOGGED_IN_AT] ?: 0L,
                )
            }
        }

    suspend fun saveAuthSession(session: AuthSession) {
        dataStore.edit { prefs ->
            prefs[Keys.AUTH_IS_LOGGED_IN] = session.isAuthenticated
            prefs[Keys.AUTH_ACCOUNT_ID] = session.accountId
            prefs[Keys.AUTH_LOGIN_ID] = session.loginId
            prefs[Keys.AUTH_EMAIL] = session.email
            prefs[Keys.AUTH_DISPLAY_NAME] = session.displayName
            prefs[Keys.AUTH_AVATAR_URL] = session.avatarUrl.orEmpty()
            prefs[Keys.AUTH_ACTIVE_PROVIDER] = session.activeProvider.name
            prefs[Keys.AUTH_SIGNUP_SOCIAL_PROVIDER] = session.signUpSocialProvider?.name.orEmpty()
            prefs[Keys.AUTH_UNSPLASH_USERNAME] = session.unsplashUsername
            prefs[Keys.AUTH_UNSPLASH_TOKEN] = SessionCipher.seal(session.unsplashAccessToken, session.accountId)
            prefs[Keys.AUTH_LOGGED_IN_AT] = session.loggedInAtMillis
        }
    }

    suspend fun clearAuthSession() {
        dataStore.edit { prefs ->
            prefs[Keys.AUTH_IS_LOGGED_IN] = false
            prefs.remove(Keys.LAST_AUTO_PHOTO_ID)
            prefs.remove(Keys.AUTO_INTERVAL_HOURS)
            prefs.remove(Keys.AUTH_ACCOUNT_ID)
            prefs.remove(Keys.AUTH_LOGIN_ID)
            prefs.remove(Keys.AUTH_EMAIL)
            prefs.remove(Keys.AUTH_DISPLAY_NAME)
            prefs.remove(Keys.AUTH_AVATAR_URL)
            prefs.remove(Keys.AUTH_ACTIVE_PROVIDER)
            prefs.remove(Keys.AUTH_SIGNUP_SOCIAL_PROVIDER)
            prefs.remove(Keys.AUTH_UNSPLASH_USERNAME)
            prefs.remove(Keys.AUTH_UNSPLASH_TOKEN)
            prefs.remove(Keys.AUTH_LOGGED_IN_AT)
        }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        dataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setUseDynamicColor(enabled: Boolean) {
        dataStore.edit { it[Keys.USE_DYNAMIC_COLOR] = enabled }
    }

    suspend fun setDefaultQuality(quality: WallpaperQuality) {
        dataStore.edit { it[Keys.DEFAULT_QUALITY] = quality.name }
    }

    suspend fun setAutoWallpaperInterval(interval: AutoWallpaperInterval) {
        dataStore.edit { it[Keys.AUTO_INTERVAL_HOURS] = interval.hours }
    }

    suspend fun setAutoWallpaperSource(source: AutoWallpaperSource) {
        dataStore.edit { it[Keys.AUTO_SOURCE] = source.name }
    }

    suspend fun setAutoWallpaperTarget(target: WallpaperTarget) {
        dataStore.edit { it[Keys.AUTO_TARGET] = target.name }
    }

    suspend fun setAutoWallpaperWifiOnly(wifiOnly: Boolean) {
        dataStore.edit { it[Keys.AUTO_WIFI_ONLY] = wifiOnly }
    }

    suspend fun setLastAutoWallpaperPhotoId(photoId: String) {
        dataStore.edit { it[Keys.LAST_AUTO_PHOTO_ID] = photoId }
    }

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val USE_DYNAMIC_COLOR = booleanPreferencesKey("use_dynamic_color")
        val DEFAULT_QUALITY = stringPreferencesKey("default_quality")
        val AUTO_INTERVAL_HOURS = longPreferencesKey("auto_interval_hours")
        val AUTO_SOURCE = stringPreferencesKey("auto_source")
        val AUTO_TARGET = stringPreferencesKey("auto_target")
        val AUTO_WIFI_ONLY = booleanPreferencesKey("auto_wifi_only")
        val LAST_AUTO_PHOTO_ID = stringPreferencesKey("last_auto_photo_id")

        val AUTH_IS_LOGGED_IN = booleanPreferencesKey("auth_verified_v3")
        val AUTH_ACCOUNT_ID = stringPreferencesKey("auth_account_id")
        val AUTH_LOGIN_ID = stringPreferencesKey("auth_login_id")
        val AUTH_EMAIL = stringPreferencesKey("auth_email")
        val AUTH_DISPLAY_NAME = stringPreferencesKey("auth_display_name")
        val AUTH_AVATAR_URL = stringPreferencesKey("auth_avatar_url")
        val AUTH_ACTIVE_PROVIDER = stringPreferencesKey("auth_active_provider")
        val AUTH_SIGNUP_SOCIAL_PROVIDER = stringPreferencesKey("auth_signup_social_provider")
        val AUTH_UNSPLASH_USERNAME = stringPreferencesKey("auth_unsplash_username")
        val AUTH_UNSPLASH_TOKEN = stringPreferencesKey("auth_unsplash_token")
        val AUTH_LOGGED_IN_AT = longPreferencesKey("auth_logged_in_at")
    }
}

@Module
@InstallIn(SingletonComponent::class)
object DataStoreModule {
    @Provides
    @Singleton
    fun providesPreferencesDataStore(
        @ApplicationContext context: Context,
    ): DataStore<Preferences> = context.walloraDataStore
}
