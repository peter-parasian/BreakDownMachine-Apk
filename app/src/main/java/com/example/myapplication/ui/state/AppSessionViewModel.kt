package com.example.myapplication.ui.state

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.myapplication.core.common.ApiResult
import com.example.myapplication.core.common.NetworkMonitor
import com.example.myapplication.core.common.UserRoles
import com.example.myapplication.core.storage.SessionManager
import com.example.myapplication.core.storage.SessionState
import com.example.myapplication.data.repository.UserRepository
import com.example.myapplication.feature.auth.data.AuthRepository
import com.example.myapplication.feature.notifications.data.NotificationRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import javax.inject.Inject

data class ProfileUpdateState(
    val isSubmitting: Boolean = false,
    val errorMessage: String? = null,
    val successMessage: String? = null
)

@HiltViewModel
class AppSessionViewModel @Inject constructor(
    private val sessionManager: SessionManager,
    networkMonitor: NetworkMonitor,
    private val authRepository: AuthRepository,
    private val userRepository: UserRepository,
    private val notificationRepository: NotificationRepository
) : ViewModel() {

    val sessionState: StateFlow<SessionState> = sessionManager.sessionState
        .stateIn(viewModelScope, SharingStarted.Eagerly, SessionState.Initializing)

    val darkTheme: StateFlow<Boolean> = sessionManager.darkThemeFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, false)

    val serverBaseUrl: StateFlow<String> = sessionManager.serverBaseUrlFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, sessionManager.currentBaseUrl())

    val isOnline: StateFlow<Boolean> = networkMonitor.isOnline

    val unreadNotifications: StateFlow<Int> = sessionManager.unreadNotificationsCount

    private val _unverifiedUsersCount = MutableStateFlow(0)
    val unverifiedUsersCount: StateFlow<Int> = _unverifiedUsersCount.asStateFlow()

    private val _profileState = MutableStateFlow(ProfileUpdateState())
    val profileState: StateFlow<ProfileUpdateState> = _profileState.asStateFlow()

    private val _isForeground = MutableStateFlow(true)
    private val _newNotificationEvent = MutableSharedFlow<Int>(extraBufferCapacity = 1)
    val newNotificationEvent: SharedFlow<Int> = _newNotificationEvent.asSharedFlow()

    private val badgeMutex = Mutex()
    private var hasLoadedNotificationsBaseline = false
    private var lastAuthenticatedUserId: Int? = null

    init {
        viewModelScope.launch {
            combine(sessionState, _isForeground) { state, foreground ->
                val authUser = state as? SessionState.Authenticated
                Triple(authUser?.user?.id, authUser?.user?.role, foreground)
            }
                .distinctUntilChanged()
                .collectLatest { (userId, role, foreground) ->
                    if (userId == null || role == null) {
                        lastAuthenticatedUserId = null
                        hasLoadedNotificationsBaseline = false
                        sessionManager.updateUnreadNotificationsCount(0)
                        _unverifiedUsersCount.value = 0
                    } else {
                        if (lastAuthenticatedUserId != userId) {
                            lastAuthenticatedUserId = userId
                            hasLoadedNotificationsBaseline = false
                            userRepository.refreshCurrentUser()
                        }
                        if (foreground) {
                            refreshBadgesInternal(role)
                            while (true) {
                                delay(NOTIFICATION_POLL_INTERVAL_MS)
                                refreshBadgesInternal(role)
                            }
                        }
                    }
                }
        }
    }

    fun setAppForeground(isForeground: Boolean) {
        _isForeground.value = isForeground
    }

    fun refreshBadges() {
        val role = (sessionState.value as? SessionState.Authenticated)?.user?.role ?: return
        viewModelScope.launch {
            refreshBadgesInternal(role)
        }
    }

    private suspend fun refreshBadgesInternal(role: String) = badgeMutex.withLock {
        coroutineScope {
            val unreadDeferred = async { notificationRepository.getUnreadCount() }
            val unverifiedDeferred = if (role == UserRoles.SUPER_ADMIN) {
                async { userRepository.getUnverifiedCount() }
            } else null

            when (val res = unreadDeferred.await()) {
                is ApiResult.Success -> {
                    val previous = unreadNotifications.value
                    val latest = maxOf(0, res.data)
                    sessionManager.updateUnreadNotificationsCount(latest)
                    if (hasLoadedNotificationsBaseline && latest > previous) {
                        _newNotificationEvent.tryEmit(latest)
                    }
                    hasLoadedNotificationsBaseline = true
                }
                is ApiResult.Error -> Unit
            }

            if (unverifiedDeferred != null) {
                when (val res = unverifiedDeferred.await()) {
                    is ApiResult.Success -> _unverifiedUsersCount.value = maxOf(0, res.data)
                    is ApiResult.Error -> Unit
                }
            } else {
                _unverifiedUsersCount.value = 0
            }
        }
    }

    fun setUnreadCountLocal(count: Int) {
        sessionManager.updateUnreadNotificationsCount(count)
        hasLoadedNotificationsBaseline = true
    }

    fun setUnverifiedCountLocal(count: Int) {
        _unverifiedUsersCount.value = maxOf(0, count)
    }

    fun toggleTheme(enabled: Boolean) {
        viewModelScope.launch {
            sessionManager.setDarkTheme(enabled)
        }
    }

    fun updateServerBaseUrl(rawUrl: String) {
        viewModelScope.launch {
            sessionManager.setServerBaseUrl(rawUrl)
        }
    }

    fun updateOwnProfile(userId: Int, name: String, phone: String, avatarUrl: String?) {
        val trimmedName = name.trim()
        val trimmedPhone = phone.trim()
        val trimmedAvatar = avatarUrl?.trim()?.takeIf { it.isNotEmpty() }

        val validationErr = when {
            trimmedName.length !in 2..100 -> "Nama harus antara 2 sampai 100 karakter."
            !trimmedPhone.matches(Regex("^\\+?[0-9]{8,15}$")) -> "Format nomor telepon tidak valid (8-15 digit)."
            trimmedAvatar != null && !trimmedAvatar.startsWith("http://") && !trimmedAvatar.startsWith("https://") ->
                "Avatar URL harus diawali http:// atau https://."
            else -> null
        }

        if (validationErr != null) {
            _profileState.update { it.copy(errorMessage = validationErr, successMessage = null) }
            return
        }

        viewModelScope.launch {
            _profileState.update { it.copy(isSubmitting = true, errorMessage = null, successMessage = null) }
            when (val res = userRepository.updateProfile(userId, trimmedName, trimmedPhone, trimmedAvatar)) {
                is ApiResult.Success -> {
                    _profileState.update {
                        it.copy(isSubmitting = false, successMessage = "Profil berhasil diperbarui.")
                    }
                }
                is ApiResult.Error -> {
                    _profileState.update {
                        it.copy(isSubmitting = false, errorMessage = res.error.message)
                    }
                }
            }
        }
    }

    fun clearProfileFeedback() {
        _profileState.value = ProfileUpdateState()
    }

    fun logout() {
        viewModelScope.launch {
            authRepository.logout()
        }
    }

    private companion object {
        const val NOTIFICATION_POLL_INTERVAL_MS = 15_000L
    }
}