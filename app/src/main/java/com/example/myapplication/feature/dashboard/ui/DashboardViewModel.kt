package com.example.myapplication.feature.dashboard.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.myapplication.core.common.ApiResult
import com.example.myapplication.core.common.AppConstants
import com.example.myapplication.core.common.DashboardPeriod
import com.example.myapplication.core.common.DateTimeUtils
import com.example.myapplication.core.common.SavedExportFile
import com.example.myapplication.feature.dashboard.data.DashboardBundle
import com.example.myapplication.feature.dashboard.data.DashboardRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.temporal.ChronoUnit
import javax.inject.Inject

data class DashboardUiState(
    val selectedPeriod: DashboardPeriod = DashboardPeriod.LAST_7_DAYS,
    val topLimit: Int = 10,
    val isLoading: Boolean = true,
    val isRefreshing: Boolean = false,
    val errorMessage: String? = null,
    val bundle: DashboardBundle? = null,
    val isExporting: Boolean = false,
    val exportError: String? = null,
    val exportedFile: SavedExportFile? = null
)

@HiltViewModel
class DashboardViewModel @Inject constructor(
    private val dashboardRepository: DashboardRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(DashboardUiState())
    val uiState: StateFlow<DashboardUiState> = _uiState.asStateFlow()

    init {
        load(isRefresh = false)
    }

    fun load(isRefresh: Boolean = false) {
        val current = _uiState.value
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isLoading = !isRefresh && it.bundle == null,
                    isRefreshing = isRefresh || it.bundle != null,
                    errorMessage = null
                )
            }
            when (val res = dashboardRepository.loadDashboardBundle(current.selectedPeriod, current.topLimit)) {
                is ApiResult.Success -> {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            isRefreshing = false,
                            bundle = res.data,
                            errorMessage = null
                        )
                    }
                }
                is ApiResult.Error -> {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            isRefreshing = false,
                            errorMessage = res.error.message
                        )
                    }
                }
            }
        }
    }

    fun selectPeriod(period: DashboardPeriod) {
        if (_uiState.value.selectedPeriod == period) return
        _uiState.update { it.copy(selectedPeriod = period) }
        load(isRefresh = true)
    }

    fun selectTopLimit(top: Int) {
        if (_uiState.value.topLimit == top) return
        _uiState.update { it.copy(topLimit = top) }
        load(isRefresh = true)
    }

    fun exportExcel(startDateRaw: String?, endDateRaw: String?) {
        val start = startDateRaw?.trim()?.takeIf { it.isNotEmpty() }
        val end = endDateRaw?.trim()?.takeIf { it.isNotEmpty() }

        val parsedStart = start?.let { DateTimeUtils.parseApiDate(it) }
        val parsedEnd = end?.let { DateTimeUtils.parseApiDate(it) }

        val totalDays = if (parsedStart != null && parsedEnd != null) {
            ChronoUnit.DAYS.between(parsedStart, parsedEnd) + 1
        } else 0L

        val validationError = when {
            start != null && parsedStart == null -> "Format tanggal mulai tidak valid (YYYY-MM-DD)."
            end != null && parsedEnd == null -> "Format tanggal akhir tidak valid (YYYY-MM-DD)."
            parsedStart != null && parsedEnd != null && parsedStart.isAfter(parsedEnd) ->
                "Tanggal mulai tidak boleh lebih besar dari tanggal akhir."
            totalDays > AppConstants.MAX_LIST_RANGE_DAYS ->
                "Rentang tanggal maksimal adalah ${AppConstants.MAX_LIST_RANGE_DAYS} hari."
            else -> null
        }

        if (validationError != null) {
            _uiState.update { it.copy(exportError = validationError) }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isExporting = true, exportError = null, exportedFile = null) }
            when (val res = dashboardRepository.downloadMaintenanceExcel(start, end)) {
                is ApiResult.Success -> {
                    _uiState.update { it.copy(isExporting = false, exportedFile = res.data) }
                }
                is ApiResult.Error -> {
                    _uiState.update { it.copy(isExporting = false, exportError = res.error.message) }
                }
            }
        }
    }

    fun clearExportFeedback() {
        _uiState.update { it.copy(exportError = null, exportedFile = null) }
    }
}