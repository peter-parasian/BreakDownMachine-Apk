package com.example.myapplication.feature.users.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.myapplication.core.common.ApiResult
import com.example.myapplication.core.common.AppConstants
import com.example.myapplication.core.common.UserRoles
import com.example.myapplication.core.storage.SessionManager
import com.example.myapplication.feature.users.data.ApproveUserRequest
import com.example.myapplication.feature.users.data.CreateUserAccountRequest
import com.example.myapplication.feature.users.data.TechnicianResponse
import com.example.myapplication.feature.users.data.UserDepartmentOption
import com.example.myapplication.feature.users.data.UserLineOption
import com.example.myapplication.feature.users.data.UserRepository
import com.example.myapplication.feature.users.data.UserResponse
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

data class UsersUiState(
    val activeTab: Int = 0,
    val users: List<UserResponse> = emptyList(),
    val technicians: List<TechnicianResponse> = emptyList(),
    val departments: List<UserDepartmentOption> = emptyList(),
    val lines: List<UserLineOption> = emptyList(),
    val userPage: Int = 1,
    val userTotalItems: Int = 0,
    val userTotalPages: Int = 1,
    val techPage: Int = 1,
    val techTotalItems: Int = 0,
    val techTotalPages: Int = 1,
    val searchQuery: String = "",
    val filterRole: String? = null,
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

    private val isSuperAdmin: Boolean =
        sessionManager.currentUser?.role == UserRoles.SUPER_ADMIN

    private val _uiState = MutableStateFlow(
        UsersUiState(activeTab = if (isSuperAdmin) 0 else 1)
    )
    val uiState: StateFlow<UsersUiState> = _uiState.asStateFlow()
    private var searchJob: Job? = null
    private var hasInitialized = false

    init {
        loadInitial()
    }

    fun onScreenVisible() {
        if (hasInitialized && !_uiState.value.isLoading) {
            loadInitial(silent = true)
        }
    }

    fun loadInitial(silent: Boolean = false) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = !silent, errorMessage = null) }
            val deptsDef = if (isSuperAdmin) async { userRepo.getAllDepartments() } else null
            val linesDef = if (isSuperAdmin) async { userRepo.getAllLines() } else null
            val usersDef = if (isSuperAdmin) {
                async {
                    userRepo.getUsers(
                        page = _uiState.value.userPage,
                        role = _uiState.value.filterRole,
                        search = _uiState.value.searchQuery
                    )
                }
            } else null
            val techDef = async {
                userRepo.getTechnicians(
                    page = _uiState.value.techPage,
                    search = _uiState.value.searchQuery
                )
            }

            val deptsRes = deptsDef?.await()
            val linesRes = linesDef?.await()
            val depts = (deptsRes as? ApiResult.Success)?.data ?: _uiState.value.departments
            val lines = (linesRes as? ApiResult.Success)?.data ?: _uiState.value.lines
            val usersRes = usersDef?.await()
            val techRes = techDef.await()
            hasInitialized = true

            _uiState.update { s ->
                var next = s.copy(departments = depts, lines = lines, isLoading = false)
                if (usersRes is ApiResult.Success) {
                    next = next.copy(
                        users = usersRes.data.items,
                        userPage = usersRes.data.page,
                        userTotalItems = usersRes.data.totalItems,
                        userTotalPages = maxOf(1, usersRes.data.totalPages)
                    )
                } else if (usersRes is ApiResult.Error) {
                    next = next.copy(errorMessage = usersRes.error.message)
                }

                if (techRes is ApiResult.Success) {
                    next = next.copy(
                        technicians = techRes.data.items,
                        techPage = techRes.data.page,
                        techTotalItems = techRes.data.totalItems,
                        techTotalPages = maxOf(1, techRes.data.totalPages)
                    )
                } else if (techRes is ApiResult.Error && next.errorMessage == null) {
                    next = next.copy(errorMessage = techRes.error.message)
                }

                if (next.errorMessage == null) {
                    val masterErr = (deptsRes as? ApiResult.Error)?.error?.message
                        ?: (linesRes as? ApiResult.Error)?.error?.message
                    if (masterErr != null) {
                        next = next.copy(errorMessage = masterErr)
                    }
                }
                next
            }
        }
    }

    private fun refreshUnverifiedBadge() {
        if (!isSuperAdmin) return
        viewModelScope.launch {
            when (val res = userRepo.getUnverifiedCount()) {
                is ApiResult.Success -> sessionManager.updateUnverifiedUsersCount(res.data)
                is ApiResult.Error -> Unit
            }
        }
    }

    fun selectTab(tab: Int) {
        if (!isSuperAdmin && tab == 0) return
        _uiState.update { it.copy(activeTab = tab, errorMessage = null) }
    }

    fun onSearchChange(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
        val trimmed = query.trim()
        if (trimmed.isNotEmpty() && trimmed.length < AppConstants.MIN_SEARCH_LENGTH) return
        searchJob?.cancel()
        searchJob = viewModelScope.launch {
            delay(350)
            if (_uiState.value.activeTab == 0) loadUsers(1) else loadTechnicians(1)
        }
    }

    fun setRoleFilter(role: String?) {
        _uiState.update { it.copy(filterRole = role) }
        loadUsers(1)
    }

    fun loadUsers(page: Int = _uiState.value.userPage) {
        if (!isSuperAdmin) return
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null, userPage = page) }
            when (val res = userRepo.getUsers(
                page = page,
                role = _uiState.value.filterRole,
                search = _uiState.value.searchQuery
            )) {
                is ApiResult.Success -> {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            users = res.data.items,
                            userPage = res.data.page,
                            userTotalItems = res.data.totalItems,
                            userTotalPages = maxOf(1, res.data.totalPages)
                        )
                    }
                }
                is ApiResult.Error -> _uiState.update {
                    it.copy(isLoading = false, errorMessage = res.error.message)
                }
            }
        }
    }

    fun loadTechnicians(page: Int = _uiState.value.techPage) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null, techPage = page) }
            when (val res = userRepo.getTechnicians(page = page, search = _uiState.value.searchQuery)) {
                is ApiResult.Success -> {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            technicians = res.data.items,
                            techPage = res.data.page,
                            techTotalItems = res.data.totalItems,
                            techTotalPages = maxOf(1, res.data.totalPages)
                        )
                    }
                }
                is ApiResult.Error -> _uiState.update {
                    it.copy(isLoading = false, errorMessage = res.error.message)
                }
            }
        }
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
                        loadTechnicians(1)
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
                    loadUsers(1)
                    refreshUnverifiedBadge()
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
        roleCode: String,
        departmentId: Int?,
        lineId: Int?,
        isVerified: Boolean,
        onSuccess: () -> Unit
    ) {
        val trimmedName = name.trim()
        val trimmedPhone = phone.trim()
        val err = when {
            trimmedName.length !in 2..100 -> "Nama harus 2–100 karakter."
            !trimmedPhone.matches(Regex("^\\+?[0-9]{8,15}$")) -> "Nomor telepon tidak valid (8–15 digit)."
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
            val profileChanged = trimmedName != existing.name || trimmedPhone != (existing.phone ?: "")
            if (profileChanged) {
                val pRes = userRepo.updateProfile(existing.id, trimmedName, trimmedPhone, existing.avatarUrl)
                if (pRes is ApiResult.Error) {
                    _uiState.update { it.copy(isSubmitting = false, errorMessage = pRes.error.message) }
                    return@launch
                }
            }

            val approvalReq = ApproveUserRequest(
                isVerified = isVerified,
                role = roleCode,
                departmentId = if (roleCode == UserRoles.ADMIN || roleCode == UserRoles.SUPER_ADMIN) null else departmentId,
                lineId = if (roleCode == UserRoles.LEADER_PRODUCTION) lineId else null
            )
            when (val aRes = userRepo.updateApproval(existing.id, approvalReq)) {
                is ApiResult.Success -> {
                    _uiState.update {
                        it.copy(
                            isSubmitting = false,
                            successMessage = "Data user berhasil diperbarui."
                        )
                    }
                    onSuccess()
                    loadUsers()
                    refreshUnverifiedBadge()
                }
                is ApiResult.Error -> _uiState.update {
                    it.copy(isSubmitting = false, errorMessage = aRes.error.message)
                }
            }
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
                    loadUsers()
                    refreshUnverifiedBadge()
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
                            successMessage = "Data teknisi diperbarui."
                        )
                    }
                    onSuccess()
                    loadTechnicians()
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
                    loadTechnicians()
                }
                is ApiResult.Error -> _uiState.update {
                    it.copy(isSubmitting = false, errorMessage = res.error.message)
                }
            }
        }
    }

    fun clearMessages() = _uiState.update { it.copy(errorMessage = null, successMessage = null) }
}