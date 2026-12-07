package com.example.myapplication.feature.workflow.ui.schedule

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.myapplication.core.common.ApiResult
import com.example.myapplication.core.common.AppConstants
import com.example.myapplication.core.common.DateTimeUtils
import com.example.myapplication.core.common.MachineStatuses
import com.example.myapplication.feature.workflow.data.DamageReportResponse
import com.example.myapplication.feature.workflow.data.RepairScheduleResponse
import com.example.myapplication.feature.workflow.data.WorkflowRepository
import com.example.myapplication.feature.workflow.ui.validateDateRange
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalTime
import javax.inject.Inject

data class RepairSchedulesUiState(
    val activeTab: Int = 0,
    val reports: List<DamageReportResponse> = emptyList(),
    val schedules: List<RepairScheduleResponse> = emptyList(),
    val searchQuery: String = "",
    val dateFrom: LocalDate = DateTimeUtils.defaultDateFrom(),
    val dateTo: LocalDate = DateTimeUtils.todayWib(),
    val reportsHasMore: Boolean = false,
    val reportsNextCursor: String? = null,
    val schedulesHasMore: Boolean = false,
    val schedulesNextCursor: String? = null,
    val isLoading: Boolean = true,
    val isLoadingMore: Boolean = false,
    val isSubmitting: Boolean = false,
    val errorMessage: String? = null,
    val successMessage: String? = null
)

@HiltViewModel
class RepairSchedulesViewModel @Inject constructor(
    private val workflowRepo: WorkflowRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(RepairSchedulesUiState())
    val uiState: StateFlow<RepairSchedulesUiState> = _uiState.asStateFlow()
    private var searchJob: Job? = null
    private var hasInitialized = false

    init {
        loadActiveTab(reset = true)
    }

    fun onScreenVisible() {
        if (hasInitialized && !_uiState.value.isLoading && !_uiState.value.isLoadingMore) {
            loadActiveTab(reset = true, silent = true)
        }
    }

    fun selectTab(tab: Int) {
        if (_uiState.value.activeTab == tab) return
        _uiState.update { it.copy(activeTab = tab, errorMessage = null) }
        loadActiveTab(reset = true)
    }

    fun onSearchChange(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
        val trimmed = query.trim()
        if (trimmed.isNotEmpty() && trimmed.length < AppConstants.MIN_SEARCH_LENGTH) return
        searchJob?.cancel()
        searchJob = viewModelScope.launch {
            delay(350)
            loadActiveTab(reset = true)
        }
    }

    fun setDateRange(from: LocalDate, to: LocalDate) {
        val err = validateDateRange(from, to)
        if (err != null) {
            _uiState.update { it.copy(errorMessage = err) }
            return
        }
        _uiState.update { it.copy(dateFrom = from, dateTo = to, errorMessage = null) }
        loadActiveTab(reset = true)
    }

    fun loadActiveTab(reset: Boolean = true, silent: Boolean = false) {
        if (_uiState.value.activeTab == 0) {
            loadPendingReports(reset, silent)
        } else {
            loadSchedules(reset, silent)
        }
    }

    private fun loadPendingReports(reset: Boolean, silent: Boolean) {
        val s = _uiState.value
        val startCursor = if (reset) null else s.reportsNextCursor
        if (!reset && (!s.reportsHasMore || s.isLoadingMore)) return

        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isLoading = reset && !silent,
                    isLoadingMore = !reset,
                    errorMessage = null
                )
            }

            var cursor: String? = startCursor
            var hasMore = false
            val collected = mutableListOf<DamageReportResponse>()
            var pagesFetched = 0
            val maxAutoPages = if (reset) 5 else 1

            do {
                when (val res = workflowRepo.getDamageReports(
                    cursor = cursor,
                    pageSize = 50,
                    search = s.searchQuery,
                    dateFrom = DateTimeUtils.formatApiDate(s.dateFrom),
                    dateTo = DateTimeUtils.formatApiDate(s.dateTo)
                )) {
                    is ApiResult.Success -> {
                        collected += res.data.items.filter {
                            it.status != false && it.machineStatus == MachineStatuses.RUSAK
                        }
                        cursor = res.data.nextCursor
                        hasMore = res.data.hasMore
                        pagesFetched++
                    }
                    is ApiResult.Error -> {
                        hasInitialized = true
                        _uiState.update {
                            it.copy(isLoading = false, isLoadingMore = false, errorMessage = res.error.message)
                        }
                        return@launch
                    }
                }
            } while (collected.isEmpty() && hasMore && pagesFetched < maxAutoPages && !cursor.isNullOrBlank())

            hasInitialized = true
            val combined = if (reset) collected.distinctBy { it.reportId }
            else (s.reports + collected).distinctBy { it.reportId }

            _uiState.update {
                it.copy(
                    isLoading = false,
                    isLoadingMore = false,
                    reports = combined,
                    reportsHasMore = hasMore,
                    reportsNextCursor = cursor
                )
            }
        }
    }

    private fun loadSchedules(reset: Boolean, silent: Boolean) {
        val s = _uiState.value
        val cursor = if (reset) null else s.schedulesNextCursor
        if (!reset && (!s.schedulesHasMore || s.isLoadingMore)) return

        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isLoading = reset && !silent,
                    isLoadingMore = !reset,
                    errorMessage = null
                )
            }
            when (val res = workflowRepo.getRepairSchedules(
                cursor = cursor,
                pageSize = AppConstants.DEFAULT_CURSOR_PAGE_SIZE,
                search = s.searchQuery,
                dateFrom = DateTimeUtils.formatApiDate(s.dateFrom),
                dateTo = DateTimeUtils.formatApiDate(s.dateTo)
            )) {
                is ApiResult.Success -> {
                    hasInitialized = true
                    val combined = if (reset) res.data.items
                    else (s.schedules + res.data.items).distinctBy { it.scheduleId }
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            isLoadingMore = false,
                            schedules = combined,
                            schedulesHasMore = res.data.hasMore,
                            schedulesNextCursor = res.data.nextCursor
                        )
                    }
                }
                is ApiResult.Error -> {
                    hasInitialized = true
                    _uiState.update {
                        it.copy(isLoading = false, isLoadingMore = false, errorMessage = res.error.message)
                    }
                }
            }
        }
    }

    fun createSchedule(
        reportId: Int,
        scheduleDate: LocalDate,
        scheduleTime: LocalTime,
        description: String,
        onSuccess: () -> Unit
    ) {
        val trimmed = description.trim()
        if (trimmed.length !in 5..1000) {
            _uiState.update { it.copy(errorMessage = "Deskripsi jadwal perbaikan harus antara 5 sampai 1000 karakter.") }
            return
        }
        val isoUtc = DateTimeUtils.buildScheduleDateUtcIso(scheduleDate, scheduleTime)
        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true, errorMessage = null, successMessage = null) }
            when (val res = workflowRepo.createRepairSchedule(reportId, isoUtc, trimmed)) {
                is ApiResult.Success -> {
                    _uiState.update {
                        it.copy(
                            isSubmitting = false,
                            successMessage = "Jadwal perbaikan mesin '${res.data.machineName}' berhasil disimpan."
                        )
                    }
                    onSuccess()
                    loadActiveTab(reset = true)
                }
                is ApiResult.Error -> {
                    _uiState.update { it.copy(isSubmitting = false, errorMessage = res.error.message) }
                }
            }
        }
    }

    fun rejectDamageReport(reportId: Int, reason: String, onSuccess: () -> Unit) {
        val trimmed = reason.trim()
        if (trimmed.length !in 3..500) {
            _uiState.update { it.copy(errorMessage = "Alasan penolakan harus antara 3 sampai 500 karakter.") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true, errorMessage = null, successMessage = null) }
            when (val res = workflowRepo.rejectDamageReport(reportId, trimmed)) {
                is ApiResult.Success -> {
                    _uiState.update {
                        it.copy(
                            isSubmitting = false,
                            successMessage = "Laporan ditolak. Mesin kembali Operasional."
                        )
                    }
                    onSuccess()
                    loadActiveTab(reset = true)
                }
                is ApiResult.Error -> {
                    _uiState.update { it.copy(isSubmitting = false, errorMessage = res.error.message) }
                }
            }
        }
    }

    fun clearMessages() = _uiState.update { it.copy(errorMessage = null, successMessage = null) }
}