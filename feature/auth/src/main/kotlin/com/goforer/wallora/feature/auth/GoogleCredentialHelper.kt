package com.goforer.wallora.feature.auth

import android.content.Context
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.goforer.wallora.core.model.AuthProvider
import com.goforer.wallora.core.model.SocialSignUpProfile

object GoogleCredentialHelper {

    suspend fun requestGoogleIdProfile(
        activityContext: Context,
        webClientId: String,
        nonce: String,
    ): Result<SocialSignUpProfile> = runCatching {
        val credentialManager = CredentialManager.create(activityContext)
        val googleIdOption = GetGoogleIdOption.Builder()
            .setFilterByAuthorizedAccounts(false)
            .setServerClientId(webClientId)
            .setNonce(nonce)
            .setAutoSelectEnabled(false)
            .build()

        val request = GetCredentialRequest.Builder()
            .addCredentialOption(googleIdOption)
            .build()

        val result = credentialManager.getCredential(
            request = request,
            context = activityContext,
        )

        val credential = result.credential
        if (credential is CustomCredential &&
            credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
        ) {
            val googleCred = GoogleIdTokenCredential.createFrom(credential.data)
            SocialSignUpProfile(
                provider = AuthProvider.GOOGLE,
                providerUserId = googleCred.id,
                email = googleCred.id,
                displayName = googleCred.displayName ?: googleCred.id.substringBefore("@"),
                avatarUrl = googleCred.profilePictureUri?.toString(),
                oauthToken = googleCred.idToken,
            )
        } else {
            throw IllegalStateException("Unsupported Google authentication response format.")
        }
    }
}
