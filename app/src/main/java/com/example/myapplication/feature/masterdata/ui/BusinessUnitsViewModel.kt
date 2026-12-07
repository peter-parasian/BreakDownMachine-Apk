package com.example.myapplication.feature.masterdata.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.myapplication.core.common.ApiResult
import com.example.myapplication.core.common.AppConstants
import com.example.myapplication.feature.masterdata.data.DepartmentResponse
import com.example.myapplication.feature.masterdata.data.MasterDataRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class BusinessUnitsUiState(
    val items: List<DepartmentResponse> = emptyList(),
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
class BusinessUnitsViewModel @Inject constructor(
    private val masterRepo: MasterDataRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(BusinessUnitsUiState())
    val uiState: StateFlow<BusinessUnitsUiState> = _uiState.asStateFlow()
    private var searchJob: Job? = null
    private var hasInitialized = false

    init {
        load(page = 1)
    }

    fun onScreenVisible() {
        if (hasInitialized && !_uiState.value.isLoading) {
            load(page = _uiState.value.page, silent = true)
        }
    }

    fun load(page: Int = _uiState.value.page, silent: Boolean = false) {
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isLoading = !silent,
                    errorMessage = null,
                    page = page
                )
            }
            when (val res = masterRepo.getDepartments(page = page, search = _uiState.value.searchQuery)) {
                is ApiResult.Success -> {
                    hasInitialized = true
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            items = res.data.items,
                            page = res.data.page,
                            pageSize = res.data.pageSize,
                            totalItems = res.data.totalItems,
                            totalPages = maxOf(1, res.data.totalPages)
                        )
                    }
                }
                is ApiResult.Error -> {
                    hasInitialized = true
                    _uiState.update { it.copy(isLoading = false, errorMessage = res.error.message) }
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

    fun create(name: String, onSuccess: () -> Unit = {}) {
        val trimmed = name.trim()
        if (trimmed.length !in 2..100) {
            _uiState.update { it.copy(errorMessage = "Nama unit bisnis harus antara 2 sampai 100 karakter.") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true, errorMessage = null, successMessage = null) }
            when (val res = masterRepo.createDepartment(trimmed)) {
                is ApiResult.Success -> {
                    _uiState.update {
                        it.copy(
                            isSubmitting = false,
                            successMessage = "Unit bisnis '${res.data.name}' ditambahkan."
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

    fun update(id: Int, name: String, onSuccess: () -> Unit = {}) {
        val trimmed = name.trim()
        if (trimmed.length !in 2..100) {
            _uiState.update { it.copy(errorMessage = "Nama unit bisnis harus antara 2 sampai 100 karakter.") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true, errorMessage = null, successMessage = null) }
            when (val res = masterRepo.updateDepartment(id, trimmed)) {
                is ApiResult.Success -> {
                    _uiState.update {
                        it.copy(
                            isSubmitting = false,
                            successMessage = "Unit bisnis berhasil diperbarui."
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
            when (val res = masterRepo.deleteDepartment(id)) {
                is ApiResult.Success -> {
                    _uiState.update {
                        it.copy(
                            isSubmitting = false,
                            successMessage = "Unit bisnis berhasil dihapus."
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