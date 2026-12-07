package com.example.myapplication.feature.masterdata.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.myapplication.core.common.ApiResult
import com.example.myapplication.core.common.AppConstants
import com.example.myapplication.feature.masterdata.data.DepartmentResponse
import com.example.myapplication.feature.masterdata.data.LineResponse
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

data class ProductionLinesUiState(
    val items: List<LineResponse> = emptyList(),
    val departments: List<DepartmentResponse> = emptyList(),
    val filterDepartmentId: Int? = null,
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
class ProductionLinesViewModel @Inject constructor(
    private val masterRepo: MasterDataRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(ProductionLinesUiState())
    val uiState: StateFlow<ProductionLinesUiState> = _uiState.asStateFlow()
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
            val deptsDef = async { masterRepo.getAllDepartments() }
            val linesDef = async {
                masterRepo.getLines(
                    page = _uiState.value.page,
                    departmentId = _uiState.value.filterDepartmentId,
                    search = _uiState.value.searchQuery
                )
            }
            val deptsRes = deptsDef.await()
            val linesRes = linesDef.await()
            hasInitialized = true

            _uiState.update { state ->
                val depts = (deptsRes as? ApiResult.Success)?.data ?: state.departments
                val deptErr = (deptsRes as? ApiResult.Error)?.error?.message
                when (linesRes) {
                    is ApiResult.Success -> state.copy(
                        isLoading = false,
                        departments = depts,
                        items = linesRes.data.items,
                        page = linesRes.data.page,
                        pageSize = linesRes.data.pageSize,
                        totalItems = linesRes.data.totalItems,
                        totalPages = maxOf(1, linesRes.data.totalPages),
                        errorMessage = deptErr
                    )
                    is ApiResult.Error -> state.copy(
                        isLoading = false,
                        departments = depts,
                        errorMessage = linesRes.error.message
                    )
                }
            }
        }
    }

    fun load(page: Int = _uiState.value.page) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null, page = page) }
            val deptsDef = if (page == 1) async { masterRepo.getAllDepartments() } else null
            val linesRes = masterRepo.getLines(
                page = page,
                departmentId = _uiState.value.filterDepartmentId,
                search = _uiState.value.searchQuery
            )
            val deptsRes = deptsDef?.await()

            _uiState.update { state ->
                val depts = (deptsRes as? ApiResult.Success)?.data ?: state.departments
                when (linesRes) {
                    is ApiResult.Success -> state.copy(
                        isLoading = false,
                        departments = depts,
                        items = linesRes.data.items,
                        page = linesRes.data.page,
                        pageSize = linesRes.data.pageSize,
                        totalItems = linesRes.data.totalItems,
                        totalPages = maxOf(1, linesRes.data.totalPages)
                    )
                    is ApiResult.Error -> state.copy(
                        isLoading = false,
                        departments = depts,
                        errorMessage = linesRes.error.message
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

    fun setDepartmentFilter(departmentId: Int?) {
        _uiState.update { it.copy(filterDepartmentId = departmentId) }
        load(page = 1)
    }

    fun create(departmentId: Int?, name: String, onSuccess: () -> Unit = {}) {
        val trimmed = name.trim()
        val err = when {
            departmentId == null -> "Unit bisnis wajib dipilih."
            trimmed.length !in 2..100 -> "Nama lini harus antara 2 sampai 100 karakter."
            else -> null
        }
        if (err != null) {
            _uiState.update { it.copy(errorMessage = err) }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true, errorMessage = null, successMessage = null) }
            when (val res = masterRepo.createLine(departmentId!!, trimmed)) {
                is ApiResult.Success -> {
                    _uiState.update {
                        it.copy(
                            isSubmitting = false,
                            successMessage = "Lini '${res.data.name}' berhasil ditambahkan."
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

    fun update(id: Int, departmentId: Int?, name: String, onSuccess: () -> Unit = {}) {
        val trimmed = name.trim()
        val err = when {
            departmentId == null -> "Unit bisnis wajib dipilih."
            trimmed.length !in 2..100 -> "Nama lini harus antara 2 sampai 100 karakter."
            else -> null
        }
        if (err != null) {
            _uiState.update { it.copy(errorMessage = err) }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true, errorMessage = null, successMessage = null) }
            when (val res = masterRepo.updateLine(id, departmentId!!, trimmed)) {
                is ApiResult.Success -> {
                    _uiState.update {
                        it.copy(
                            isSubmitting = false,
                            successMessage = "Lini produksi berhasil diperbarui."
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
            when (val res = masterRepo.deleteLine(id)) {
                is ApiResult.Success -> {
                    _uiState.update {
                        it.copy(
                            isSubmitting = false,
                            successMessage = "Lini produksi berhasil dihapus."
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