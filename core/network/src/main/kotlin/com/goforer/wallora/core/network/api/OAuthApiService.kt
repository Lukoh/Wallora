package com.goforer.wallora.core.network.api

import kotlinx.serialization.Serializable
import retrofit2.http.Field
import retrofit2.http.FormUrlEncoded
import retrofit2.http.POST
import retrofit2.http.Url

@Serializable
data class VerifiedIdentity(
    val id: String,
    val name: String,
    val email: String = "",
    val avatar: String? = null,
    val accessToken: String? = null,
)

interface OAuthApiService {
    @FormUrlEncoded
    @POST
    suspend fun exchange(
        @Url endpoint: String,
        @Field("provider") provider: String,
        @Field("proof") proof: String,
        @Field("nonce") nonce: String,
        @Field("verifier") verifier: String,
    ): VerifiedIdentity
}
