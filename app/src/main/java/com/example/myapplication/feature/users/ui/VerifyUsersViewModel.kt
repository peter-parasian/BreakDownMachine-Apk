package com.example.myapplication.feature.users.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.myapplication.core.common.ApiResult
import com.example.myapplication.core.common.UserRoles
import com.example.myapplication.core.storage.SessionManager
import com.example.myapplication.feature.users.data.ApproveUserRequest
import com.example.myapplication.feature.users.data.UserRepository
import com.example.myapplication.feature.users.data.UserResponse
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class VerifyUsersUiState(
    val items: List<UserResponse> = emptyList(),
    val page: Int = 1,
    val totalItems: Int = 0,
    val totalPages: Int = 1,
    val isLoading: Boolean = true,
    val isSubmitting: Boolean = false,
    val errorMessage: String? = null,
    val successMessage: String? = null
)

@HiltViewModel
class VerifyUsersViewModel @Inject constructor(
    private val userRepo: UserRepository,
    private val sessionManager: SessionManager
) : ViewModel() {

    private val _uiState = MutableStateFlow(VerifyUsersUiState())
    val uiState: StateFlow<VerifyUsersUiState> = _uiState.asStateFlow()
    private var hasInitialized = false

    init {
        load(page = 1)
    }

    fun onScreenVisible() {
        if (hasInitialized && !_uiState.value.isLoading && !_uiState.value.isSubmitting) {
            load(page = _uiState.value.page, silent = true)
        }
    }

    fun load(page: Int = _uiState.value.page, silent: Boolean = false) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = !silent, errorMessage = null, page = page) }
            when (val res = userRepo.getUsers(page = page, isVerified = false)) {
                is ApiResult.Success -> {
                    hasInitialized = true
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            items = res.data.items,
                            page = res.data.page,
                            totalItems = res.data.totalItems,
                            totalPages = maxOf(1, res.data.totalPages)
                        )
                    }
                    sessionManager.updateUnverifiedUsersCount(res.data.totalItems)
                }
                is ApiResult.Error -> {
                    hasInitialized = true
                    _uiState.update {
                        it.copy(isLoading = false, errorMessage = res.error.message)
                    }
                }
            }
        }
    }

    fun verifyUser(
        userId: Int,
        roleCode: String,
        departmentId: Int?,
        lineId: Int?
    ) {
        if (_uiState.value.isSubmitting) return
        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true, errorMessage = null, successMessage = null) }
            val req = ApproveUserRequest(
                isVerified = true,
                role = roleCode,
                departmentId = if (roleCode == UserRoles.ADMIN || roleCode == UserRoles.SUPER_ADMIN) null else departmentId,
                lineId = if (roleCode == UserRoles.LEADER_PRODUCTION) lineId else null
            )
            when (val res = userRepo.updateApproval(userId, req)) {
                is ApiResult.Success -> {
                    _uiState.update {
                        it.copy(
                            isSubmitting = false,
                            successMessage = "Akun pengguna berhasil diverifikasi."
                        )
                    }
                    load(page = 1, silent = true)
                }
                is ApiResult.Error -> _uiState.update {
                    it.copy(isSubmitting = false, errorMessage = res.error.message)
                }
            }
        }
    }

    fun clearMessages() = _uiState.update { it.copy(errorMessage = null, successMessage = null) }
}