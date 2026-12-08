package com.example.myapplication.core.network

import okhttp3.Interceptor
import okhttp3.Response
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ClientTypeInterceptor @Inject constructor() : Interceptor {

    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request()
        if (request.header(HEADER_NAME) != null) {
            return chain.proceed(request)
        }
        val updated = request.newBuilder()
            .header(HEADER_NAME, CLIENT_TYPE_ANDROID)
            .build()
        return chain.proceed(updated)
    }

    companion object {
        const val HEADER_NAME = "X-Client-Type"
        const val CLIENT_TYPE_ANDROID = "android"
    }
}