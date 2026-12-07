package com.example.myapplication.feature.workflow.ui.report

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.myapplication.core.common.ApiResult
import com.example.myapplication.core.common.AppConstants
import com.example.myapplication.feature.workflow.data.DamageReportResponse
import com.example.myapplication.feature.workflow.data.WorkflowMachineResponse
import com.example.myapplication.feature.workflow.data.WorkflowRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ReportDamageUiState(
    val operationalMachines: List<WorkflowMachineResponse> = emptyList(),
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

@HiltViewModel
class ReportDamageViewModel @Inject constructor(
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
            val machinesDef = async { workflowRepo.getOperationalMachines() }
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
                    next = next.copy(operationalMachines = machinesRes.data)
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
                    val combined = if (reset) res.data.items
                    else (current.recentReports + res.data.items).distinctBy { it.reportId }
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
                        it.copy(
                            isLoadingReports = false,
                            isLoadingMore = false,
                            errorMessage = res.error.message
                        )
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