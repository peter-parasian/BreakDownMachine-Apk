package com.example.myapplication.feature.workflow.ui.report

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.myapplication.core.common.ApiResult
import com.example.myapplication.feature.workflow.data.WorkflowMachineResponse
import com.example.myapplication.feature.workflow.data.WorkflowRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ReportDamageUiState(
    val operationalMachines: List<WorkflowMachineResponse> = emptyList(),
    val isLoadingMachines: Boolean = true,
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
    private var hasInitialized = false

    init {
        loadMachines()
    }

    fun onScreenVisible() {
        if (hasInitialized && !_uiState.value.isLoadingMachines && !_uiState.value.isSubmitting) {
            loadMachines(silent = true)
        }
    }

    fun loadMachines(silent: Boolean = false) {
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isLoadingMachines = if (silent && it.operationalMachines.isNotEmpty()) false else true,
                    errorMessage = null
                )
            }
            when (val res = workflowRepo.getOperationalMachines()) {
                is ApiResult.Success -> {
                    hasInitialized = true
                    _uiState.update {
                        it.copy(isLoadingMachines = false, operationalMachines = res.data)
                    }
                }
                is ApiResult.Error -> {
                    hasInitialized = true
                    _uiState.update {
                        it.copy(isLoadingMachines = false, errorMessage = res.error.message)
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
                            successMessage = "Laporan kerusakan berhasil dikirim ke Manager Production untuk penjadwalan."
                        )
                    }
                    onSuccess()
                    loadMachines(silent = true)
                }
                is ApiResult.Error -> {
                    _uiState.update { it.copy(isSubmitting = false, errorMessage = res.error.message) }
                }
            }
        }
    }

    fun clearMessages() = _uiState.update { it.copy(errorMessage = null, successMessage = null) }
}