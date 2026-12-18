package com.goforer.wallora.core.data.repository

import android.content.Context
import com.goforer.wallora.core.model.WallpaperRules
import dagger.hilt.android.qualifiers.ApplicationContext
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class OAuthChallenges @Inject constructor(@ApplicationContext context: Context) {
    private val prefs = context.getSharedPreferences("oauth_requests_v3", Context.MODE_PRIVATE)
    @Synchronized fun issue(route: String, purpose: String, owner: String): String {
        val verifier = UUID.randomUUID().toString() + UUID.randomUUID().toString()
        val challenge = java.util.Base64.getUrlEncoder().withoutPadding().encodeToString(
            java.security.MessageDigest.getInstance("SHA-256").digest(verifier.toByteArray())
        )
        val state = purpose + "_" + if (route == "google") UUID.randomUUID().toString() else challenge
        prefs.edit().clear().putString("state", state).putString("route", route)
            .putString("verifier", verifier).putString("owner", owner).putLong("at", System.currentTimeMillis()).apply()
        return state
    }
    data class Request(val purpose: String, val verifier: String)
    @Synchronized fun take(route: String, state: String, owner: String): Request {
        require(WallpaperRules.validCallback(
            prefs.getString("state", null).orEmpty(), state,
            prefs.getString("route", null).orEmpty(), route, System.currentTimeMillis() - prefs.getLong("at", 0)
        ) && prefs.getString("owner", null) == owner) { "Authentication request expired or mismatched." }
        val result = Request(state.substringBefore('_'), prefs.getString("verifier", null).orEmpty())
        check(prefs.edit().clear().commit())
        return result
    }
    @Synchronized fun cancel() { prefs.edit().clear().apply() }
}
