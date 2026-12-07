package com.example.myapplication.core.network

import com.example.myapplication.core.storage.TokenSessionStore
import okhttp3.Interceptor
import okhttp3.Response
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AuthInterceptor @Inject constructor(
    private val tokenStore: TokenSessionStore
) : Interceptor {

    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request()
        val path = request.url.encodedPath

        val isPublicAuthPath = path.endsWith("/api/v1/auth/login") ||
                path.endsWith("/api/v1/auth/register") ||
                path.endsWith("/api/v1/auth/refresh") ||
                path.endsWith("/api/v1/auth/logout") ||
                path.endsWith("/api/v1/auth/departments") ||
                path.endsWith("/api/v1/auth/lines")

        if (isPublicAuthPath || request.header("Authorization") != null) {
            return chain.proceed(request)
        }

        val token = tokenStore.currentAccessToken()
        if (token.isNullOrBlank()) {
            return chain.proceed(request)
        }

        val authenticatedRequest = request.newBuilder()
            .header("Authorization", "Bearer $token")
            .build()

        return chain.proceed(authenticatedRequest)
    }
}