package com.example.myapplication.feature.notifications.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.myapplication.core.common.ApiResult
import com.example.myapplication.core.common.AppConstants
import com.example.myapplication.core.common.DateTimeUtils
import com.example.myapplication.core.storage.SessionManager
import com.example.myapplication.feature.notifications.data.NotificationRepository
import com.example.myapplication.feature.notifications.data.NotificationResponse
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import javax.inject.Inject

data class NotificationsUiState(
    val items: List<NotificationResponse> = emptyList(),
    val filterTab: Int = 0,
    val dateFrom: LocalDate? = null,
    val dateTo: LocalDate? = null,
    val unreadCount: Int = 0,
    val isLoading: Boolean = true,
    val isLoadingMore: Boolean = false,
    val isRefreshing: Boolean = false,
    val isMarkingAll: Boolean = false,
    val markingIds: Set<Int> = emptySet(),
    val hasMore: Boolean = false,
    val nextCursor: String? = null,
    val errorMessage: String? = null,
    val actionMessage: String? = null
)

@HiltViewModel
class NotificationsViewModel @Inject constructor(
    private val notificationRepository: NotificationRepository,
    private val sessionManager: SessionManager
) : ViewModel() {

    private val _uiState = MutableStateFlow(NotificationsUiState())
    val uiState: StateFlow<NotificationsUiState> = _uiState.asStateFlow()

    private var loadJob: Job? = null
    private var hasInitialized = false

    init {
        load(reset = true)
        viewModelScope.launch {
            sessionManager.unreadNotificationsCount.collect { sessionUnread ->
                if (hasInitialized && sessionUnread > _uiState.value.unreadCount) {
                    onScreenVisible()
                }
            }
        }
    }

    fun onScreenVisible() {
        if (hasInitialized && !_uiState.value.isLoading && !_uiState.value.isLoadingMore) {
            load(reset = true, isRefresh = false, silent = true)
        }
    }

    private fun tabToIsReadFilter(tab: Int): Boolean? = when (tab) {
        1 -> false
        2 -> true
        else -> null
    }

    fun selectFilterTab(tab: Int) {
        if (_uiState.value.filterTab == tab) return
        _uiState.update {
            it.copy(
                filterTab = tab,
                items = emptyList(),
                hasMore = false,
                nextCursor = null,
                errorMessage = null
            )
        }
        load(reset = true)
    }

    fun setDateRange(from: LocalDate?, to: LocalDate?) {
        if (from != null && to != null) {
            if (from.isAfter(to)) {
                _uiState.update { it.copy(errorMessage = "Tanggal mulai tidak boleh melebihi tanggal akhir.") }
                return
            }
            val totalDays = ChronoUnit.DAYS.between(from, to) + 1
            if (totalDays > AppConstants.MAX_LIST_RANGE_DAYS) {
                _uiState.update {
                    it.copy(errorMessage = "Rentang tanggal maksimal adalah ${AppConstants.MAX_LIST_RANGE_DAYS} hari.")
                }
                return
            }
        }
        _uiState.update {
            it.copy(
                dateFrom = from,
                dateTo = to,
                items = emptyList(),
                hasMore = false,
                nextCursor = null,
                errorMessage = null
            )
        }
        load(reset = true)
    }

    fun clearDateRange() {
        if (_uiState.value.dateFrom == null && _uiState.value.dateTo == null) return
        setDateRange(null, null)
    }

    fun load(reset: Boolean = true, isRefresh: Boolean = false, silent: Boolean = false) {
        val current = _uiState.value
        val cursor = if (reset) null else current.nextCursor
        if (!reset && (!current.hasMore || current.isLoadingMore)) return

        if (reset) {
            loadJob?.cancel()
        }

        loadJob = viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isLoading = reset && !isRefresh && !silent && it.items.isEmpty(),
                    isRefreshing = isRefresh,
                    isLoadingMore = !reset,
                    errorMessage = null
                )
            }

            val snapshot = _uiState.value
            val listDeferred = async {
                notificationRepository.getNotifications(
                    cursor = cursor,
                    pageSize = AppConstants.DEFAULT_CURSOR_PAGE_SIZE,
                    isRead = tabToIsReadFilter(snapshot.filterTab),
                    dateFrom = snapshot.dateFrom?.let(DateTimeUtils::formatApiDate),
                    dateTo = snapshot.dateTo?.let(DateTimeUtils::formatApiDate)
                )
            }
            val unreadDeferred = if (reset) async { notificationRepository.getUnreadCount() } else null

            when (val res = listDeferred.await()) {
                is ApiResult.Success -> {
                    hasInitialized = true
                    val combined = if (reset) {
                        res.data.items
                    } else {
                        (_uiState.value.items + res.data.items).distinctBy { it.id }
                    }
                    _uiState.update {
                        it.copy(
                            items = combined,
                            hasMore = res.data.hasMore,
                            nextCursor = res.data.nextCursor,
                            isLoading = false,
                            isRefreshing = false,
                            isLoadingMore = false
                        )
                    }
                }
                is ApiResult.Error -> {
                    hasInitialized = true
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            isRefreshing = false,
                            isLoadingMore = false,
                            errorMessage = res.error.message
                        )
                    }
                }
            }

            if (unreadDeferred != null) {
                when (val unreadRes = unreadDeferred.await()) {
                    is ApiResult.Success -> {
                        val latestUnread = maxOf(0, unreadRes.data)
                        _uiState.update { it.copy(unreadCount = latestUnread) }
                        sessionManager.updateUnreadNotificationsCount(latestUnread)
                    }
                    is ApiResult.Error -> Unit
                }
            }
        }
    }

    fun markAsRead(id: Int) {
        val current = _uiState.value
        val target = current.items.firstOrNull { it.id == id } ?: return
        if (target.isRead || id in current.markingIds) return

        viewModelScope.launch {
            _uiState.update { it.copy(markingIds = it.markingIds + id, errorMessage = null) }
            when (val res = notificationRepository.markAsRead(id)) {
                is ApiResult.Success -> {
                    val stateNow = _uiState.value
                    val updatedList = stateNow.items.let { list ->
                        val mapped = list.map { if (it.id == id) it.copy(isRead = true) else it }
                        if (stateNow.filterTab == 1) mapped.filter { !it.isRead } else mapped
                    }
                    val newUnread = maxOf(0, stateNow.unreadCount - 1)
                    _uiState.update {
                        it.copy(
                            items = updatedList,
                            unreadCount = newUnread,
                            markingIds = it.markingIds - id
                        )
                    }
                    sessionManager.updateUnreadNotificationsCount(newUnread)
                    if (stateNow.filterTab == 1 && updatedList.isEmpty() && stateNow.hasMore) {
                        load(reset = true, silent = true)
                    }
                }
                is ApiResult.Error -> {
                    _uiState.update {
                        it.copy(
                            markingIds = it.markingIds - id,
                            errorMessage = res.error.message
                        )
                    }
                }
            }
        }
    }

    fun markAllAsRead() {
        if (_uiState.value.isMarkingAll) return
        viewModelScope.launch {
            _uiState.update { it.copy(isMarkingAll = true, errorMessage = null) }
            when (val res = notificationRepository.markAllAsRead()) {
                is ApiResult.Success -> {
                    val stateNow = _uiState.value
                    val isUnreadTab = stateNow.filterTab == 1
                    val updatedList = if (isUnreadTab) {
                        emptyList()
                    } else {
                        stateNow.items.map { it.copy(isRead = true) }
                    }
                    _uiState.update {
                        it.copy(
                            isMarkingAll = false,
                            items = updatedList,
                            unreadCount = 0,
                            hasMore = if (isUnreadTab) false else it.hasMore,
                            nextCursor = if (isUnreadTab) null else it.nextCursor,
                            actionMessage = "Semua notifikasi ditandai sudah dibaca."
                        )
                    }
                    sessionManager.updateUnreadNotificationsCount(0)
                }
                is ApiResult.Error -> {
                    _uiState.update { it.copy(isMarkingAll = false, errorMessage = res.error.message) }
                }
            }
        }
    }

    fun clearMessages() {
        _uiState.update { it.copy(errorMessage = null, actionMessage = null) }
    }
}