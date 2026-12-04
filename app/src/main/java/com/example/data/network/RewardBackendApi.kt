package com.example.data.network

import com.squareup.moshi.JsonClass
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.Body
import retrofit2.http.Header
import retrofit2.http.POST

@JsonClass(generateAdapter = true)
data class OtpDispatchRequest(
    val destination: String,
    val channel: String
)

@JsonClass(generateAdapter = true)
data class OtpDispatchResponse(
    val challengeId: String,
    val expiresInSeconds: Int
)

@JsonClass(generateAdapter = true)
data class PayoutSubmitRequest(
    val requestId: String,
    val userId: String,
    val method: String,
    val amountInr: Long,
    val destination: String
)

@JsonClass(generateAdapter = true)
data class PayoutSubmitResponse(
    val providerReferenceId: String,
    val status: String
)

interface RewardBackendApi {
    @POST("v1/auth/otp/send")
    suspend fun sendOtp(
        @Header("Authorization") bearerToken: String,
        @Body body: OtpDispatchRequest
    ): OtpDispatchResponse

    @POST("v1/payouts/submit")
    suspend fun submitPayout(
        @Header("Authorization") bearerToken: String,
        @Body body: PayoutSubmitRequest
    ): PayoutSubmitResponse

    companion object {
        fun createIfConfigured(baseUrl: String): RewardBackendApi? {
            val trimmed = baseUrl.trim()
            if (trimmed.isEmpty() || !trimmed.startsWith("https://")) return null
            val normalizedUrl = if (trimmed.endsWith("/")) trimmed else "$trimmed/"
            val logging = HttpLoggingInterceptor().apply {
                level = HttpLoggingInterceptor.Level.BASIC
            }
            val client = OkHttpClient.Builder()
                .addInterceptor(logging)
                .build()
            return Retrofit.Builder()
                .baseUrl(normalizedUrl)
                .client(client)
                .addConverterFactory(MoshiConverterFactory.create())
                .build()
                .create(RewardBackendApi::class.java)
        }
    }
}
