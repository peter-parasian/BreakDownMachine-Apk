package com.example.myapplication.feature.workflow.ui.repairlog

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.myapplication.core.common.ApiResult
import com.example.myapplication.feature.workflow.data.RepairLogResponse
import com.example.myapplication.feature.workflow.data.WorkflowRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class InProgressRepairItem(
    val log: RepairLogResponse,
    val reporterName: String
)

data class CompletedRepairsUiState(
    val items: List<InProgressRepairItem> = emptyList(),
    val searchQuery: String = "",
    val isLoading: Boolean = true,
    val completingId: Int? = null,
    val errorMessage: String? = null,
    val successMessage: String? = null
)

@HiltViewModel
class CompletedRepairsViewModel @Inject constructor(
    private val workflowRepo: WorkflowRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(CompletedRepairsUiState())
    val uiState: StateFlow<CompletedRepairsUiState> = _uiState.asStateFlow()
    private var hasInitialized = false

    init {
        load()
    }

    fun onScreenVisible() {
        if (hasInitialized && !_uiState.value.isLoading && _uiState.value.completingId == null) {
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
                    isLoading = !silent && it.items.isEmpty(),
                    errorMessage = null
                )
            }
            val logsDef = async { workflowRepo.getAllRepairLogs(isCompleted = false) }
            val reportsDef = async { workflowRepo.getAllDamageReports() }
            val logsRes = logsDef.await()
            val reportsRes = reportsDef.await()
            hasInitialized = true

            when {
                logsRes is ApiResult.Error -> _uiState.update {
                    it.copy(isLoading = false, errorMessage = logsRes.error.message)
                }
                reportsRes is ApiResult.Error -> _uiState.update {
                    it.copy(isLoading = false, errorMessage = reportsRes.error.message)
                }
                logsRes is ApiResult.Success && reportsRes is ApiResult.Success -> {
                    val reportMap = reportsRes.data.associateBy { it.reportId }
                    val inProgress = logsRes.data
                        .filter { it.repairCompletionTime == null }
                        .map { l ->
                            InProgressRepairItem(
                                log = l,
                                reporterName = reportMap[l.reportId]?.reportedByName ?: "-"
                            )
                        }
                    _uiState.update { it.copy(isLoading = false, items = inProgress) }
                }
            }
        }
    }

    fun completeRepair(log: RepairLogResponse) {
        if (_uiState.value.completingId != null) return
        viewModelScope.launch {
            _uiState.update { it.copy(completingId = log.logId, errorMessage = null, successMessage = null) }
            when (val res = workflowRepo.completeRepairLog(log.logId)) {
                is ApiResult.Success -> {
                    _uiState.update {
                        it.copy(
                            completingId = null,
                            successMessage = "Mesin ${log.machineName} kembali berstatus Operasional."
                        )
                    }
                    load(silent = true)
                }
                is ApiResult.Error -> _uiState.update {
                    it.copy(completingId = null, errorMessage = res.error.message)
                }
            }
        }
    }

    fun clearMessages() = _uiState.update { it.copy(errorMessage = null, successMessage = null) }
}