package com.example.myapplication.feature.workflow.ui.schedule

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.myapplication.core.common.ApiResult
import com.example.myapplication.core.common.DateTimeUtils
import com.example.myapplication.core.common.MachineStatuses
import com.example.myapplication.feature.workflow.data.DamageReportResponse
import com.example.myapplication.feature.workflow.data.WorkflowRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalTime
import javax.inject.Inject

data class RepairSchedulesUiState(
    val pendingReports: List<DamageReportResponse> = emptyList(),
    val searchQuery: String = "",
    val isLoading: Boolean = true,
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
    private var hasInitialized = false

    init {
        load()
    }

    fun onScreenVisible() {
        if (hasInitialized && !_uiState.value.isLoading && !_uiState.value.isSubmitting) {
            load(silent = true)
        }
    }

    fun onSearchChange(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
    }

    fun load(silent: Boolean = false) {
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isLoading = !silent && it.pendingReports.isEmpty(),
                    errorMessage = null
                )
            }
            val reportsDef = async { workflowRepo.getAllDamageReports() }
            val schedulesDef = async { workflowRepo.getAllRepairSchedules() }
            val reportsRes = reportsDef.await()
            val schedulesRes = schedulesDef.await()
            hasInitialized = true

            when {
                reportsRes is ApiResult.Error -> _uiState.update {
                    it.copy(isLoading = false, errorMessage = reportsRes.error.message)
                }
                schedulesRes is ApiResult.Error -> _uiState.update {
                    it.copy(isLoading = false, errorMessage = schedulesRes.error.message)
                }
                reportsRes is ApiResult.Success && schedulesRes is ApiResult.Success -> {
                    val activeScheduleReportIds = schedulesRes.data
                        .filter { it.approvalStatus == null || it.approvalStatus == true }
                        .map { it.reportId }
                        .toSet()

                    val pending = reportsRes.data.filter { r ->
                        if (r.machineStatus != MachineStatuses.RUSAK) return@filter false
                        if (r.status == null) return@filter true
                        r.status == true && r.reportId !in activeScheduleReportIds
                    }
                    _uiState.update { it.copy(isLoading = false, pendingReports = pending) }
                }
            }
        }
    }

    fun createSchedule(
        reportId: Int,
        scheduleDate: LocalDate,
        description: String,
        onSuccess: () -> Unit
    ) {
        val trimmed = description.trim()
        val err = when {
            scheduleDate.isBefore(DateTimeUtils.todayWib()) ->
                "Tanggal perbaikan tidak boleh di masa lalu."
            trimmed.length !in 5..1000 ->
                "Deskripsi perbaikan harus antara 5 sampai 1000 karakter."
            else -> null
        }
        if (err != null) {
            _uiState.update { it.copy(errorMessage = err) }
            return
        }

        val isoUtc = DateTimeUtils.buildScheduleDateUtcIso(scheduleDate, LocalTime.MIDNIGHT)
        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true, errorMessage = null, successMessage = null) }
            when (val res = workflowRepo.createRepairSchedule(reportId, isoUtc, trimmed)) {
                is ApiResult.Success -> {
                    _uiState.update {
                        it.copy(
                            isSubmitting = false,
                            successMessage = "Jadwal perbaikan telah diteruskan ke Leader Maintenance."
                        )
                    }
                    onSuccess()
                    load(silent = true)
                }
                is ApiResult.Error -> _uiState.update {
                    it.copy(isSubmitting = false, errorMessage = res.error.message)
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
                            successMessage = "Alasan penolakan telah dikirim ke Leader Production."
                        )
                    }
                    onSuccess()
                    load(silent = true)
                }
                is ApiResult.Error -> _uiState.update {
                    it.copy(isSubmitting = false, errorMessage = res.error.message)
                }
            }
        }
    }

    fun clearMessages() = _uiState.update { it.copy(errorMessage = null, successMessage = null) }
}