package com.example.myapplication.ui.state

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.myapplication.core.common.ApiResult
import com.example.myapplication.core.common.UserRoles
import com.example.myapplication.core.storage.SessionManager
import com.example.myapplication.data.dto.DepartmentResponse
import com.example.myapplication.data.dto.LineResponse
import com.example.myapplication.data.dto.RegisterRequest
import com.example.myapplication.data.repository.AuthRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class LoginUiState(
    val userName: String = "",
    val password: String = "",
    val isLoading: Boolean = false,
    val errorMessage: String? = null
)

class LoginViewModel(
    private val authRepository: AuthRepository,
    private val sessionManager: SessionManager
) : ViewModel() {

    private val _uiState = MutableStateFlow(LoginUiState())
    val uiState: StateFlow<LoginUiState> = _uiState.asStateFlow()

    fun onUserNameChange(value: String) {
        _uiState.update { it.copy(userName = value, errorMessage = null) }
    }

    fun onPasswordChange(value: String) {
        _uiState.update { it.copy(password = value, errorMessage = null) }
    }

    fun clearError() {
        _uiState.update { it.copy(errorMessage = null) }
    }

    fun login() {
        val current = _uiState.value
        val trimmedUser = current.userName.trim()
        val validationError = when {
            trimmedUser.isEmpty() -> "Username wajib diisi."
            current.password.isEmpty() -> "Password wajib diisi."
            else -> null
        }

        if (validationError != null) {
            _uiState.update { it.copy(errorMessage = validationError) }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            when (val res = authRepository.login(trimmedUser, current.password)) {
                is ApiResult.Success -> {
                    _uiState.update { it.copy(isLoading = false, password = "") }
                }
                is ApiResult.Error -> {
                    _uiState.update { it.copy(isLoading = false, errorMessage = res.error.message) }
                }
            }
        }
    }

    fun saveServerUrl(url: String) {
        viewModelScope.launch {
            sessionManager.setServerBaseUrl(url)
        }
    }
}

data class RegisterUiState(
    val name: String = "",
    val userName: String = "",
    val phone: String = "",
    val roleCode: String = "",
    val selectedDepartment: DepartmentResponse? = null,
    val selectedLine: LineResponse? = null,
    val password: String = "",
    val departments: List<DepartmentResponse> = emptyList(),
    val lines: List<LineResponse> = emptyList(),
    val isLoadingDepartments: Boolean = false,
    val isLoadingLines: Boolean = false,
    val isSubmitting: Boolean = false,
    val errorMessage: String? = null,
    val successMessage: String? = null
)

class RegisterViewModel(
    private val authRepository: AuthRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(RegisterUiState())
    val uiState: StateFlow<RegisterUiState> = _uiState.asStateFlow()

    init {
        loadDepartments()
    }

    fun loadDepartments() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingDepartments = true, errorMessage = null) }
            when (val res = authRepository.getPublicDepartments()) {
                is ApiResult.Success -> {
                    _uiState.update {
                        it.copy(isLoadingDepartments = false, departments = res.data.items)
                    }
                }
                is ApiResult.Error -> {
                    _uiState.update {
                        it.copy(isLoadingDepartments = false, errorMessage = res.error.message)
                    }
                }
            }
        }
    }

    fun onNameChange(v: String) = _uiState.update { it.copy(name = v, errorMessage = null) }
    fun onUserNameChange(v: String) = _uiState.update { it.copy(userName = v, errorMessage = null) }
    fun onPhoneChange(v: String) = _uiState.update { it.copy(phone = v, errorMessage = null) }
    fun onPasswordChange(v: String) = _uiState.update { it.copy(password = v, errorMessage = null) }

    fun onRoleSelected(roleCode: String) {
        _uiState.update {
            val isAdmin = roleCode == UserRoles.ADMIN
            val keepLine = roleCode == UserRoles.LEADER_PRODUCTION
            it.copy(
                roleCode = roleCode,
                selectedDepartment = if (isAdmin) null else it.selectedDepartment,
                selectedLine = if (keepLine && !isAdmin) it.selectedLine else null,
                errorMessage = null
            )
        }
    }

    fun onDepartmentSelected(dept: DepartmentResponse) {
        _uiState.update {
            it.copy(
                selectedDepartment = dept,
                selectedLine = null,
                lines = emptyList(),
                errorMessage = null
            )
        }
        loadLinesForDepartment(dept.id)
    }

    fun onLineSelected(line: LineResponse) {
        _uiState.update { it.copy(selectedLine = line, errorMessage = null) }
    }

    private fun loadLinesForDepartment(departmentId: Int) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingLines = true) }
            when (val res = authRepository.getPublicLines(departmentId)) {
                is ApiResult.Success -> {
                    _uiState.update { it.copy(isLoadingLines = false, lines = res.data.items) }
                }
                is ApiResult.Error -> {
                    _uiState.update { it.copy(isLoadingLines = false, errorMessage = res.error.message) }
                }
            }
        }
    }

    fun submitRegistration() {
        val s = _uiState.value
        val trimmedName = s.name.trim()
        val trimmedUser = s.userName.trim()
        val trimmedPhone = s.phone.trim()
        val passwordRegex = Regex("^(?=.*[a-z])(?=.*[A-Z])(?=.*\\d).+$")
        val usernameRegex = Regex("^[a-zA-Z0-9._-]+$")
        val phoneRegex = Regex("^\\+?[0-9]{8,15}$")

        val validationError = when {
            trimmedName.length !in 2..100 -> "Nama lengkap harus antara 2 sampai 100 karakter."
            trimmedUser.length !in 4..50 -> "Username harus antara 4 sampai 50 karakter."
            !usernameRegex.matches(trimmedUser) -> "Username hanya boleh huruf, angka, titik, underscore, atau tanda hubung."
            !phoneRegex.matches(trimmedPhone) -> "Format nomor telepon tidak valid (8–15 digit angka)."
            s.roleCode.isBlank() -> "Peran wajib dipilih."
            s.roleCode != UserRoles.ADMIN && s.selectedDepartment == null ->
                "Departemen wajib dipilih untuk peran ${UserRoles.displayLabel(s.roleCode)}."
            s.roleCode == UserRoles.LEADER_PRODUCTION && s.selectedLine == null ->
                "Lini produksi wajib dipilih untuk peran Leader Production."
            s.password.length < 8 -> "Password minimal 8 karakter."
            !passwordRegex.matches(s.password) -> "Password wajib mengandung huruf besar, huruf kecil, dan angka."
            else -> null
        }

        if (validationError != null) {
            _uiState.update { it.copy(errorMessage = validationError) }
            return
        }

        val request = RegisterRequest(
            name = trimmedName,
            userName = trimmedUser,
            password = s.password,
            phone = trimmedPhone,
            role = s.roleCode,
            departmentId = if (s.roleCode == UserRoles.ADMIN) null else s.selectedDepartment?.id,
            lineId = if (s.roleCode == UserRoles.LEADER_PRODUCTION) s.selectedLine?.id else null
        )

        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true, errorMessage = null, successMessage = null) }
            when (val res = authRepository.register(request)) {
                is ApiResult.Success -> {
                    _uiState.update {
                        it.copy(
                            isSubmitting = false,
                            password = "",
                            successMessage = "Akun '${res.data.userName}' berhasil didaftarkan. Tunggu verifikasi SuperAdmin untuk login."
                        )
                    }
                }
                is ApiResult.Error -> {
                    _uiState.update { it.copy(isSubmitting = false, errorMessage = res.error.message) }
                }
            }
        }
    }

    fun clearFeedback() {
        _uiState.update { it.copy(errorMessage = null, successMessage = null) }
    }
}