package com.example.myapplication.feature.workflow.ui.kyt

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.myapplication.core.common.ApiResult
import com.example.myapplication.core.common.AppConstants
import com.example.myapplication.core.common.DateTimeUtils
import com.example.myapplication.core.common.UserRoles
import com.example.myapplication.core.storage.SessionManager
import com.example.myapplication.feature.workflow.data.KytReportResponse
import com.example.myapplication.feature.workflow.data.KytTechnicianResponse
import com.example.myapplication.feature.workflow.data.UpdateKytReportRequest
import com.example.myapplication.feature.workflow.data.WorkflowRepository
import com.example.myapplication.feature.workflow.ui.validateDateRange
import com.example.myapplication.feature.workflow.ui.validateKytFields
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import javax.inject.Inject

data class KytReviewsUiState(
    val filterTab: Int = 0,
    val items: List<KytReportResponse> = emptyList(),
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
class KytReviewsViewModel @Inject constructor(
    private val workflowRepo: WorkflowRepository,
    sessionManager: SessionManager
) : ViewModel() {

    private val canEditPending: Boolean =
        sessionManager.currentUser?.role == UserRoles.LEADER_MAINTENANCE

    private val _uiState = MutableStateFlow(KytReviewsUiState())
    val uiState: StateFlow<KytReviewsUiState> = _uiState.asStateFlow()
    private var searchJob: Job? = null
    private var hasInitialized = false

    init {
        loadInitial()
    }

    fun onScreenVisible() {
        if (hasInitialized && !_uiState.value.isLoading && !_uiState.value.isLoadingMore) {
            viewModelScope.launch {
                if (canEditPending) {
                    val techRes = workflowRepo.getAllTechnicians()
                    if (techRes is ApiResult.Success) {
                        _uiState.update { it.copy(technicians = techRes.data) }
                    }
                }
                fetchKytPages(reset = true, silent = true)
            }
        }
    }

    fun loadInitial() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            if (canEditPending) {
                val techRes = workflowRepo.getAllTechnicians()
                if (techRes is ApiResult.Success) {
                    _uiState.update { it.copy(technicians = techRes.data) }
                }
            }
            fetchKytPages(reset = true, silent = false)
        }
    }

    fun selectTab(tab: Int) {
        if (_uiState.value.filterTab == tab) return
        _uiState.update { it.copy(filterTab = tab, errorMessage = null) }
        load(reset = true)
    }

    fun onSearchChange(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
        val trimmed = query.trim()
        if (trimmed.isNotEmpty() && trimmed.length < AppConstants.MIN_SEARCH_LENGTH) return
        searchJob?.cancel()
        searchJob = viewModelScope.launch {
            delay(350)
            load(reset = true)
        }
    }

    fun setDateRange(from: LocalDate, to: LocalDate) {
        val validation = validateDateRange(from, to)
        if (validation != null) {
            _uiState.update { it.copy(errorMessage = validation) }
            return
        }
        _uiState.update { it.copy(dateFrom = from, dateTo = to, errorMessage = null) }
        load(reset = true)
    }

    fun load(reset: Boolean = true, silent: Boolean = false) {
        viewModelScope.launch {
            fetchKytPages(reset = reset, silent = silent)
        }
    }

    private suspend fun fetchKytPages(reset: Boolean, silent: Boolean) {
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
        val collected = mutableListOf<KytReportResponse>()
        var pagesFetched = 0
        val maxAutoPages = if (reset && s.filterTab == 0) 5 else 1

        do {
            when (val res = workflowRepo.getKytReports(
                cursor = cursor,
                pageSize = if (s.filterTab == 0) 50 else AppConstants.DEFAULT_CURSOR_PAGE_SIZE,
                approvalStatus = when (s.filterTab) {
                    1 -> true
                    2 -> false
                    else -> null
                },
                search = s.searchQuery,
                dateFrom = DateTimeUtils.formatApiDate(s.dateFrom),
                dateTo = DateTimeUtils.formatApiDate(s.dateTo)
            )) {
                is ApiResult.Success -> {
                    collected += applyTabClientFilter(res.data.items, s.filterTab)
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
        val combined = if (reset) collected.distinctBy { it.kytId }
        else (s.items + collected).distinctBy { it.kytId }

        _uiState.update {
            it.copy(
                isLoading = false,
                isLoadingMore = false,
                items = combined,
                hasMore = hasMore,
                nextCursor = cursor
            )
        }
    }

    private fun applyTabClientFilter(items: List<KytReportResponse>, tab: Int): List<KytReportResponse> =
        if (tab == 0) items.filter { it.approvalStatus == null } else items

    fun approve(kytId: Int, onSuccess: () -> Unit) {
        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true, errorMessage = null, successMessage = null) }
            when (val res = workflowRepo.approveKytReport(kytId)) {
                is ApiResult.Success -> {
                    _uiState.update {
                        it.copy(
                            isSubmitting = false,
                            successMessage = "KYT disetujui. Perbaikan mesin dimulai."
                        )
                    }
                    onSuccess()
                    load(reset = true)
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
                        it.copy(isSubmitting = false, successMessage = "KYT ditolak.")
                    }
                    onSuccess()
                    load(reset = true)
                }
                is ApiResult.Error -> _uiState.update {
                    it.copy(isSubmitting = false, errorMessage = res.error.message)
                }
            }
        }
    }

    fun updatePendingKyt(kytId: Int, request: UpdateKytReportRequest, onSuccess: () -> Unit) {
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
            when (val res = workflowRepo.updateKytReport(kytId, request)) {
                is ApiResult.Success -> {
                    _uiState.update {
                        it.copy(isSubmitting = false, successMessage = "Dokumen KYT berhasil diperbarui.")
                    }
                    onSuccess()
                    load(reset = true)
                }
                is ApiResult.Error -> _uiState.update {
                    it.copy(isSubmitting = false, errorMessage = res.error.message)
                }
            }
        }
    }

    fun deletePendingKyt(kytId: Int, onSuccess: () -> Unit) {
        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true, errorMessage = null, successMessage = null) }
            when (val res = workflowRepo.deleteKytReport(kytId)) {
                is ApiResult.Success -> {
                    _uiState.update {
                        it.copy(isSubmitting = false, successMessage = "Dokumen KYT berhasil dihapus.")
                    }
                    onSuccess()
                    load(reset = true)
                }
                is ApiResult.Error -> _uiState.update {
                    it.copy(isSubmitting = false, errorMessage = res.error.message)
                }
            }
        }
    }

    fun clearMessages() = _uiState.update { it.copy(errorMessage = null, successMessage = null) }
}