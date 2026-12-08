package com.example.myapplication.feature.users.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.myapplication.core.common.ApiResult
import com.example.myapplication.core.common.UserRoles
import com.example.myapplication.core.storage.SessionManager
import com.example.myapplication.feature.users.data.ApproveUserRequest
import com.example.myapplication.feature.users.data.CreateUserAccountRequest
import com.example.myapplication.feature.users.data.UserDepartmentOption
import com.example.myapplication.feature.users.data.UserLineOption
import com.example.myapplication.feature.users.data.UserRepository
import com.example.myapplication.feature.users.data.UserResponse
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class UsersUiState(
    val allUsers: List<UserResponse> = emptyList(),
    val departments: List<UserDepartmentOption> = emptyList(),
    val lines: List<UserLineOption> = emptyList(),
    val searchQuery: String = "",
    val filterRole: String? = null,
    val filterVerified: Boolean? = null,
    val isLoading: Boolean = true,
    val isSubmitting: Boolean = false,
    val errorMessage: String? = null,
    val successMessage: String? = null
)

@HiltViewModel
class UsersViewModel @Inject constructor(
    private val userRepo: UserRepository,
    private val sessionManager: SessionManager
) : ViewModel() {

    private val _uiState = MutableStateFlow(UsersUiState())
    val uiState: StateFlow<UsersUiState> = _uiState.asStateFlow()
    private var hasInitialized = false

    init {
        loadInitial()
    }

    fun onScreenVisible() {
        if (hasInitialized && !_uiState.value.isLoading && !_uiState.value.isSubmitting) {
            loadInitial(silent = true)
        }
    }

    fun loadInitial(silent: Boolean = false) {
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isLoading = !silent && it.allUsers.isEmpty(),
                    errorMessage = null
                )
            }
            val deptsDef = async { userRepo.getAllDepartments() }
            val linesDef = async { userRepo.getAllLines() }
            val usersDef = async { userRepo.getAllUsers() }

            val deptsRes = deptsDef.await()
            val linesRes = linesDef.await()
            val usersRes = usersDef.await()
            hasInitialized = true

            val depts = (deptsRes as? ApiResult.Success)?.data ?: _uiState.value.departments
            val lines = (linesRes as? ApiResult.Success)?.data ?: _uiState.value.lines

            _uiState.update { s ->
                when (usersRes) {
                    is ApiResult.Success -> {
                        val masterErr = (deptsRes as? ApiResult.Error)?.error?.message
                            ?: (linesRes as? ApiResult.Error)?.error?.message
                        s.copy(
                            isLoading = false,
                            allUsers = usersRes.data,
                            departments = depts,
                            lines = lines,
                            errorMessage = masterErr
                        )
                    }
                    is ApiResult.Error -> s.copy(
                        isLoading = false,
                        departments = depts,
                        lines = lines,
                        errorMessage = usersRes.error.message
                    )
                }
            }
            refreshUnverifiedBadge()
        }
    }

    private fun refreshUnverifiedBadge() {
        viewModelScope.launch {
            when (val res = userRepo.getUnverifiedCount()) {
                is ApiResult.Success -> sessionManager.updateUnverifiedUsersCount(res.data)
                is ApiResult.Error -> Unit
            }
        }
    }

    fun onSearchChange(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
    }

    fun setRoleFilter(role: String?) {
        _uiState.update { it.copy(filterRole = role) }
    }

    fun setVerifiedFilter(isVerified: Boolean?) {
        _uiState.update { it.copy(filterVerified = isVerified) }
    }

    fun createUserOrTechnician(
        roleCode: String,
        name: String,
        userName: String,
        phone: String,
        password: String,
        departmentId: Int?,
        lineId: Int?,
        autoVerify: Boolean,
        onSuccess: () -> Unit
    ) {
        val trimmedName = name.trim()
        if (roleCode == UserRoles.TECHNICIAN) {
            val err = when {
                trimmedName.length !in 2..100 -> "Nama teknisi harus 2–100 karakter."
                departmentId == null -> "Departemen teknisi wajib dipilih."
                else -> null
            }
            if (err != null) {
                _uiState.update { it.copy(errorMessage = err) }
                return
            }
            viewModelScope.launch {
                _uiState.update { it.copy(isSubmitting = true, errorMessage = null, successMessage = null) }
                when (val res = userRepo.createTechnician(trimmedName, departmentId!!)) {
                    is ApiResult.Success -> {
                        _uiState.update {
                            it.copy(
                                isSubmitting = false,
                                successMessage = "Teknisi '${res.data.name}' ditambahkan."
                            )
                        }
                        onSuccess()
                        loadInitial(silent = true)
                    }
                    is ApiResult.Error -> _uiState.update {
                        it.copy(isSubmitting = false, errorMessage = res.error.message)
                    }
                }
            }
            return
        }

        val trimmedUser = userName.trim()
        val trimmedPhone = phone.trim()
        val err = when {
            roleCode.isBlank() -> "Role wajib dipilih."
            trimmedName.length !in 2..100 -> "Nama harus 2–100 karakter."
            trimmedUser.length !in 4..50 || !trimmedUser.matches(Regex("^[a-zA-Z0-9._-]+$")) ->
                "Username harus 4–50 karakter (huruf, angka, ., _, -)."
            !trimmedPhone.matches(Regex("^\\+?[0-9]{8,15}$")) -> "Nomor telepon tidak valid (8–15 digit)."
            password.length < 8 || !password.matches(Regex("^(?=.*[a-z])(?=.*[A-Z])(?=.*\\d).+$")) ->
                "Password minimal 8 karakter dengan huruf besar, kecil, dan angka."
            UserRoles.isOperationalRole(roleCode) && departmentId == null ->
                "Departemen wajib dipilih untuk role ${UserRoles.displayLabel(roleCode)}."
            roleCode == UserRoles.LEADER_PRODUCTION && lineId == null ->
                "Lini produksi wajib dipilih untuk Leader Production."
            else -> null
        }

        if (err != null) {
            _uiState.update { it.copy(errorMessage = err) }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true, errorMessage = null, successMessage = null) }
            val req = CreateUserAccountRequest(
                name = trimmedName,
                userName = trimmedUser,
                password = password,
                phone = trimmedPhone,
                role = roleCode,
                departmentId = if (roleCode == UserRoles.ADMIN) null else departmentId,
                lineId = if (roleCode == UserRoles.LEADER_PRODUCTION) lineId else null
            )
            when (val res = userRepo.createUserAccountByAdmin(req, autoVerify)) {
                is ApiResult.Success -> {
                    _uiState.update {
                        it.copy(
                            isSubmitting = false,
                            successMessage = "User '${res.data.name}' berhasil dibuat."
                        )
                    }
                    onSuccess()
                    loadInitial(silent = true)
                }
                is ApiResult.Error -> _uiState.update {
                    it.copy(isSubmitting = false, errorMessage = res.error.message)
                }
            }
        }
    }

    fun updateUser(
        existing: UserResponse,
        name: String,
        phone: String,
        avatarUrl: String?,
        roleCode: String,
        departmentId: Int?,
        lineId: Int?,
        isVerified: Boolean,
        onSuccess: () -> Unit
    ) {
        val trimmedName = name.trim()
        val trimmedPhone = phone.trim()
        val trimmedAvatar = avatarUrl?.trim()?.takeIf { it.isNotEmpty() }

        val err = when {
            trimmedName.length !in 2..100 -> "Nama harus 2–100 karakter."
            !trimmedPhone.matches(Regex("^\\+?[0-9]{8,15}$")) -> "Nomor telepon tidak valid (8–15 digit)."
            trimmedAvatar != null && !trimmedAvatar.startsWith("http://") && !trimmedAvatar.startsWith("https://") ->
                "Avatar URL harus diawali http:// atau https://."
            isVerified && UserRoles.isOperationalRole(roleCode) && departmentId == null ->
                "Departemen wajib dipilih sebelum verifikasi."
            isVerified && roleCode == UserRoles.LEADER_PRODUCTION && lineId == null ->
                "Lini produksi wajib dipilih untuk Leader Production."
            else -> null
        }
        if (err != null) {
            _uiState.update { it.copy(errorMessage = err) }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true, errorMessage = null, successMessage = null) }
            val existingAvatar = existing.avatarUrl?.trim()?.takeIf { it.isNotEmpty() }
            val profileChanged = trimmedName != existing.name ||
                    trimmedPhone != (existing.phone ?: "") ||
                    trimmedAvatar != existingAvatar

            if (profileChanged) {
                val pRes = userRepo.updateProfile(existing.id, trimmedName, trimmedPhone, trimmedAvatar)
                if (pRes is ApiResult.Error) {
                    _uiState.update { it.copy(isSubmitting = false, errorMessage = pRes.error.message) }
                    return@launch
                }
            }

            val resolvedDeptId =
                if (roleCode == UserRoles.ADMIN || roleCode == UserRoles.SUPER_ADMIN) null else departmentId
            val resolvedLineId =
                if (roleCode == UserRoles.LEADER_PRODUCTION) lineId else null
            val approvalChanged = roleCode != existing.role ||
                    resolvedDeptId != existing.departmentId ||
                    resolvedLineId != existing.lineId ||
                    isVerified != existing.isVerified
            val isSelf = existing.id == sessionManager.currentUser?.id

            if (approvalChanged || (!isSelf && !profileChanged)) {
                val approvalReq = ApproveUserRequest(
                    isVerified = isVerified,
                    role = roleCode,
                    departmentId = resolvedDeptId,
                    lineId = resolvedLineId
                )
                val aRes = userRepo.updateApproval(existing.id, approvalReq)
                if (aRes is ApiResult.Error) {
                    _uiState.update { it.copy(isSubmitting = false, errorMessage = aRes.error.message) }
                    return@launch
                }
            }

            _uiState.update {
                it.copy(
                    isSubmitting = false,
                    successMessage = "Data user berhasil diperbarui."
                )
            }
            onSuccess()
            loadInitial(silent = true)
        }
    }

    fun deleteUser(userId: Int, onSuccess: () -> Unit) {
        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true, errorMessage = null, successMessage = null) }
            when (val res = userRepo.deleteUser(userId)) {
                is ApiResult.Success -> {
                    _uiState.update {
                        it.copy(
                            isSubmitting = false,
                            successMessage = "User berhasil dihapus."
                        )
                    }
                    onSuccess()
                    loadInitial(silent = true)
                }
                is ApiResult.Error -> _uiState.update {
                    it.copy(isSubmitting = false, errorMessage = res.error.message)
                }
            }
        }
    }

    fun updateTechnician(id: Int, name: String, departmentId: Int?, onSuccess: () -> Unit) {
        val trimmed = name.trim()
        val err = when {
            trimmed.length !in 2..100 -> "Nama teknisi harus 2–100 karakter."
            departmentId == null -> "Departemen wajib dipilih."
            else -> null
        }
        if (err != null) {
            _uiState.update { it.copy(errorMessage = err) }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true, errorMessage = null, successMessage = null) }
            when (val res = userRepo.updateTechnician(id, trimmed, departmentId!!)) {
                is ApiResult.Success -> {
                    _uiState.update {
                        it.copy(
                            isSubmitting = false,
                            successMessage = "Data teknisi berhasil diperbarui."
                        )
                    }
                    onSuccess()
                    loadInitial(silent = true)
                }
                is ApiResult.Error -> _uiState.update {
                    it.copy(isSubmitting = false, errorMessage = res.error.message)
                }
            }
        }
    }

    fun deleteTechnician(id: Int, onSuccess: () -> Unit) {
        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true, errorMessage = null, successMessage = null) }
            when (val res = userRepo.deleteTechnician(id)) {
                is ApiResult.Success -> {
                    _uiState.update {
                        it.copy(
                            isSubmitting = false,
                            successMessage = "Teknisi berhasil dihapus."
                        )
                    }
                    onSuccess()
                    loadInitial(silent = true)
                }
                is ApiResult.Error -> _uiState.update {
                    it.copy(isSubmitting = false, errorMessage = res.error.message)
                }
            }
        }
    }

    fun clearMessages() = _uiState.update { it.copy(errorMessage = null, successMessage = null) }
}