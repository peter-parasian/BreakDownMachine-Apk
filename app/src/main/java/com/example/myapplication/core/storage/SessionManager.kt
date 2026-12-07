package com.example.myapplication.core.storage

import com.example.myapplication.core.network.AuthResponse
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

interface TokenSessionStore {
    fun currentAccessToken(): String?
    fun currentRefreshToken(): String?
    suspend fun updateSession(authResponse: AuthResponse)
    suspend fun clearSession(noticeMessage: String? = null)
}

sealed interface SessionState {
    data object Initializing : SessionState
    data class Authenticated(val user: UserResponse) : SessionState
    data class Unauthenticated(val noticeMessage: String? = null) : SessionState
}

@Singleton
class SessionManager @Inject constructor(
    private val preferences: SessionPreferences
) : TokenSessionStore {

    private val _sessionState = MutableStateFlow<SessionState>(SessionState.Initializing)
    val sessionState: StateFlow<SessionState> = _sessionState.asStateFlow()

    private val _unreadNotificationsCount = MutableStateFlow(0)
    val unreadNotificationsCount: StateFlow<Int> = _unreadNotificationsCount.asStateFlow()

    private val _unverifiedUsersCount = MutableStateFlow(0)
    val unverifiedUsersCount: StateFlow<Int> = _unverifiedUsersCount.asStateFlow()

    val darkThemeFlow: Flow<Boolean> = preferences.darkThemeFlow
    val serverBaseUrlFlow: Flow<String> = preferences.serverBaseUrlFlow

    val currentUser: UserResponse?
        get() = (_sessionState.value as? SessionState.Authenticated)?.user

    suspend fun initialize() {
        val hydrated = preferences.hydrate()
        _sessionState.value = if (!hydrated.accessToken.isNullOrBlank() && hydrated.user != null) {
            SessionState.Authenticated(hydrated.user)
        } else {
            preferences.clearAuthSession()
            SessionState.Unauthenticated()
        }
    }

    override suspend fun updateSession(authResponse: AuthResponse) {
        preferences.saveAuthSession(
            accessToken = authResponse.accessToken,
            refreshToken = authResponse.refreshToken,
            user = authResponse.user
        )
        _sessionState.value = SessionState.Authenticated(authResponse.user)
    }

    suspend fun updateUser(user: UserResponse) {
        preferences.saveUser(user)
        if (_sessionState.value is SessionState.Authenticated) {
            _sessionState.value = SessionState.Authenticated(user)
        }
    }

    override suspend fun clearSession(noticeMessage: String?) {
        preferences.clearAuthSession()
        _unreadNotificationsCount.value = 0
        _unverifiedUsersCount.value = 0
        _sessionState.value = SessionState.Unauthenticated(noticeMessage)
    }

    fun updateUnreadNotificationsCount(count: Int) {
        _unreadNotificationsCount.value = maxOf(0, count)
    }

    fun updateUnverifiedUsersCount(count: Int) {
        _unverifiedUsersCount.value = maxOf(0, count)
    }

    suspend fun setDarkTheme(enabled: Boolean) = preferences.setDarkTheme(enabled)

    suspend fun setServerBaseUrl(url: String) = preferences.setServerBaseUrl(url)

    override fun currentAccessToken(): String? = preferences.cachedAccessToken

    override fun currentRefreshToken(): String? = preferences.cachedRefreshToken

    fun currentBaseUrl(): String = preferences.cachedBaseUrl
}