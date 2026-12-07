package com.example.myapplication.feature.workflow.ui.approval

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.myapplication.core.common.ApiResult
import com.example.myapplication.core.common.AppConstants
import com.example.myapplication.core.common.DateTimeUtils
import com.example.myapplication.core.common.MachineStatuses
import com.example.myapplication.feature.workflow.data.CreateKytReportRequest
import com.example.myapplication.feature.workflow.data.KytTechnicianResponse
import com.example.myapplication.feature.workflow.data.RepairScheduleResponse
import com.example.myapplication.feature.workflow.data.WorkflowRepository
import com.example.myapplication.feature.workflow.ui.validateDateRange
import com.example.myapplication.feature.workflow.ui.validateKytFields
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import javax.inject.Inject

data class PendingApprovalsUiState(
    val activeTab: Int = 0,
    val schedules: List<RepairScheduleResponse> = emptyList(),
    val technicians: List<KytTechnicianResponse> = emptyList(),
    val searchQuery: String = "",
    val dateFrom: LocalDate = DateTimeUtils.defaultDateFrom(),
    val dateTo: LocalDate = DateTimeUtils.todayWib(),
    val hasMore: Boolean = false,
    val nextCursor: String? = null,
    val isLoading: Boolean = true,
    val isLoadingMore: Boolean = false,
    val isSubmitting: Boolean = false,
    val errorMessage: String? = null,
    val successMessage: String? = null
)

@HiltViewModel
class PendingApprovalsViewModel @Inject constructor(
    private val workflowRepo: WorkflowRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(PendingApprovalsUiState())
    val uiState: StateFlow<PendingApprovalsUiState> = _uiState.asStateFlow()
    private var searchJob: Job? = null
    private var hasInitialized = false

    init {
        loadInitial()
    }

    fun onScreenVisible() {
        if (hasInitialized && !_uiState.value.isLoading && !_uiState.value.isLoadingMore) {
            viewModelScope.launch {
                val techRes = workflowRepo.getAllTechnicians()
                if (techRes is ApiResult.Success) {
                    _uiState.update { it.copy(technicians = techRes.data) }
                }
                fetchSchedulePages(reset = true, silent = true)
            }
        }
    }

    fun loadInitial() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            val techDef = async { workflowRepo.getAllTechnicians() }
            val techs = (techDef.await() as? ApiResult.Success)?.data ?: _uiState.value.technicians
            _uiState.update { it.copy(technicians = techs) }
            fetchSchedulePages(reset = true, silent = false)
        }
    }

    fun selectTab(tab: Int) {
        if (_uiState.value.activeTab == tab) return
        _uiState.update { it.copy(activeTab = tab, errorMessage = null) }
        loadSchedules(reset = true)
    }

    fun onSearchChange(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
        val trimmed = query.trim()
        if (trimmed.isNotEmpty() && trimmed.length < AppConstants.MIN_SEARCH_LENGTH) return
        searchJob?.cancel()
        searchJob = viewModelScope.launch {
            delay(350)
            loadSchedules(reset = true)
        }
    }

    fun setDateRange(from: LocalDate, to: LocalDate) {
        val validation = validateDateRange(from, to)
        if (validation != null) {
            _uiState.update { it.copy(errorMessage = validation) }
            return
        }
        _uiState.update { it.copy(dateFrom = from, dateTo = to, errorMessage = null) }
        loadSchedules(reset = true)
    }

    fun loadSchedules(reset: Boolean = true, silent: Boolean = false) {
        viewModelScope.launch {
            fetchSchedulePages(reset = reset, silent = silent)
        }
    }

    private suspend fun fetchSchedulePages(reset: Boolean, silent: Boolean) {
        val s = _uiState.value
        val startCursor = if (reset) null else s.nextCursor
        if (!reset && (!s.hasMore || s.isLoadingMore)) return

        _uiState.update {
            it.copy(
                isLoading = reset && !silent,
                isLoadingMore = !reset,
                errorMessage = null
            )
        }

        var cursor: String? = startCursor
        var hasMore = false
        val collected = mutableListOf<RepairScheduleResponse>()
        var pagesFetched = 0
        val maxAutoPages = if (reset && s.activeTab == 0) 5 else 1

        do {
            when (val res = workflowRepo.getRepairSchedules(
                cursor = cursor,
                pageSize = 50,
                search = s.searchQuery,
                dateFrom = DateTimeUtils.formatApiDate(s.dateFrom),
                dateTo = DateTimeUtils.formatApiDate(s.dateTo)
            )) {
                is ApiResult.Success -> {
                    collected += filterSchedules(res.data.items, s.activeTab)
                    cursor = res.data.nextCursor
                    hasMore = res.data.hasMore
                    pagesFetched++
                }
                is ApiResult.Error -> {
                    hasInitialized = true
                    _uiState.update {
                        it.copy(isLoading = false, isLoadingMore = false, errorMessage = res.error.message)
                    }
                    return
                }
            }
        } while (collected.isEmpty() && hasMore && pagesFetched < maxAutoPages && !cursor.isNullOrBlank())

        hasInitialized = true
        val combined = if (reset) collected.distinctBy { it.scheduleId }
        else (s.schedules + collected).distinctBy { it.scheduleId }

        _uiState.update {
            it.copy(
                isLoading = false,
                isLoadingMore = false,
                schedules = combined,
                hasMore = hasMore,
                nextCursor = cursor
            )
        }
    }

    private fun filterSchedules(items: List<RepairScheduleResponse>, tab: Int): List<RepairScheduleResponse> {
        return if (tab == 0) {
            items.filter { schedule ->
                (schedule.approvalStatus == null && schedule.machineStatus == MachineStatuses.PENDING) ||
                        (schedule.approvalStatus == true &&
                                schedule.machineStatus == MachineStatuses.PEMERIKSAAN &&
                                !schedule.hasKytReport)
            }
        } else {
            items
        }
    }

    fun submitKyt(request: CreateKytReportRequest, onSuccess: () -> Unit) {
        val validationError = validateKytFields(
            technicianIds = request.technicianIds,
            analysis = request.analysis,
            action = request.action,
            prepareProcess = request.prepareProcess,
            preparePrediction = request.preparePrediction,
            prepareControl = request.prepareControl,
            mainProcess = request.mainProcess,
            mainPrediction = request.mainPrediction,
            mainControl = request.mainControl,
            confirmProcess = request.confirmProcess,
            confirmPrediction = request.confirmPrediction,
            confirmControl = request.confirmControl
        )
        if (validationError != null) {
            _uiState.update { it.copy(errorMessage = validationError) }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true, errorMessage = null, successMessage = null) }
            when (val res = workflowRepo.createKytReport(request)) {
                is ApiResult.Success -> {
                    _uiState.update {
                        it.copy(
                            isSubmitting = false,
                            successMessage = "Form KYT untuk '${res.data.machineName}' berhasil dikirim."
                        )
                    }
                    onSuccess()
                    loadSchedules(reset = true)
                }
                is ApiResult.Error -> _uiState.update {
                    it.copy(isSubmitting = false, errorMessage = res.error.message)
                }
            }
        }
    }

    fun rejectSchedule(scheduleId: Int, reason: String, onSuccess: () -> Unit) {
        val trimmed = reason.trim()
        if (trimmed.length !in 3..500) {
            _uiState.update { it.copy(errorMessage = "Alasan penolakan harus antara 3 sampai 500 karakter.") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true, errorMessage = null, successMessage = null) }
            when (val res = workflowRepo.rejectRepairSchedule(scheduleId, trimmed)) {
                is ApiResult.Success -> {
                    _uiState.update {
                        it.copy(
                            isSubmitting = false,
                            successMessage = "Jadwal ditolak. Status mesin kembali Rusak."
                        )
                    }
                    onSuccess()
                    loadSchedules(reset = true)
                }
                is ApiResult.Error -> _uiState.update {
                    it.copy(isSubmitting = false, errorMessage = res.error.message)
                }
            }
        }
    }

    fun clearMessages() = _uiState.update { it.copy(errorMessage = null, successMessage = null) }
}