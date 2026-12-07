package com.example.myapplication.feature.workflow.ui.repairlog

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.myapplication.core.common.ApiResult
import com.example.myapplication.core.common.AppConstants
import com.example.myapplication.core.common.DateTimeUtils
import com.example.myapplication.feature.workflow.data.RepairLogResponse
import com.example.myapplication.feature.workflow.data.WorkflowRepository
import com.example.myapplication.feature.workflow.ui.validateDateRange
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import javax.inject.Inject

data class CompletedRepairsUiState(
    val filterTab: Int = 0,
    val items: List<RepairLogResponse> = emptyList(),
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
class CompletedRepairsViewModel @Inject constructor(
    private val workflowRepo: WorkflowRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(CompletedRepairsUiState())
    val uiState: StateFlow<CompletedRepairsUiState> = _uiState.asStateFlow()
    private var hasInitialized = false

    init {
        load(reset = true)
    }

    fun onScreenVisible() {
        if (hasInitialized && !_uiState.value.isLoading && !_uiState.value.isLoadingMore) {
            load(reset = true, silent = true)
        }
    }

    fun selectTab(tab: Int) {
        if (_uiState.value.filterTab == tab) return
        _uiState.update { it.copy(filterTab = tab, errorMessage = null) }
        load(reset = true)
    }

    fun onSearchChange(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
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
        val s = _uiState.value
        val cursor = if (reset) null else s.nextCursor
        if (!reset && (!s.hasMore || s.isLoadingMore)) return

        val isCompletedFilter: Boolean? = when (s.filterTab) {
            0 -> false
            1 -> true
            else -> null
        }

        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isLoading = reset && !silent,
                    isLoadingMore = !reset,
                    errorMessage = null
                )
            }
            when (val res = workflowRepo.getRepairLogs(
                cursor = cursor,
                pageSize = AppConstants.DEFAULT_CURSOR_PAGE_SIZE,
                isCompleted = isCompletedFilter,
                dateFrom = DateTimeUtils.formatApiDate(s.dateFrom),
                dateTo = DateTimeUtils.formatApiDate(s.dateTo)
            )) {
                is ApiResult.Success -> {
                    hasInitialized = true
                    val combined = if (reset) res.data.items
                    else (s.items + res.data.items).distinctBy { it.logId }
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            isLoadingMore = false,
                            items = combined,
                            hasMore = res.data.hasMore,
                            nextCursor = res.data.nextCursor
                        )
                    }
                }
                is ApiResult.Error -> {
                    hasInitialized = true
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            isLoadingMore = false,
                            errorMessage = res.error.message
                        )
                    }
                }
            }
        }
    }

    fun completeRepair(logId: Int, onSuccess: () -> Unit) {
        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true, errorMessage = null, successMessage = null) }
            when (val res = workflowRepo.completeRepairLog(logId)) {
                is ApiResult.Success -> {
                    _uiState.update {
                        it.copy(
                            isSubmitting = false,
                            successMessage = "Perbaikan selesai dikonfirmasi. Status mesin kembali Operasional."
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

    fun clearMessages() = _uiState.update { it.copy(errorMessage = null, successMessage = null) }
}