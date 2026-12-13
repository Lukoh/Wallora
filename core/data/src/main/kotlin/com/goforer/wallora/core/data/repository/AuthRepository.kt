package com.goforer.wallora.core.data.repository

import android.net.Uri
import com.goforer.wallora.core.common.AppDispatchers
import com.goforer.wallora.core.common.ApplicationScope
import com.goforer.wallora.core.common.Dispatcher
import com.goforer.wallora.core.common.PasswordHasher
import com.goforer.wallora.core.database.dao.UserAccountDao
import com.goforer.wallora.core.database.entity.UserAccountEntity
import com.goforer.wallora.core.datastore.WalloraPreferencesDataSource
import com.goforer.wallora.core.model.AuthProvider
import com.goforer.wallora.core.model.AuthSession
import com.goforer.wallora.core.model.SignUpRequest
import com.goforer.wallora.core.model.SocialSignUpProfile
import com.goforer.wallora.core.network.api.OAuthApiService
import com.goforer.wallora.core.network.api.UnsplashApiService
import com.goforer.wallora.core.network.auth.OAuthTokenProvider
import com.goforer.wallora.core.network.di.SocialOAuthClientConfig
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import com.goforer.wallora.core.data.worker.AutoWallpaperScheduler
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

interface AuthRepository {
    val authSession: Flow<AuthSession>

    fun getGoogleWebClientId(): String
    fun hasLiveSocialOAuthConfig(provider: AuthProvider): Boolean
    fun buildUnsplashWebJoinUrl(): String
    fun buildOAuthAuthorizeUrl(provider: AuthProvider, signup: Boolean, owner: String): String?
    val verified: Flow<SocialSignUpProfile?>
    val demo: Boolean
    fun cancelChallenge()
    fun googleChallenge(signup: Boolean): String
    suspend fun verifyProfile(profile: SocialSignUpProfile, signup: Boolean, nonce: String): Result<Unit>

    /** SNS(Google, Facebook, 카카오톡) 소셜 인증 정보 + ID/Password로 Unsplash 연동 회원가입 */
    suspend fun registerAccount(request: SignUpRequest): Result<AuthSession>

    /** 가입한 ID(또는 이메일) 및 Password로 로그인 */
    suspend fun signInWithIdPassword(identifier: String, rawPassword: String): Result<AuthSession>

    /** 회원가입 시 사용한 SNS 소셜 인증(Google, Facebook, 카카오톡)으로 즉시 로그인 (미가입 시 간편 가입 처리 가능) */
    suspend fun signInWithSocialProfile(
        profile: SocialSignUpProfile,
        autoCreateIfNotFound: Boolean = true,
    ): Result<AuthSession>

    /** wallora://oauth/{provider}?code=... 딥링크 OAuth 2.0 Authorization Code 교환 및 세션 활성화 */
    suspend fun handleOAuthCallbackUri(uri: Uri): Result<AuthSession>

    suspend fun signOut()
}

@Singleton
class AuthRepositoryImpl @Inject constructor(
    private val challenges: OAuthChallenges,
    private val scheduler: AutoWallpaperScheduler,
    private val preferencesDataSource: WalloraPreferencesDataSource,
    private val userAccountDao: UserAccountDao,
    private val unsplashApiService: UnsplashApiService,
    private val oAuthApiService: OAuthApiService,
    private val oAuthClientConfig: SocialOAuthClientConfig,
    private val oAuthTokenProvider: OAuthTokenProvider,
    @ApplicationScope private val appScope: CoroutineScope,
    @Dispatcher(AppDispatchers.IO) private val ioDispatcher: CoroutineDispatcher,
) : AuthRepository {

    private val serial = Mutex()
    private val pending = MutableStateFlow<SocialSignUpProfile?>(null)
    private var verifiedUntil = 0L
    override val verified: Flow<SocialSignUpProfile?> = pending
    override val demo get() = oAuthClientConfig.demo
    override val authSession = preferencesDataSource.authSession

    init {
        appScope.launch {
            preferencesDataSource.retireLegacySession()
            authSession.collect { oAuthTokenProvider.unsplashBearerToken = it.unsplashAccessToken }
        }
    }

    private suspend fun <T> attempt(block: suspend () -> T): Result<T> = withContext(ioDispatcher) {
        serial.withLock {
            try { Result.success(block()) }
            catch (e: kotlin.coroutines.cancellation.CancellationException) { throw e }
            catch (e: Exception) { Result.failure(e) }
        }
    }

    override fun cancelChallenge() {
        challenges.cancel()
        pending.value = null
    }

    override fun getGoogleWebClientId() = if (oAuthClientConfig.hasGoogleClientId) oAuthClientConfig.googleWebClientId else ""
    override fun googleChallenge(signup: Boolean) = challenges.issue("google", if (signup) "signup" else "login", "")
    override fun hasLiveSocialOAuthConfig(provider: AuthProvider) = when (provider) {
        AuthProvider.UNSPLASH_OAUTH -> oAuthClientConfig.hasUnsplashOAuth
        AuthProvider.GOOGLE -> oAuthClientConfig.hasGoogleClientId
        AuthProvider.FACEBOOK -> oAuthClientConfig.hasFacebookOAuth
        AuthProvider.KAKAO -> oAuthClientConfig.hasKakaoOAuth
        AuthProvider.ID_PASSWORD -> true
    }

    override fun buildUnsplashWebJoinUrl() = "https://unsplash.com/join"

    override fun buildOAuthAuthorizeUrl(provider: AuthProvider, signup: Boolean, owner: String): String? {
        if (!hasLiveSocialOAuthConfig(provider)) return null
        val (path, url, client) = when (provider) {
            AuthProvider.KAKAO -> Triple("kakao", "https://kauth.kakao.com/oauth/authorize", oAuthClientConfig.kakaoRestApiKey)
            AuthProvider.FACEBOOK -> Triple("facebook", "https://www.facebook.com/v21.0/dialog/oauth", oAuthClientConfig.facebookAppId)
            AuthProvider.UNSPLASH_OAUTH -> Triple("unsplash", "https://unsplash.com/oauth/authorize", oAuthClientConfig.unsplashAccessKey)
            else -> return null
        }
        val purpose = if (owner.isNotBlank()) "link" else if (signup) "signup" else "login"
        val state = challenges.issue(path, purpose, owner)
        return Uri.parse(url).buildUpon()
            .appendQueryParameter("client_id", client)
            .appendQueryParameter("redirect_uri", "${oAuthClientConfig.bridge}/callback/$path")
            .appendQueryParameter("response_type", "code")
            .appendQueryParameter("state", state)
            .apply {
                if (path == "unsplash") appendQueryParameter("scope", "public read_user write_likes")
                if (path == "facebook") appendQueryParameter("scope", "public_profile,email")
            }.build().toString()
    }

    private suspend fun activate(user: UserAccountEntity, provider: AuthProvider, token: String? = null): AuthSession {
        val old = authSession.first()
        if (old.accountId != user.accountId || !old.isAuthenticated) {
            scheduler.cancelAll()
            preferencesDataSource.clearAuthSession()
        }
        val time = if (old.isAuthenticated && old.accountId == user.accountId) old.loggedInAtMillis else System.currentTimeMillis()
        val session = AuthSession(true, user.accountId, user.loginId, user.email, user.displayName,
            user.avatarUrl, provider, user.socialProviderName?.let { AuthProvider.fromNameOrDefault(it) },
            user.unsplashUsername, token, time)
        preferencesDataSource.saveAuthSession(session)
        oAuthTokenProvider.unsplashBearerToken = token
        cancelChallenge()
        return session
    }

    override suspend fun registerAccount(request: SignUpRequest): Result<AuthSession> = attempt {
        val social = requireNotNull(pending.value) { "먼저 SNS 인증을 완료하세요." }
        require(social == request.verifiedSocialProfile && System.currentTimeMillis() <= verifiedUntil) {
            "SNS 인증을 다시 진행하세요."
        }
        val id = request.loginId.trim().lowercase()
        require(id.matches(Regex("[a-z0-9._-]{3,48}"))) { "ID는 영문·숫자와 . _ - 기호로 3~48자입니다." }
        require(request.rawPassword.isNotBlank() && request.rawPassword.length >= 6) { "비밀번호를 6자 이상 입력하세요." }
        require(userAccountDao.findByLoginIdOrEmail(id) == null) { "이미 사용 중인 ID입니다." }
        require(userAccountDao.findBySocialIdentity(social.provider.name, social.providerUserId) == null) { "이미 가입된 소셜 계정입니다." }
        val hashed = PasswordHasher.hashPassword(request.rawPassword)
        val user = newAccount(social, id).copy(
            displayName = request.displayName.trim().ifBlank { social.displayName },
            passwordHash = hashed.hashBase64, passwordSalt = hashed.saltBase64
        )
        userAccountDao.upsertAccount(user)
        activate(user, social.provider)
    }

    override suspend fun signInWithIdPassword(identifier: String, rawPassword: String): Result<AuthSession> = attempt {
        val error = "ID 또는 비밀번호가 일치하지 않습니다."
        require(identifier.isNotBlank() && rawPassword.isNotBlank()) { error }
        val user = requireNotNull(userAccountDao.findByLoginIdOrEmail(identifier.trim().lowercase())) { error }
        val hash = requireNotNull(user.passwordHash) { error }
        val salt = requireNotNull(user.passwordSalt) { error }
        require(PasswordHasher.verifyPassword(rawPassword, hash, salt)) { error }
        activate(user, AuthProvider.ID_PASSWORD)
    }

    private fun newAccount(p: SocialSignUpProfile, id: String) = UserAccountEntity(
        accountId = UUID.randomUUID().toString(), loginId = id, email = p.email.trim().lowercase(),
        displayName = p.displayName.ifBlank { id }, avatarUrl = p.avatarUrl,
        passwordHash = null, passwordSalt = null, socialProviderName = p.provider.name,
        socialProviderUserId = p.providerUserId, unsplashUsername = "", unsplashAccessToken = null,
        createdAtMillis = System.currentTimeMillis()
    )

    private suspend fun accept(p: SocialSignUpProfile, signup: Boolean, mayCreate: Boolean = true): AuthSession {
        require(p.providerUserId.isNotBlank())
        val existing = userAccountDao.findBySocialIdentity(p.provider.name, p.providerUserId)
        if (signup) {
            require(existing == null) { "이미 가입된 계정입니다. 로그인 탭을 이용하세요." }
            verifiedUntil = System.currentTimeMillis() + 600_000
            pending.value = p.copy(oauthToken = null)
            return AuthSession()
        }
        if (existing != null) {
            val userToActivate = if (demo && existing.unsplashAccessToken.isNullOrBlank()) {
                val updated = existing.copy(
                    unsplashId = "demo_unsplash_${existing.loginId}",
                    unsplashUsername = existing.displayName.ifBlank { existing.loginId },
                    unsplashAccessToken = "demo_bearer_token_${existing.loginId}"
                )
                userAccountDao.upsertAccount(updated)
                updated
            } else {
                existing
            }
            return activate(userToActivate, p.provider)
        }
        require(mayCreate) { "연결된 계정이 없습니다." }
        val base = p.email.substringBefore('@').lowercase().replace(Regex("[^a-z0-9._-]"), "")
            .take(30).ifBlank { p.provider.name.lowercase() }
        var id = base
        while (userAccountDao.findByLoginIdOrEmail(id) != null) id = base + "_" + UUID.randomUUID().toString().take(8)
        val initialUser = newAccount(p, id)
        val created = if (demo) {
            initialUser.copy(
                unsplashId = "demo_unsplash_$id",
                unsplashUsername = p.displayName.ifBlank { id },
                unsplashAccessToken = "demo_bearer_token_$id"
            )
        } else {
            initialUser
        }
        userAccountDao.upsertAccount(created)
        return activate(created, p.provider)
    }

    private fun local(p: SocialSignUpProfile): SocialSignUpProfile {
        check(demo && p.provider.isSocialProvider && p.oauthToken == null) { "데모 인증을 사용할 수 없습니다." }
        val key = p.email.trim().lowercase()
        require(key.isNotBlank())
        return p.copy(providerUserId = "demo:$key", email = key)
    }

    override suspend fun signInWithSocialProfile(profile: SocialSignUpProfile, autoCreateIfNotFound: Boolean) =
        attempt { accept(local(profile), false, autoCreateIfNotFound) }

    override suspend fun verifyProfile(profile: SocialSignUpProfile, signup: Boolean, nonce: String) = attempt {
        val token = profile.oauthToken
        if (token == null) accept(local(profile), signup)
        else {
            require(profile.provider == AuthProvider.GOOGLE && oAuthClientConfig.hasGoogleClientId)
            val intent = challenges.take("google", nonce, authSession.first().accountId)
            val id = exchange("google", token, nonce)
            accept(SocialSignUpProfile(AuthProvider.GOOGLE, id.id, id.email, id.name, id.avatar), intent.purpose == "signup")
        }
        Unit
    }

    private suspend fun exchange(route: String, proof: String, nonce: String, verifier: String = "") =
        oAuthApiService.exchange(oAuthClientConfig.bridge + "/exchange", route, proof, nonce, verifier)
            .also { require(it.id.isNotBlank()) }

    override suspend fun handleOAuthCallbackUri(uri: Uri): Result<AuthSession> = attempt {
        require(uri.scheme == "wallora" && uri.encodedAuthority == "oauth" && uri.fragment == null)
        val route = when (uri.encodedPath) {
            "/kakao" -> "kakao"
            "/facebook" -> "facebook"
            "/unsplash" -> "unsplash"
            else -> error("지원하지 않는 인증 경로입니다.")
        }
        val current = authSession.first()
        val state = uri.getQueryParameters("state").single()
        val (purpose, verifier) = challenges.take(route, state, current.accountId)
        require(uri.getQueryParameter("error") == null) { "인증이 취소되었습니다." }
        val code = uri.getQueryParameters("code").single()
        require(code.isNotBlank() && oAuthClientConfig.bridge.isNotBlank())
        val identity = exchange(route, code, state, verifier)
        if (route != "unsplash") {
            val provider = if (route == "kakao") AuthProvider.KAKAO else AuthProvider.FACEBOOK
            accept(SocialSignUpProfile(provider, identity.id, identity.email, identity.name, identity.avatar), purpose == "signup")
        } else {
            require(oAuthClientConfig.hasUnsplashOAuth)
            val token = requireNotNull(identity.accessToken)
            val me = unsplashApiService.getCurrentUserProfile("Bearer $token")
            require(me.id == identity.id)
            val bound = userAccountDao.forUnsplash(me.id)
            val account = if (purpose == "link") {
                require(current.isAuthenticated && (bound == null || bound.accountId == current.accountId))
                requireNotNull(userAccountDao.findById(current.accountId))
            } else bound ?: newAccount(
                SocialSignUpProfile(AuthProvider.UNSPLASH_OAUTH, me.id, me.email.orEmpty(), me.resolvedDisplayName),
                "unsplash_" + UUID.randomUUID().toString().take(12)
            )
            val linked = account.copy(unsplashId = me.id, unsplashUsername = me.username, unsplashAccessToken = token)
            userAccountDao.upsertAccount(linked)
            activate(linked, if (purpose == "link") current.activeProvider else AuthProvider.UNSPLASH_OAUTH, token)
        }
    }

    override suspend fun signOut() {
        serial.withLock {
            cancelChallenge()
            preferencesDataSource.clearAuthSession()
            oAuthTokenProvider.unsplashBearerToken = null
            scheduler.cancelAll()
        }
    }
}
