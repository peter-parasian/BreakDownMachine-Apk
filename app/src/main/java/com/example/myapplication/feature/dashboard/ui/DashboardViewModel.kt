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
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.temporal.ChronoUnit
import javax.inject.Inject

data class DashboardUiState(
    val selectedPeriod: DashboardPeriod = DashboardPeriod.LAST_7_DAYS,
    val byLineTop: Int = 10,
    val repairTotalTop: Int = 10,
    val repairTechTop: Int = 10,
    val isLoadingByLine: Boolean = false,
    val isLoadingRepairTotal: Boolean = false,
    val isLoadingRepairTech: Boolean = false,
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

    private var loadJob: Job? = null
    private var byLineJob: Job? = null
    private var repairTotalJob: Job? = null
    private var repairTechJob: Job? = null

    init {
        load(isRefresh = false)
    }

    fun load(isRefresh: Boolean = false) {
        loadJob?.cancel()
        byLineJob?.cancel()
        repairTotalJob?.cancel()
        repairTechJob?.cancel()

        val current = _uiState.value
        loadJob = viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isLoading = !isRefresh && it.bundle == null,
                    isRefreshing = isRefresh || it.bundle != null,
                    isLoadingByLine = false,
                    isLoadingRepairTotal = false,
                    isLoadingRepairTech = false,
                    errorMessage = null
                )
            }
            when (
                val res = dashboardRepository.loadDashboardBundle(
                    period = current.selectedPeriod,
                    byLineTop = current.byLineTop,
                    repairTechTop = current.repairTechTop,
                    repairTotalTop = current.repairTotalTop
                )
            ) {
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

    fun selectByLineTop(top: Int) {
        val previous = _uiState.value.byLineTop
        if (previous == top) return
        val period = _uiState.value.selectedPeriod
        byLineJob?.cancel()
        _uiState.update { it.copy(byLineTop = top, isLoadingByLine = true, errorMessage = null) }
        byLineJob = viewModelScope.launch {
            when (val res = dashboardRepository.getBreakdownByLine(period, top)) {
                is ApiResult.Success -> _uiState.update {
                    it.copy(
                        isLoadingByLine = false,
                        bundle = it.bundle?.copy(breakdownByLine = res.data)
                    )
                }
                is ApiResult.Error -> _uiState.update {
                    it.copy(
                        byLineTop = previous,
                        isLoadingByLine = false,
                        errorMessage = res.error.message
                    )
                }
            }
        }
    }

    fun selectRepairTotalTop(top: Int) {
        val previous = _uiState.value.repairTotalTop
        if (previous == top) return
        val period = _uiState.value.selectedPeriod
        repairTotalJob?.cancel()
        _uiState.update { it.copy(repairTotalTop = top, isLoadingRepairTotal = true, errorMessage = null) }
        repairTotalJob = viewModelScope.launch {
            when (val res = dashboardRepository.getRepairTotal(period, top)) {
                is ApiResult.Success -> _uiState.update {
                    it.copy(
                        isLoadingRepairTotal = false,
                        bundle = it.bundle?.copy(repairTotal = res.data)
                    )
                }
                is ApiResult.Error -> _uiState.update {
                    it.copy(
                        repairTotalTop = previous,
                        isLoadingRepairTotal = false,
                        errorMessage = res.error.message
                    )
                }
            }
        }
    }

    fun selectRepairTechTop(top: Int) {
        val previous = _uiState.value.repairTechTop
        if (previous == top) return
        val period = _uiState.value.selectedPeriod
        repairTechJob?.cancel()
        _uiState.update { it.copy(repairTechTop = top, isLoadingRepairTech = true, errorMessage = null) }
        repairTechJob = viewModelScope.launch {
            when (val res = dashboardRepository.getRepairTechnician(period, top)) {
                is ApiResult.Success -> _uiState.update {
                    it.copy(
                        isLoadingRepairTech = false,
                        bundle = it.bundle?.copy(repairTechnician = res.data)
                    )
                }
                is ApiResult.Error -> _uiState.update {
                    it.copy(
                        repairTechTop = previous,
                        isLoadingRepairTech = false,
                        errorMessage = res.error.message
                    )
                }
            }
        }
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
            start == null || end == null -> "Tanggal mulai dan tanggal akhir wajib diisi."
            parsedStart == null -> "Format tanggal mulai tidak valid (YYYY-MM-DD)."
            parsedEnd == null -> "Format tanggal akhir tidak valid (YYYY-MM-DD)."
            parsedStart.isAfter(parsedEnd) ->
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