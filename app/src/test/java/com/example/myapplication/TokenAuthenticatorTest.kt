package com.example.myapplication

import com.example.myapplication.core.network.AuthInterceptor
import com.example.myapplication.core.network.AuthResponse
import com.example.myapplication.core.network.TokenAuthenticator
import com.example.myapplication.core.network.TokenRefresher
import com.example.myapplication.core.storage.TokenSessionStore
import com.example.myapplication.core.storage.UserResponse
import com.example.myapplication.feature.auth.data.AuthRefreshApi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.mockwebserver.Dispatcher
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import okhttp3.mockwebserver.RecordedRequest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import java.util.concurrent.atomic.AtomicInteger

class TokenAuthenticatorTest {

    private lateinit var server: MockWebServer

    @OptIn(ExperimentalSerializationApi::class)
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        explicitNulls = false
    }

    private class FakeTokenSessionStore(
        @Volatile var accessToken: String?,
        @Volatile var refreshToken: String?
    ) : TokenSessionStore {
        @Volatile
        var clearedNotice: String? = null

        override fun currentAccessToken(): String? = accessToken
        override fun currentRefreshToken(): String? = refreshToken

        override suspend fun updateSession(authResponse: AuthResponse) {
            accessToken = authResponse.accessToken
            refreshToken = authResponse.refreshToken
        }

        override suspend fun clearSession(noticeMessage: String?) {
            accessToken = null
            refreshToken = null
            clearedNotice = noticeMessage
        }
    }

    @Before
    fun setUp() {
        server = MockWebServer()
        server.start()
    }

    @After
    fun tearDown() {
        server.shutdown()
    }

    private fun buildRefreshApi(): TokenRefresher {
        val client = OkHttpClient.Builder().build()
        val api = Retrofit.Builder()
            .baseUrl(server.url("/"))
            .client(client)
            .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
            .build()
            .create(AuthRefreshApi::class.java)
        return TokenRefresher { request -> api.refreshTokenBlocking(request) }
    }

    private fun sampleAuthResponse(access: String, refresh: String): AuthResponse = AuthResponse(
        accessToken = access,
        refreshToken = refresh,
        user = UserResponse(
            id = 1,
            name = "Tester",
            userName = "tester",
            role = "LeaderMaintenance",
            isVerified = true,
            createdAt = "2026-12-01T00:00:00Z",
            updatedAt = "2026-12-01T00:00:00Z"
        )
    )

    @Test
    fun `concurrent 401 responses perform single-flight token refresh without reuse`() = runBlocking {
        val refreshCalls = AtomicInteger(0)

        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                return when (request.path) {
                    "/api/v1/auth/refresh" -> {
                        val count = refreshCalls.incrementAndGet()
                        Thread.sleep(100)
                        if (count == 1) {
                            MockResponse()
                                .setResponseCode(200)
                                .setBody(json.encodeToString(sampleAuthResponse("new-access", "new-refresh")))
                        } else {
                            MockResponse().setResponseCode(401)
                        }
                    }
                    else -> {
                        val auth = request.getHeader("Authorization")
                        if (auth == "Bearer new-access") {
                            MockResponse().setResponseCode(200).setBody("ok")
                        } else {
                            MockResponse().setResponseCode(401)
                        }
                    }
                }
            }
        }

        val store = FakeTokenSessionStore("expired-access", "initial-refresh")
        val client = OkHttpClient.Builder()
            .addInterceptor(AuthInterceptor(store))
            .authenticator(TokenAuthenticator(buildRefreshApi(), store))
            .build()

        val codes = (1..5).map { idx ->
            async(Dispatchers.IO) {
                val req = Request.Builder()
                    .url(server.url("/api/v1/dashboard/item-$idx"))
                    .build()
                client.newCall(req).execute().use { it.code }
            }
        }.awaitAll()

        assertEquals(1, refreshCalls.get())
        assertEquals(listOf(200, 200, 200, 200, 200), codes)
        assertEquals("new-access", store.accessToken)
        assertEquals("new-refresh", store.refreshToken)
    }

    @Test
    fun `invalid refresh token clears session with backend message`() {
        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                return when (request.path) {
                    "/api/v1/auth/refresh" -> MockResponse()
                        .setResponseCode(401)
                        .setBody("""{"status":401,"detail":"Refresh token telah kedaluwarsa. Silakan login kembali."}""")
                    else -> MockResponse().setResponseCode(401)
                }
            }
        }

        val store = FakeTokenSessionStore("expired-access", "expired-refresh")
        val client = OkHttpClient.Builder()
            .addInterceptor(AuthInterceptor(store))
            .authenticator(TokenAuthenticator(buildRefreshApi(), store))
            .build()

        val code = client.newCall(
            Request.Builder().url(server.url("/api/v1/notifications")).build()
        ).execute().use { it.code }

        assertEquals(401, code)
        assertNull(store.accessToken)
        assertNull(store.refreshToken)
        assertEquals("Refresh token telah kedaluwarsa. Silakan login kembali.", store.clearedNotice)
    }
}