package com.example.myapplication.ui.state

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.myapplication.core.common.ApiResult
import com.example.myapplication.core.common.AppConstants
import com.example.myapplication.core.common.DateTimeUtils
import com.example.myapplication.core.common.MachineStatuses
import com.example.myapplication.data.dto.CreateKytReportRequest
import com.example.myapplication.data.dto.KytReportResponse
import com.example.myapplication.data.dto.RepairLogResponse
import com.example.myapplication.data.dto.RepairScheduleResponse
import com.example.myapplication.data.dto.TechnicianResponse
import com.example.myapplication.data.dto.UpdateKytReportRequest
import com.example.myapplication.data.repository.UserRepository
import com.example.myapplication.data.repository.WorkflowRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.temporal.ChronoUnit

data class PendingApprovalsUiState(
    val activeTab: Int = 0,
    val schedules: List<RepairScheduleResponse> = emptyList(),
    val technicians: List<TechnicianResponse> = emptyList(),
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

class PendingApprovalsViewModel(
    private val workflowRepo: WorkflowRepository,
    private val userRepo: UserRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(PendingApprovalsUiState())
    val uiState: StateFlow<PendingApprovalsUiState> = _uiState.asStateFlow()
    private var searchJob: Job? = null
    private var hasInitialized = false

    init {
        loadInitial()
    }

    fun onScreenVisible() {
        if (hasInitialized && !_uiState.value.isLoading && !_uiState.value.isLoadingMore) {
            viewModelScope.launch {
                val techRes = userRepo.getAllTechnicians()
                if (techRes is ApiResult.Success) {
                    _uiState.update { it.copy(technicians = techRes.data) }
                }
                fetchSchedulePages(reset = true, silent = true)
            }
        }
    }

    fun loadInitial() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            val techDef = async { userRepo.getAllTechnicians() }
            val techs = (techDef.await() as? ApiResult.Success)?.data ?: _uiState.value.technicians
            _uiState.update { it.copy(technicians = techs) }
            fetchSchedulePages(reset = true, silent = false)
        }
    }

    fun selectTab(tab: Int) {
        if (_uiState.value.activeTab == tab) return
        _uiState.update { it.copy(activeTab = tab, errorMessage = null) }
        loadSchedules(reset = true)
    }

    fun onSearchChange(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
        val trimmed = query.trim()
        if (trimmed.isNotEmpty() && trimmed.length < AppConstants.MIN_SEARCH_LENGTH) return
        searchJob?.cancel()
        searchJob = viewModelScope.launch {
            delay(350)
            loadSchedules(reset = true)
        }
    }

    fun setDateRange(from: LocalDate, to: LocalDate) {
        val validation = validateDateRange(from, to)
        if (validation != null) {
            _uiState.update { it.copy(errorMessage = validation) }
            return
        }
        _uiState.update { it.copy(dateFrom = from, dateTo = to, errorMessage = null) }
        loadSchedules(reset = true)
    }

    fun loadSchedules(reset: Boolean = true, silent: Boolean = false) {
        viewModelScope.launch {
            fetchSchedulePages(reset = reset, silent = silent)
        }
    }

    private suspend fun fetchSchedulePages(reset: Boolean, silent: Boolean) {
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
        val collected = mutableListOf<RepairScheduleResponse>()
        var pagesFetched = 0
        val maxAutoPages = if (reset && s.activeTab == 0) 5 else 1

        do {
            when (val res = workflowRepo.getRepairSchedules(
                cursor = cursor,
                pageSize = 50,
                search = s.searchQuery,
                dateFrom = DateTimeUtils.formatApiDate(s.dateFrom),
                dateTo = DateTimeUtils.formatApiDate(s.dateTo)
            )) {
                is ApiResult.Success -> {
                    collected += filterSchedules(res.data.items, s.activeTab)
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
        val combined = if (reset) collected.distinctBy { it.scheduleId }
        else (s.schedules + collected).distinctBy { it.scheduleId }

        _uiState.update {
            it.copy(
                isLoading = false,
                isLoadingMore = false,
                schedules = combined,
                hasMore = hasMore,
                nextCursor = cursor
            )
        }
    }

    private fun filterSchedules(items: List<RepairScheduleResponse>, tab: Int): List<RepairScheduleResponse> {
        return if (tab == 0) {
            items.filter { schedule ->
                (schedule.approvalStatus == null && schedule.machineStatus == MachineStatuses.PENDING) ||
                        (schedule.approvalStatus == true &&
                                schedule.machineStatus == MachineStatuses.PEMERIKSAAN &&
                                !schedule.hasKytReport)
            }
        } else {
            items
        }
    }

    fun submitKyt(request: CreateKytReportRequest, onSuccess: () -> Unit) {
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
            when (val res = workflowRepo.createKytReport(request)) {
                is ApiResult.Success -> {
                    _uiState.update {
                        it.copy(
                            isSubmitting = false,
                            successMessage = "Form KYT untuk '${res.data.machineName}' berhasil dikirim."
                        )
                    }
                    onSuccess()
                    loadSchedules(reset = true)
                }
                is ApiResult.Error -> _uiState.update { it.copy(isSubmitting = false, errorMessage = res.error.message) }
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
                        it.copy(isSubmitting = false, successMessage = "Jadwal ditolak. Status mesin kembali Rusak.")
                    }
                    onSuccess()
                    loadSchedules(reset = true)
                }
                is ApiResult.Error -> _uiState.update { it.copy(isSubmitting = false, errorMessage = res.error.message) }
            }
        }
    }

    fun clearMessages() = _uiState.update { it.copy(errorMessage = null, successMessage = null) }
}

data class KytReviewsUiState(
    val filterTab: Int = 0,
    val items: List<KytReportResponse> = emptyList(),
    val technicians: List<TechnicianResponse> = emptyList(),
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

class KytReviewsViewModel(
    private val workflowRepo: WorkflowRepository,
    private val userRepo: UserRepository,
    private val canEditPending: Boolean
) : ViewModel() {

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
                    val techRes = userRepo.getAllTechnicians()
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
                val techRes = userRepo.getAllTechnicians()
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
                        it.copy(isSubmitting = false, successMessage = "KYT disetujui. Perbaikan mesin dimulai.")
                    }
                    onSuccess()
                    load(reset = true)
                }
                is ApiResult.Error -> _uiState.update { it.copy(isSubmitting = false, errorMessage = res.error.message) }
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
                is ApiResult.Error -> _uiState.update { it.copy(isSubmitting = false, errorMessage = res.error.message) }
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
                    _uiState.update { it.copy(isSubmitting = false, successMessage = "Dokumen KYT berhasil diperbarui.") }
                    onSuccess()
                    load(reset = true)
                }
                is ApiResult.Error -> _uiState.update { it.copy(isSubmitting = false, errorMessage = res.error.message) }
            }
        }
    }

    fun deletePendingKyt(kytId: Int, onSuccess: () -> Unit) {
        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true, errorMessage = null, successMessage = null) }
            when (val res = workflowRepo.deleteKytReport(kytId)) {
                is ApiResult.Success -> {
                    _uiState.update { it.copy(isSubmitting = false, successMessage = "Dokumen KYT berhasil dihapus.") }
                    onSuccess()
                    load(reset = true)
                }
                is ApiResult.Error -> _uiState.update { it.copy(isSubmitting = false, errorMessage = res.error.message) }
            }
        }
    }

    fun clearMessages() = _uiState.update { it.copy(errorMessage = null, successMessage = null) }
}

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

class CompletedRepairsViewModel(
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
                    val combined = if (reset) res.data.items else (s.items + res.data.items).distinctBy { it.logId }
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
                    _uiState.update { it.copy(isLoading = false, isLoadingMore = false, errorMessage = res.error.message) }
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
                is ApiResult.Error -> _uiState.update { it.copy(isSubmitting = false, errorMessage = res.error.message) }
            }
        }
    }

    fun clearMessages() = _uiState.update { it.copy(errorMessage = null, successMessage = null) }
}

private fun validateDateRange(from: LocalDate, to: LocalDate): String? {
    val totalDays = ChronoUnit.DAYS.between(from, to) + 1
    return when {
        from.isAfter(to) -> "Tanggal mulai tidak boleh melebihi tanggal akhir."
        totalDays > AppConstants.MAX_LIST_RANGE_DAYS ->
            "Rentang tanggal maksimal adalah ${AppConstants.MAX_LIST_RANGE_DAYS} hari."
        else -> null
    }
}

private fun validateKytFields(
    technicianIds: List<Int>,
    analysis: String,
    action: String,
    prepareProcess: String,
    preparePrediction: String,
    prepareControl: String,
    mainProcess: String,
    mainPrediction: String,
    mainControl: String,
    confirmProcess: String,
    confirmPrediction: String,
    confirmControl: String
): String? {
    fun invalidText(v: String) = v.trim().length !in 2..1000
    return when {
        technicianIds.isEmpty() -> "Minimal satu teknisi wajib dipilih."
        invalidText(analysis) -> "Analisis masalah wajib diisi (2–1000 karakter)."
        invalidText(action) -> "Tindakan perbaikan wajib diisi (2–1000 karakter)."
        invalidText(prepareProcess) -> "Tahap Persiapan: Proses wajib diisi (2–1000 karakter)."
        invalidText(preparePrediction) -> "Tahap Persiapan: Prediksi Bahaya wajib diisi (2–1000 karakter)."
        invalidText(prepareControl) -> "Tahap Persiapan: Pengendalian wajib diisi (2–1000 karakter)."
        invalidText(mainProcess) -> "Tahap Pelaksanaan: Proses wajib diisi (2–1000 karakter)."
        invalidText(mainPrediction) -> "Tahap Pelaksanaan: Prediksi Bahaya wajib diisi (2–1000 karakter)."
        invalidText(mainControl) -> "Tahap Pelaksanaan: Pengendalian wajib diisi (2–1000 karakter)."
        invalidText(confirmProcess) -> "Tahap Konfirmasi: Proses wajib diisi (2–1000 karakter)."
        invalidText(confirmPrediction) -> "Tahap Konfirmasi: Prediksi Bahaya wajib diisi (2–1000 karakter)."
        invalidText(confirmControl) -> "Tahap Konfirmasi: Pengendalian wajib diisi (2–1000 karakter)."
        else -> null
    }
}