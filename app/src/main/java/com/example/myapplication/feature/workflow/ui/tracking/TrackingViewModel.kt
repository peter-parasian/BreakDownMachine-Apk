package com.example.myapplication.feature.workflow.ui.tracking

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.myapplication.core.common.ApiResult
import com.example.myapplication.core.common.AppConstants
import com.example.myapplication.core.common.DateTimeUtils
import com.example.myapplication.feature.workflow.data.DamageReportTrackingDetailResponse
import com.example.myapplication.feature.workflow.data.DamageReportTrackingSummaryResponse
import com.example.myapplication.feature.workflow.data.WorkflowRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import javax.inject.Inject

enum class TrackingStatusTab(val key: String, val label: String) {
    ALL("all", "Semua"),
    ACTIVE("active", "Berjalan"),
    MINE("mine", "Tindakan Saya"),
    CLOSED("closed", "Selesai / Ditolak")
}

data class TrackingUiState(
    val items: List<DamageReportTrackingSummaryResponse> = emptyList(),
    val nextCursor: String? = null,
    val hasMore: Boolean = false,
    val isLoading: Boolean = true,
    val isLoadingMore: Boolean = false,
    val errorMessage: String? = null,

    // Filters
    val activeTab: TrackingStatusTab = TrackingStatusTab.ALL,
    val selectedStage: String = "",
    val selectedLineId: Int? = null,
    val selectedMachineId: Int? = null,
    val searchInput: String = "",
    val appliedSearch: String = "",
    val dateFrom: LocalDate = DateTimeUtils.defaultDateFrom(),
    val dateTo: LocalDate = DateTimeUtils.todayWib(),
    val pageSize: Int = AppConstants.DEFAULT_CURSOR_PAGE_SIZE,

    // Detail Modal State
    val activeReportId: Int? = null,
    val activeSummary: DamageReportTrackingSummaryResponse? = null,
    val detailData: DamageReportTrackingDetailResponse? = null,
    val isLoadingDetail: Boolean = false,
    val detailError: String? = null
) {
    val defaultDateFrom: LocalDate get() = DateTimeUtils.defaultDateFrom()
    val defaultDateTo: LocalDate get() = DateTimeUtils.todayWib()

    val hasActiveFilters: Boolean
        get() = activeTab != TrackingStatusTab.ALL ||
                selectedStage.isNotEmpty() ||
                selectedLineId != null ||
                selectedMachineId != null ||
                appliedSearch.isNotEmpty() ||
                dateFrom != defaultDateFrom ||
                dateTo != defaultDateTo
}

@HiltViewModel
class TrackingViewModel @Inject constructor(
    private val workflowRepo: WorkflowRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(TrackingUiState())
    val uiState: StateFlow<TrackingUiState> = _uiState.asStateFlow()

    private var loadJob: Job? = null
    private var loadMoreJob: Job? = null
    private var searchDebounceJob: Job? = null
    private var detailJob: Job? = null
    private var hasInitialized = false

    init {
        loadInitial()
    }

    fun onScreenVisible() {
        val state = _uiState.value
        if (hasInitialized && !state.isLoading && !state.isLoadingMore && state.activeReportId == null) {
            loadInitial(silent = true)
        }
    }

    fun selectTab(tab: TrackingStatusTab) {
        if (_uiState.value.activeTab == tab && _uiState.value.selectedStage.isEmpty()) return
        _uiState.update { it.copy(activeTab = tab, selectedStage = "") }
        loadInitial()
    }

    fun selectStage(stageValue: String) {
        if (_uiState.value.selectedStage == stageValue) return
        _uiState.update { it.copy(selectedStage = stageValue, activeTab = TrackingStatusTab.ALL) }
        loadInitial()
    }

    fun selectLine(lineId: Int?) {
        if (_uiState.value.selectedLineId == lineId) return
        _uiState.update { it.copy(selectedLineId = lineId, selectedMachineId = null) }
        loadInitial()
    }

    fun selectMachine(machineId: Int?) {
        if (_uiState.value.selectedMachineId == machineId) return
        _uiState.update { it.copy(selectedMachineId = machineId) }
        loadInitial()
    }

    fun onSearchInputChange(value: String) {
        _uiState.update { it.copy(searchInput = value) }
        searchDebounceJob?.cancel()
        val trimmed = value.trim()
        if (trimmed.isNotEmpty() && trimmed.length < AppConstants.MIN_SEARCH_LENGTH) {
            return
        }
        searchDebounceJob = viewModelScope.launch {
            delay(350L)
            if (_uiState.value.appliedSearch != trimmed) {
                _uiState.update { it.copy(appliedSearch = trimmed) }
                loadInitial()
            }
        }
    }

    fun applyDatePreset(days: Int) {
        val end = DateTimeUtils.todayWib()
        val start = end.minusDays((days - 1).toLong())
        _uiState.update { it.copy(dateFrom = start, dateTo = end, errorMessage = null) }
        loadInitial()
    }

    fun updateDateRange(nextFrom: LocalDate, nextTo: LocalDate) {
        if (nextFrom.isAfter(nextTo)) {
            _uiState.update {
                it.copy(errorMessage = "Tanggal mulai tidak boleh lebih besar dari tanggal akhir.")
            }
            return
        }
        val diffDays = ChronoUnit.DAYS.between(nextFrom, nextTo) + 1
        if (diffDays > AppConstants.MAX_LIST_RANGE_DAYS) {
            _uiState.update {
                it.copy(errorMessage = "Maksimal rentang pencarian adalah ${AppConstants.MAX_LIST_RANGE_DAYS} hari.")
            }
            return
        }
        _uiState.update { it.copy(dateFrom = nextFrom, dateTo = nextTo, errorMessage = null) }
        loadInitial()
    }

    fun updatePageSize(newSize: Int) {
        if (_uiState.value.pageSize == newSize) return
        _uiState.update { it.copy(pageSize = newSize) }
        loadInitial()
    }

    fun resetAllFilters() {
        searchDebounceJob?.cancel()
        val freshFrom = DateTimeUtils.defaultDateFrom()
        val freshTo = DateTimeUtils.todayWib()
        _uiState.update {
            it.copy(
                activeTab = TrackingStatusTab.ALL,
                selectedStage = "",
                selectedLineId = null,
                selectedMachineId = null,
                searchInput = "",
                appliedSearch = "",
                dateFrom = freshFrom,
                dateTo = freshTo,
                errorMessage = null
            )
        }
        loadInitial()
    }

    fun loadInitial(silent: Boolean = false) {
        loadJob?.cancel()
        loadMoreJob?.cancel()
        val snapshot = _uiState.value
        val isClosedParam: Boolean? = when {
            snapshot.selectedStage.isNotEmpty() -> null
            snapshot.activeTab == TrackingStatusTab.ACTIVE || snapshot.activeTab == TrackingStatusTab.MINE -> false
            snapshot.activeTab == TrackingStatusTab.CLOSED -> true
            else -> null
        }

        loadJob = viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isLoading = !silent,
                    isLoadingMore = false,
                    errorMessage = null
                )
            }

            val result = workflowRepo.getDamageReportTracking(
                cursor = null,
                pageSize = snapshot.pageSize,
                machineId = snapshot.selectedMachineId,
                lineId = snapshot.selectedLineId,
                stage = snapshot.selectedStage.takeIf { it.isNotEmpty() },
                isClosed = isClosedParam,
                search = snapshot.appliedSearch,
                dateFrom = DateTimeUtils.formatApiDate(snapshot.dateFrom),
                dateTo = DateTimeUtils.formatApiDate(snapshot.dateTo)
            )
            hasInitialized = true

            when (result) {
                is ApiResult.Success -> {
                    val data = result.data
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            items = data.items,
                            nextCursor = data.nextCursor,
                            hasMore = data.hasMore && !data.nextCursor.isNullOrBlank()
                        )
                    }
                }
                is ApiResult.Error -> {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = result.error.message
                        )
                    }
                }
            }
        }
    }

    fun loadMore() {
        val snapshot = _uiState.value
        val cursor = snapshot.nextCursor
        if (!snapshot.hasMore || cursor.isNullOrBlank() || snapshot.isLoading || snapshot.isLoadingMore) return

        val isClosedParam: Boolean? = when {
            snapshot.selectedStage.isNotEmpty() -> null
            snapshot.activeTab == TrackingStatusTab.ACTIVE || snapshot.activeTab == TrackingStatusTab.MINE -> false
            snapshot.activeTab == TrackingStatusTab.CLOSED -> true
            else -> null
        }

        loadMoreJob = viewModelScope.launch {
            _uiState.update { it.copy(isLoadingMore = true) }
            val result = workflowRepo.getDamageReportTracking(
                cursor = cursor,
                pageSize = snapshot.pageSize,
                machineId = snapshot.selectedMachineId,
                lineId = snapshot.selectedLineId,
                stage = snapshot.selectedStage.takeIf { it.isNotEmpty() },
                isClosed = isClosedParam,
                search = snapshot.appliedSearch,
                dateFrom = DateTimeUtils.formatApiDate(snapshot.dateFrom),
                dateTo = DateTimeUtils.formatApiDate(snapshot.dateTo)
            )

            when (result) {
                is ApiResult.Success -> {
                    val data = result.data
                    _uiState.update { current ->
                        val existingIds = current.items.mapTo(HashSet()) { it.reportId }
                        val appended = data.items.filter { it.reportId !in existingIds }
                        current.copy(
                            isLoadingMore = false,
                            items = current.items + appended,
                            nextCursor = data.nextCursor,
                            hasMore = data.hasMore && !data.nextCursor.isNullOrBlank()
                        )
                    }
                }
                is ApiResult.Error -> {
                    _uiState.update {
                        it.copy(
                            isLoadingMore = false,
                            errorMessage = result.error.message
                        )
                    }
                }
            }
        }
    }

    fun openDetail(item: DamageReportTrackingSummaryResponse) {
        detailJob?.cancel()
        _uiState.update {
            it.copy(
                activeReportId = item.reportId,
                activeSummary = item,
                detailData = null,
                isLoadingDetail = true,
                detailError = null
            )
        }
        detailJob = viewModelScope.launch {
            when (val res = workflowRepo.getDamageReportTrackingDetail(item.reportId)) {
                is ApiResult.Success -> {
                    _uiState.update {
                        it.copy(
                            isLoadingDetail = false,
                            detailData = res.data,
                            activeSummary = res.data.report
                        )
                    }
                }
                is ApiResult.Error -> {
                    _uiState.update {
                        it.copy(
                            isLoadingDetail = false,
                            detailError = res.error.message
                        )
                    }
                }
            }
        }
    }

    fun closeDetail() {
        detailJob?.cancel()
        _uiState.update {
            it.copy(
                activeReportId = null,
                activeSummary = null,
                detailData = null,
                isLoadingDetail = false,
                detailError = null
            )
        }
    }

    fun clearError() {
        _uiState.update { it.copy(errorMessage = null) }
    }
}