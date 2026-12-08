package com.example.myapplication.feature.workflow.ui.kyt

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.myapplication.core.common.ApiResult
import com.example.myapplication.feature.workflow.data.KytReportResponse
import com.example.myapplication.feature.workflow.data.WorkflowRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class KytReviewViewItem(
    val kyt: KytReportResponse,
    val lineName: String,
    val damageDescription: String,
    val reporterName: String,
    val technicianNames: List<String>
)

data class KytReviewsUiState(
    val items: List<KytReviewViewItem> = emptyList(),
    val searchQuery: String = "",
    val isLoading: Boolean = true,
    val isSubmitting: Boolean = false,
    val errorMessage: String? = null,
    val successMessage: String? = null
)

@HiltViewModel
class KytReviewsViewModel @Inject constructor(
    private val workflowRepo: WorkflowRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(KytReviewsUiState())
    val uiState: StateFlow<KytReviewsUiState> = _uiState.asStateFlow()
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
                    isLoading = !silent && it.items.isEmpty(),
                    errorMessage = null
                )
            }
            val kytsDef = async { workflowRepo.getAllKytReports() }
            val reportsDef = async { workflowRepo.getAllDamageReports() }
            val kytsRes = kytsDef.await()
            val reportsRes = reportsDef.await()
            hasInitialized = true

            when {
                kytsRes is ApiResult.Error -> _uiState.update {
                    it.copy(isLoading = false, errorMessage = kytsRes.error.message)
                }
                reportsRes is ApiResult.Error -> _uiState.update {
                    it.copy(isLoading = false, errorMessage = reportsRes.error.message)
                }
                kytsRes is ApiResult.Success && reportsRes is ApiResult.Success -> {
                    val reportMap = reportsRes.data.associateBy { it.reportId }
                    val pending = kytsRes.data
                        .filter { it.approvalStatus == null }
                        .map { k ->
                            val rep = reportMap[k.reportId]
                            KytReviewViewItem(
                                kyt = k,
                                lineName = rep?.lineName ?: "-",
                                damageDescription = rep?.description ?: k.description.ifBlank { "-" },
                                reporterName = rep?.reportedByName ?: "-",
                                technicianNames = k.technicians.map { it.name }.filter { it.isNotBlank() }
                            )
                        }
                    _uiState.update { it.copy(isLoading = false, items = pending) }
                }
            }
        }
    }

    fun approve(kytId: Int, onSuccess: () -> Unit) {
        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true, errorMessage = null, successMessage = null) }
            when (val res = workflowRepo.approveKytReport(kytId)) {
                is ApiResult.Success -> {
                    _uiState.update {
                        it.copy(
                            isSubmitting = false,
                            successMessage = "KYT disetujui. Status mesin berubah menjadi Perbaikan."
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

    fun reject(kytId: Int, reason: String, onSuccess: () -> Unit) {
        val trimmed = reason.trim()
        if (trimmed.length !in 3..500) {
            _uiState.update { it.copy(errorMessage = "Alasan penolakan harus antara 3 sampai 500 karakter.") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true, errorMessage = null, successMessage = null) }
            when (val res = workflowRepo.rejectKytReport(kytId, trimmed)) {
                is ApiResult.Success -> {
                    _uiState.update {
                        it.copy(
                            isSubmitting = false,
                            successMessage = "Alasan penolakan telah dikirim ke Leader Maintenance."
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