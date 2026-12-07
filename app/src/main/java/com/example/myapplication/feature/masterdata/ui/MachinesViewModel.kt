package com.example.myapplication.feature.masterdata.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.myapplication.core.common.ApiResult
import com.example.myapplication.core.common.AppConstants
import com.example.myapplication.feature.masterdata.data.LineResponse
import com.example.myapplication.feature.masterdata.data.MachineAssignmentRequest
import com.example.myapplication.feature.masterdata.data.MachineResponse
import com.example.myapplication.feature.masterdata.data.MasterDataRepository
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

data class MachinesUiState(
    val items: List<MachineResponse> = emptyList(),
    val lines: List<LineResponse> = emptyList(),
    val filterStatus: String? = null,
    val page: Int = 1,
    val pageSize: Int = AppConstants.DEFAULT_MASTER_PAGE_SIZE,
    val totalItems: Int = 0,
    val totalPages: Int = 1,
    val searchQuery: String = "",
    val isLoading: Boolean = true,
    val isSubmitting: Boolean = false,
    val errorMessage: String? = null,
    val successMessage: String? = null
)

@HiltViewModel
class MachinesViewModel @Inject constructor(
    private val masterRepo: MasterDataRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(MachinesUiState())
    val uiState: StateFlow<MachinesUiState> = _uiState.asStateFlow()
    private var searchJob: Job? = null
    private var hasInitialized = false

    init {
        loadInitial()
    }

    fun onScreenVisible() {
        if (hasInitialized && !_uiState.value.isLoading) {
            refreshAll(silent = true)
        }
    }

    fun loadInitial() {
        refreshAll(silent = false)
    }

    fun refreshAll(silent: Boolean = false) {
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isLoading = !silent,
                    errorMessage = null
                )
            }
            val linesDef = async { masterRepo.getAllLines() }
            val machinesDef = async {
                masterRepo.getMachines(
                    page = _uiState.value.page,
                    status = _uiState.value.filterStatus,
                    search = _uiState.value.searchQuery
                )
            }
            val linesRes = linesDef.await()
            val machinesRes = machinesDef.await()
            hasInitialized = true

            _uiState.update { state ->
                val allLines = (linesRes as? ApiResult.Success)?.data ?: state.lines
                val lineErr = (linesRes as? ApiResult.Error)?.error?.message
                when (machinesRes) {
                    is ApiResult.Success -> state.copy(
                        isLoading = false,
                        lines = allLines,
                        items = machinesRes.data.items,
                        page = machinesRes.data.page,
                        pageSize = machinesRes.data.pageSize,
                        totalItems = machinesRes.data.totalItems,
                        totalPages = maxOf(1, machinesRes.data.totalPages),
                        errorMessage = lineErr
                    )
                    is ApiResult.Error -> state.copy(
                        isLoading = false,
                        lines = allLines,
                        errorMessage = machinesRes.error.message
                    )
                }
            }
        }
    }

    fun load(page: Int = _uiState.value.page) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null, page = page) }
            val linesDef = if (page == 1) async { masterRepo.getAllLines() } else null
            val res = masterRepo.getMachines(
                page = page,
                status = _uiState.value.filterStatus,
                search = _uiState.value.searchQuery
            )
            val linesRes = linesDef?.await()

            _uiState.update { state ->
                val allLines = (linesRes as? ApiResult.Success)?.data ?: state.lines
                when (res) {
                    is ApiResult.Success -> state.copy(
                        isLoading = false,
                        lines = allLines,
                        items = res.data.items,
                        page = res.data.page,
                        pageSize = res.data.pageSize,
                        totalItems = res.data.totalItems,
                        totalPages = maxOf(1, res.data.totalPages)
                    )
                    is ApiResult.Error -> state.copy(
                        isLoading = false,
                        lines = allLines,
                        errorMessage = res.error.message
                    )
                }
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
            load(page = 1)
        }
    }

    fun setStatusFilter(status: String?) {
        _uiState.update { it.copy(filterStatus = status) }
        load(page = 1)
    }

    fun create(name: String, status: String?, selectedLines: List<LineResponse>, onSuccess: () -> Unit = {}) {
        val trimmed = name.trim()
        val err = when {
            trimmed.length !in 2..100 -> "Nama mesin harus antara 2 sampai 100 karakter."
            selectedLines.isEmpty() -> "Minimal satu lini produksi wajib dipilih."
            else -> null
        }
        if (err != null) {
            _uiState.update { it.copy(errorMessage = err) }
            return
        }
        val assignments = selectedLines.distinctBy { it.id }.map {
            MachineAssignmentRequest(departmentId = it.departmentId, lineId = it.id)
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true, errorMessage = null, successMessage = null) }
            when (val res = masterRepo.createMachine(trimmed, status, assignments)) {
                is ApiResult.Success -> {
                    _uiState.update {
                        it.copy(
                            isSubmitting = false,
                            successMessage = "Mesin '${res.data.name}' berhasil ditambahkan."
                        )
                    }
                    onSuccess()
                    load(page = 1)
                }
                is ApiResult.Error -> {
                    _uiState.update { it.copy(isSubmitting = false, errorMessage = res.error.message) }
                }
            }
        }
    }

    fun update(
        id: Int,
        name: String,
        status: String?,
        assignments: List<MachineAssignmentRequest>,
        onSuccess: () -> Unit = {}
    ) {
        val trimmed = name.trim()
        val err = when {
            trimmed.length !in 2..100 -> "Nama mesin harus antara 2 sampai 100 karakter."
            assignments.isEmpty() -> "Minimal satu penempatan lini produksi wajib ada."
            else -> null
        }
        if (err != null) {
            _uiState.update { it.copy(errorMessage = err) }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true, errorMessage = null, successMessage = null) }
            when (val res = masterRepo.updateMachine(id, trimmed, status, assignments.distinctBy { it.lineId })) {
                is ApiResult.Success -> {
                    _uiState.update {
                        it.copy(
                            isSubmitting = false,
                            successMessage = "Mesin berhasil diperbarui."
                        )
                    }
                    onSuccess()
                    load()
                }
                is ApiResult.Error -> {
                    _uiState.update { it.copy(isSubmitting = false, errorMessage = res.error.message) }
                }
            }
        }
    }

    fun delete(id: Int, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true, errorMessage = null, successMessage = null) }
            when (val res = masterRepo.deleteMachine(id)) {
                is ApiResult.Success -> {
                    _uiState.update {
                        it.copy(
                            isSubmitting = false,
                            successMessage = "Mesin berhasil dihapus."
                        )
                    }
                    onSuccess()
                    load()
                }
                is ApiResult.Error -> {
                    _uiState.update { it.copy(isSubmitting = false, errorMessage = res.error.message) }
                }
            }
        }
    }

    fun clearMessages() = _uiState.update { it.copy(errorMessage = null, successMessage = null) }
}