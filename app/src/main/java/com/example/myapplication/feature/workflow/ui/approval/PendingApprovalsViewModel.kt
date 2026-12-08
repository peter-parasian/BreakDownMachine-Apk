package com.example.myapplication.feature.workflow.ui.approval

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.myapplication.core.common.ApiResult
import com.example.myapplication.core.common.MachineStatuses
import com.example.myapplication.feature.workflow.data.CreateKytReportRequest
import com.example.myapplication.feature.workflow.data.KytTechnicianResponse
import com.example.myapplication.feature.workflow.data.RepairScheduleResponse
import com.example.myapplication.feature.workflow.data.WorkflowRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ScheduleViewItem(
    val schedule: RepairScheduleResponse,
    val damageDescription: String,
    val reporterName: String
)

data class PendingApprovalsUiState(
    val schedules: List<ScheduleViewItem> = emptyList(),
    val technicians: List<KytTechnicianResponse> = emptyList(),
    val isLoadingTechnicians: Boolean = false,
    val searchQuery: String = "",
    val isLoading: Boolean = true,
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
                    isLoading = !silent && it.schedules.isEmpty(),
                    errorMessage = null
                )
            }
            val schedulesDef = async { workflowRepo.getAllRepairSchedules() }
            val reportsDef = async { workflowRepo.getAllDamageReports() }
            val schedulesRes = schedulesDef.await()
            val reportsRes = reportsDef.await()
            hasInitialized = true

            when {
                schedulesRes is ApiResult.Error -> _uiState.update {
                    it.copy(isLoading = false, errorMessage = schedulesRes.error.message)
                }
                reportsRes is ApiResult.Error -> _uiState.update {
                    it.copy(isLoading = false, errorMessage = reportsRes.error.message)
                }
                schedulesRes is ApiResult.Success && reportsRes is ApiResult.Success -> {
                    val reportMap = reportsRes.data.associateBy { it.reportId }
                    val pending = schedulesRes.data
                        .filter { s ->
                            if (s.hasKytReport) return@filter false
                            val isInitialPending =
                                s.approvalStatus == null && s.machineStatus == MachineStatuses.PENDING
                            val isRejectedKytResubmit =
                                s.approvalStatus == true && s.machineStatus == MachineStatuses.PEMERIKSAAN
                            isInitialPending || isRejectedKytResubmit
                        }
                        .map { s ->
                            val rep = reportMap[s.reportId]
                            ScheduleViewItem(
                                schedule = s,
                                damageDescription = rep?.description ?: "-",
                                reporterName = rep?.reportedByName ?: s.createdByName
                            )
                        }
                    _uiState.update { it.copy(isLoading = false, schedules = pending) }
                }
            }
        }
    }

    fun loadTechniciansForDepartment(departmentId: Int) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingTechnicians = true, technicians = emptyList()) }
            when (val res = workflowRepo.getAllTechnicians(departmentId)) {
                is ApiResult.Success -> {
                    val filtered = res.data.filter { it.departmentId == departmentId }
                    _uiState.update {
                        it.copy(isLoadingTechnicians = false, technicians = filtered)
                    }
                }
                is ApiResult.Error -> _uiState.update {
                    it.copy(isLoadingTechnicians = false, errorMessage = res.error.message)
                }
            }
        }
    }

    fun submitKyt(request: CreateKytReportRequest, onSuccess: () -> Unit) {
        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true, errorMessage = null, successMessage = null) }
            when (val res = workflowRepo.createKytReport(request)) {
                is ApiResult.Success -> {
                    _uiState.update {
                        it.copy(
                            isSubmitting = false,
                            successMessage = "Dokumen KYT berhasil diajukan ke Manager Maintenance untuk disetujui."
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
                            successMessage = "Alasan penolakan telah dikirim ke Manager Production."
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