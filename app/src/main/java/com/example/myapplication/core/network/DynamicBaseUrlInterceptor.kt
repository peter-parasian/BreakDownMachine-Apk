package com.example.myapplication.core.network

import com.example.myapplication.core.storage.SessionPreferences
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.Interceptor
import okhttp3.Request
import okhttp3.Response
import java.io.IOException
import java.net.InetSocketAddress
import java.net.Proxy
import java.net.Socket
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class DynamicBaseUrlInterceptor @Inject constructor(
    private val preferences: SessionPreferences
) : Interceptor {

    private data class CachedHost(
        val version: Int,
        val port: Int,
        val host: String
    )

    @Volatile
    private var cachedLocalHost: CachedHost? = null

    override fun intercept(chain: Interceptor.Chain): Response {
        val original = chain.request()
        val version = preferences.baseUrlVersion
        val targetBase = preferences.cachedBaseUrl.toHttpUrlOrNull()
            ?: return chain.proceed(original)

        val isLocalAlias = isLocalEmulatorAlias(targetBase.host)
        val candidateHosts = resolveCandidateHosts(targetBase, version)
        val canRetry = original.body?.isOneShot() != true
        var lastException: IOException? = null

        for ((index, host) in candidateHosts.withIndex()) {
            val updatedRequest = buildRequestForHost(original, targetBase, host)
            try {
                val response = chain.proceed(updatedRequest)
                if (isLocalAlias) {
                    cachedLocalHost = CachedHost(version, targetBase.port, host)
                }
                return response
            } catch (ioe: IOException) {
                lastException = ioe
                if (isLocalAlias) {
                    cachedLocalHost = null
                }
                val hasNext = index < candidateHosts.lastIndex
                if (!hasNext || !canRetry) {
                    throw ioe
                }
            }
        }

        throw lastException ?: IOException("Tidak dapat terhubung ke ${targetBase.host}:${targetBase.port}")
    }

    private fun buildRequestForHost(
        original: Request,
        targetBase: HttpUrl,
        effectiveHost: String
    ): Request {
        val originalUrl = original.url
        val targetSegments = targetBase.encodedPathSegments.filter { it.isNotEmpty() }

        val updatedUrlBuilder = originalUrl.newBuilder()
            .scheme(targetBase.scheme)
            .host(effectiveHost)
            .port(targetBase.port)

        if (targetSegments.isNotEmpty()) {
            val combinedSegments = targetSegments + originalUrl.encodedPathSegments.filter { it.isNotEmpty() }
            val rebuiltPath = "/" + combinedSegments.joinToString("/")
            updatedUrlBuilder.encodedPath(rebuiltPath)
        }

        return original.newBuilder()
            .url(updatedUrlBuilder.build())
            .build()
    }

    private fun resolveCandidateHosts(targetBase: HttpUrl, version: Int): List<String> {
        val host = targetBase.host.lowercase()
        if (!isLocalEmulatorAlias(host)) {
            return listOf(targetBase.host)
        }

        val port = targetBase.port
        val cached = cachedLocalHost
        if (cached != null && cached.version == version && cached.port == port) {
            val fallback = if (cached.host == LOOPBACK_HOST) EMULATOR_HOST_BRIDGE else LOOPBACK_HOST
            return listOf(cached.host, fallback)
        }

        return if (isLoopbackPortReachable(port)) {
            listOf(LOOPBACK_HOST, EMULATOR_HOST_BRIDGE)
        } else if (host == LOOPBACK_HOST || host == LOCALHOST_NAME) {
            listOf(LOOPBACK_HOST, EMULATOR_HOST_BRIDGE)
        } else {
            listOf(EMULATOR_HOST_BRIDGE, LOOPBACK_HOST)
        }
    }

    private fun isLocalEmulatorAlias(host: String): Boolean {
        val normalized = host.lowercase()
        return normalized == EMULATOR_HOST_BRIDGE ||
                normalized == LOOPBACK_HOST ||
                normalized == LOCALHOST_NAME
    }

    private fun isLoopbackPortReachable(port: Int): Boolean {
        return try {
            Socket(Proxy.NO_PROXY).use { socket ->
                socket.connect(InetSocketAddress(LOOPBACK_HOST, port), LOOPBACK_PROBE_TIMEOUT_MS)
                true
            }
        } catch (_: IOException) {
            false
        }
    }

    private companion object {
        const val EMULATOR_HOST_BRIDGE = "10.0.2.2"
        const val LOOPBACK_HOST = "127.0.0.1"
        const val LOCALHOST_NAME = "localhost"
        const val LOOPBACK_PROBE_TIMEOUT_MS = 600
    }
}