package com.example.myapplication.ui.state

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.myapplication.core.common.ApiResult
import com.example.myapplication.core.common.AppConstants
import com.example.myapplication.core.common.DateTimeUtils
import com.example.myapplication.core.common.MachineStatuses
import com.example.myapplication.data.dto.DamageReportResponse
import com.example.myapplication.data.dto.MachineResponse
import com.example.myapplication.data.dto.RepairScheduleResponse
import com.example.myapplication.data.repository.MasterDataRepository
import com.example.myapplication.data.repository.WorkflowRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalTime
import java.time.temporal.ChronoUnit

data class ReportDamageUiState(
    val operationalMachines: List<MachineResponse> = emptyList(),
    val recentReports: List<DamageReportResponse> = emptyList(),
    val searchQuery: String = "",
    val hasMore: Boolean = false,
    val nextCursor: String? = null,
    val isLoadingMachines: Boolean = true,
    val isLoadingReports: Boolean = true,
    val isLoadingMore: Boolean = false,
    val isSubmitting: Boolean = false,
    val errorMessage: String? = null,
    val successMessage: String? = null
)

class ReportDamageViewModel(
    private val masterRepo: MasterDataRepository,
    private val workflowRepo: WorkflowRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(ReportDamageUiState())
    val uiState: StateFlow<ReportDamageUiState> = _uiState.asStateFlow()
    private var searchJob: Job? = null
    private var hasInitialized = false

    init {
        refreshAll()
    }

    fun onScreenVisible() {
        if (hasInitialized && !_uiState.value.isLoadingMachines && !_uiState.value.isLoadingReports) {
            refreshAll(silent = true)
        }
    }

    fun refreshAll(silent: Boolean = false) {
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isLoadingMachines = if (silent && it.operationalMachines.isNotEmpty()) false else true,
                    isLoadingReports = if (silent && it.recentReports.isNotEmpty()) false else true,
                    errorMessage = null
                )
            }
            val machinesDef = async {
                masterRepo.getMachines(
                    page = 1,
                    pageSize = AppConstants.MAX_DROPDOWN_PAGE_SIZE,
                    status = MachineStatuses.OPERASIONAL
                )
            }
            val reportsDef = async {
                workflowRepo.getDamageReports(
                    cursor = null,
                    search = _uiState.value.searchQuery
                )
            }

            val machinesRes = machinesDef.await()
            val reportsRes = reportsDef.await()
            hasInitialized = true

            _uiState.update { state ->
                var next = state.copy(isLoadingMachines = false, isLoadingReports = false)
                if (machinesRes is ApiResult.Success) {
                    next = next.copy(operationalMachines = machinesRes.data.items)
                } else if (machinesRes is ApiResult.Error) {
                    next = next.copy(errorMessage = machinesRes.error.message)
                }

                if (reportsRes is ApiResult.Success) {
                    next = next.copy(
                        recentReports = reportsRes.data.items,
                        hasMore = reportsRes.data.hasMore,
                        nextCursor = reportsRes.data.nextCursor
                    )
                } else if (reportsRes is ApiResult.Error && next.errorMessage == null) {
                    next = next.copy(errorMessage = reportsRes.error.message)
                }
                next
            }
        }
    }

    fun onSearchChange(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
        val trimmed = query.trim()
        if (trimmed.isNotEmpty() && trimmed.length < AppConstants.MIN_SEARCH_LENGTH) return
        searchJob?.cancel()
        searchJob = viewModelScope.launch {
            delay(350)
            loadReports(reset = true)
        }
    }

    fun loadReports(reset: Boolean = true) {
        val current = _uiState.value
        val cursor = if (reset) null else current.nextCursor
        if (!reset && (!current.hasMore || current.isLoadingMore)) return

        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isLoadingReports = reset,
                    isLoadingMore = !reset,
                    errorMessage = null
                )
            }
            when (val res = workflowRepo.getDamageReports(cursor = cursor, search = current.searchQuery)) {
                is ApiResult.Success -> {
                    val combined = if (reset) res.data.items else (current.recentReports + res.data.items).distinctBy { it.reportId }
                    _uiState.update {
                        it.copy(
                            isLoadingReports = false,
                            isLoadingMore = false,
                            recentReports = combined,
                            hasMore = res.data.hasMore,
                            nextCursor = res.data.nextCursor
                        )
                    }
                }
                is ApiResult.Error -> {
                    _uiState.update {
                        it.copy(isLoadingReports = false, isLoadingMore = false, errorMessage = res.error.message)
                    }
                }
            }
        }
    }

    fun submitReport(machineId: Int?, description: String, onSuccess: () -> Unit) {
        val trimmed = description.trim()
        val err = when {
            machineId == null -> "Mesin operasional wajib dipilih."
            trimmed.length !in 5..1000 -> "Deskripsi kerusakan harus antara 5 sampai 1000 karakter."
            else -> null
        }
        if (err != null) {
            _uiState.update { it.copy(errorMessage = err) }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true, errorMessage = null, successMessage = null) }
            when (val res = workflowRepo.createDamageReport(machineId!!, trimmed)) {
                is ApiResult.Success -> {
                    _uiState.update {
                        it.copy(
                            isSubmitting = false,
                            successMessage = "Laporan kerusakan '${res.data.machineName}' berhasil dikirim."
                        )
                    }
                    onSuccess()
                    refreshAll()
                }
                is ApiResult.Error -> {
                    _uiState.update { it.copy(isSubmitting = false, errorMessage = res.error.message) }
                }
            }
        }
    }

    fun clearMessages() = _uiState.update { it.copy(errorMessage = null, successMessage = null) }
}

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

class RepairSchedulesViewModel(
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
        val totalDays = ChronoUnit.DAYS.between(from, to) + 1
        val err = when {
            from.isAfter(to) -> "Tanggal mulai tidak boleh melebihi tanggal akhir."
            totalDays > AppConstants.MAX_LIST_RANGE_DAYS ->
                "Rentang tanggal maksimal adalah ${AppConstants.MAX_LIST_RANGE_DAYS} hari."
            else -> null
        }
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
                    val combined = if (reset) res.data.items else (s.schedules + res.data.items).distinctBy { it.scheduleId }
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
                    _uiState.update { it.copy(isLoading = false, isLoadingMore = false, errorMessage = res.error.message) }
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
                        it.copy(isSubmitting = false, successMessage = "Laporan ditolak. Mesin kembali Operasional.")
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