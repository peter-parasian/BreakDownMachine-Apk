package com.example.myapplication.core.network

import com.example.myapplication.core.storage.TokenSessionStore
import kotlinx.coroutines.runBlocking
import okhttp3.Authenticator
import okhttp3.Request
import okhttp3.Response
import okhttp3.Route
import retrofit2.Call
import javax.inject.Inject
import javax.inject.Singleton

fun interface TokenRefresher {
    fun refreshTokenBlocking(request: RefreshTokenRequest): Call<AuthResponse>
}

@Singleton
class TokenAuthenticator @Inject constructor(
    private val tokenRefresher: TokenRefresher,
    private val tokenStore: TokenSessionStore
) : Authenticator {

    private val refreshLock = Any()

    override fun authenticate(route: Route?, response: Response): Request? {
        val path = response.request.url.encodedPath
        if (path.endsWith("/api/v1/auth/login") ||
            path.endsWith("/api/v1/auth/register") ||
            path.endsWith("/api/v1/auth/refresh") ||
            path.endsWith("/api/v1/auth/logout")
        ) {
            return null
        }

        if (responseCount(response) >= 2) {
            return null
        }

        val failedToken = response.request.header("Authorization")
            ?.removePrefix("Bearer ")
            ?.trim()

        synchronized(refreshLock) {
            val latestToken = tokenStore.currentAccessToken()
            if (!latestToken.isNullOrBlank() && latestToken != failedToken) {
                return response.request.newBuilder()
                    .header("Authorization", "Bearer $latestToken")
                    .build()
            }

            val refreshToken = tokenStore.currentRefreshToken()
            if (refreshToken.isNullOrBlank()) {
                runBlocking {
                    tokenStore.clearSession("Sesi berakhir. Silakan login kembali.")
                }
                return null
            }

            val refreshCall = tokenRefresher.refreshTokenBlocking(RefreshTokenRequest(refreshToken))
            val refreshResponse = runCatching { refreshCall.execute() }.getOrNull() ?: return null

            if (refreshResponse.isSuccessful) {
                val authBody = refreshResponse.body() ?: return null
                runBlocking {
                    tokenStore.updateSession(authBody)
                }
                return response.request.newBuilder()
                    .header("Authorization", "Bearer ${authBody.accessToken}")
                    .build()
            }

            if (refreshResponse.code() == 401 || refreshResponse.code() == 403) {
                val errorMsg = runCatching {
                    val raw = refreshResponse.errorBody()?.string()
                    ApiErrorParser.parseHttpError(refreshResponse.code(), raw).message
                }.getOrDefault("Sesi telah berakhir. Silakan login kembali.")

                runBlocking {
                    tokenStore.clearSession(errorMsg)
                }
            }

            return null
        }
    }

    private fun responseCount(response: Response): Int {
        var count = 1
        var prior = response.priorResponse
        while (prior != null) {
            count++
            prior = prior.priorResponse
        }
        return count
    }
}