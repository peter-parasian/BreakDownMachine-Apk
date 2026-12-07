package com.example.myapplication.ui.state

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.myapplication.core.common.ApiResult
import com.example.myapplication.core.common.AppConstants
import com.example.myapplication.core.common.UserRoles
import com.example.myapplication.data.dto.ApproveUserRequest
import com.example.myapplication.data.dto.DepartmentResponse
import com.example.myapplication.data.dto.LineResponse
import com.example.myapplication.data.dto.MachineAssignmentRequest
import com.example.myapplication.data.dto.MachineResponse
import com.example.myapplication.data.dto.RegisterRequest
import com.example.myapplication.data.dto.TechnicianResponse
import com.example.myapplication.data.dto.UserResponse
import com.example.myapplication.data.repository.MasterDataRepository
import com.example.myapplication.data.repository.UserRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

// 1. Business Units (Departments)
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

class BusinessUnitsViewModel(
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
                    _uiState.update { it.copy(isSubmitting = false, successMessage = "Unit bisnis '${res.data.name}' ditambahkan.") }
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
                    _uiState.update { it.copy(isSubmitting = false, successMessage = "Unit bisnis berhasil diperbarui.") }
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
                    _uiState.update { it.copy(isSubmitting = false, successMessage = "Unit bisnis berhasil dihapus.") }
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

// 2. Production Lines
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

class ProductionLinesViewModel(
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
                    _uiState.update { it.copy(isSubmitting = false, successMessage = "Lini '${res.data.name}' berhasil ditambahkan.") }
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
                    _uiState.update { it.copy(isSubmitting = false, successMessage = "Lini produksi berhasil diperbarui.") }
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
                    _uiState.update { it.copy(isSubmitting = false, successMessage = "Lini produksi berhasil dihapus.") }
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

// 3. Machines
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

class MachinesViewModel(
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
                    _uiState.update { it.copy(isSubmitting = false, successMessage = "Mesin '${res.data.name}' berhasil ditambahkan.") }
                    onSuccess()
                    load(page = 1)
                }
                is ApiResult.Error -> {
                    _uiState.update { it.copy(isSubmitting = false, errorMessage = res.error.message) }
                }
            }
        }
    }

    fun update(id: Int, name: String, status: String?, assignments: List<MachineAssignmentRequest>, onSuccess: () -> Unit = {}) {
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
                    _uiState.update { it.copy(isSubmitting = false, successMessage = "Mesin berhasil diperbarui.") }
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
                    _uiState.update { it.copy(isSubmitting = false, successMessage = "Mesin berhasil dihapus.") }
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

// 4. Users & Technicians Management
data class UsersUiState(
    val activeTab: Int = 0,
    val users: List<UserResponse> = emptyList(),
    val technicians: List<TechnicianResponse> = emptyList(),
    val departments: List<DepartmentResponse> = emptyList(),
    val lines: List<LineResponse> = emptyList(),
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

class UsersViewModel(
    private val userRepo: UserRepository,
    private val masterRepo: MasterDataRepository,
    private val isSuperAdmin: Boolean,
    private val onBadgesRefresh: () -> Unit
) : ViewModel() {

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
            val deptsDef = async { masterRepo.getAllDepartments() }
            val linesDef = async { masterRepo.getAllLines() }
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

            val deptsRes = deptsDef.await()
            val linesRes = linesDef.await()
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
                is ApiResult.Error -> _uiState.update { it.copy(isLoading = false, errorMessage = res.error.message) }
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
                is ApiResult.Error -> _uiState.update { it.copy(isLoading = false, errorMessage = res.error.message) }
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
                        _uiState.update { it.copy(isSubmitting = false, successMessage = "Teknisi '${res.data.name}' ditambahkan.") }
                        onSuccess()
                        loadTechnicians(1)
                    }
                    is ApiResult.Error -> _uiState.update { it.copy(isSubmitting = false, errorMessage = res.error.message) }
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
            val req = RegisterRequest(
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
                    _uiState.update { it.copy(isSubmitting = false, successMessage = "User '${res.data.name}' berhasil dibuat.") }
                    onSuccess()
                    loadUsers(1)
                    onBadgesRefresh()
                }
                is ApiResult.Error -> _uiState.update { it.copy(isSubmitting = false, errorMessage = res.error.message) }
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
                    _uiState.update { it.copy(isSubmitting = false, successMessage = "Data user berhasil diperbarui.") }
                    onSuccess()
                    loadUsers()
                    onBadgesRefresh()
                }
                is ApiResult.Error -> _uiState.update { it.copy(isSubmitting = false, errorMessage = aRes.error.message) }
            }
        }
    }

    fun deleteUser(userId: Int, onSuccess: () -> Unit) {
        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true, errorMessage = null, successMessage = null) }
            when (val res = userRepo.deleteUser(userId)) {
                is ApiResult.Success -> {
                    _uiState.update { it.copy(isSubmitting = false, successMessage = "User berhasil dihapus.") }
                    onSuccess()
                    loadUsers()
                    onBadgesRefresh()
                }
                is ApiResult.Error -> _uiState.update { it.copy(isSubmitting = false, errorMessage = res.error.message) }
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
                    _uiState.update { it.copy(isSubmitting = false, successMessage = "Data teknisi diperbarui.") }
                    onSuccess()
                    loadTechnicians()
                }
                is ApiResult.Error -> _uiState.update { it.copy(isSubmitting = false, errorMessage = res.error.message) }
            }
        }
    }

    fun deleteTechnician(id: Int, onSuccess: () -> Unit) {
        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true, errorMessage = null, successMessage = null) }
            when (val res = userRepo.deleteTechnician(id)) {
                is ApiResult.Success -> {
                    _uiState.update { it.copy(isSubmitting = false, successMessage = "Teknisi berhasil dihapus.") }
                    onSuccess()
                    loadTechnicians()
                }
                is ApiResult.Error -> _uiState.update { it.copy(isSubmitting = false, errorMessage = res.error.message) }
            }
        }
    }

    fun clearMessages() = _uiState.update { it.copy(errorMessage = null, successMessage = null) }
}

// 5. Verify Users (SuperAdmin)
data class VerifyUsersUiState(
    val items: List<UserResponse> = emptyList(),
    val departments: List<DepartmentResponse> = emptyList(),
    val lines: List<LineResponse> = emptyList(),
    val page: Int = 1,
    val totalItems: Int = 0,
    val totalPages: Int = 1,
    val isLoading: Boolean = true,
    val isSubmitting: Boolean = false,
    val errorMessage: String? = null,
    val successMessage: String? = null
)

class VerifyUsersViewModel(
    private val userRepo: UserRepository,
    private val masterRepo: MasterDataRepository,
    private val onUnverifiedCountChanged: (Int) -> Unit
) : ViewModel() {

    private val _uiState = MutableStateFlow(VerifyUsersUiState())
    val uiState: StateFlow<VerifyUsersUiState> = _uiState.asStateFlow()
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
            val deptsDef = async { masterRepo.getAllDepartments() }
            val linesDef = async { masterRepo.getAllLines() }
            val usersDef = async { userRepo.getUsers(page = _uiState.value.page, isVerified = false) }

            val deptsRes = deptsDef.await()
            val linesRes = linesDef.await()
            val depts = (deptsRes as? ApiResult.Success)?.data ?: _uiState.value.departments
            val lines = (linesRes as? ApiResult.Success)?.data ?: _uiState.value.lines
            val usersRes = usersDef.await()
            hasInitialized = true

            when (usersRes) {
                is ApiResult.Success -> {
                    val masterErr = (deptsRes as? ApiResult.Error)?.error?.message
                        ?: (linesRes as? ApiResult.Error)?.error?.message
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            departments = depts,
                            lines = lines,
                            items = usersRes.data.items,
                            page = usersRes.data.page,
                            totalItems = usersRes.data.totalItems,
                            totalPages = maxOf(1, usersRes.data.totalPages),
                            errorMessage = masterErr
                        )
                    }
                    onUnverifiedCountChanged(usersRes.data.totalItems)
                }
                is ApiResult.Error -> {
                    _uiState.update {
                        it.copy(isLoading = false, departments = depts, lines = lines, errorMessage = usersRes.error.message)
                    }
                }
            }
        }
    }

    fun load(page: Int = _uiState.value.page) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null, page = page) }
            when (val res = userRepo.getUsers(page = page, isVerified = false)) {
                is ApiResult.Success -> {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            items = res.data.items,
                            page = res.data.page,
                            totalItems = res.data.totalItems,
                            totalPages = maxOf(1, res.data.totalPages)
                        )
                    }
                    onUnverifiedCountChanged(res.data.totalItems)
                }
                is ApiResult.Error -> _uiState.update { it.copy(isLoading = false, errorMessage = res.error.message) }
            }
        }
    }

    fun verifyUser(
        userId: Int,
        roleCode: String,
        departmentId: Int?,
        lineId: Int?,
        onSuccess: () -> Unit = {}
    ) {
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
                    _uiState.update { it.copy(isSubmitting = false, successMessage = "Akun pengguna berhasil diverifikasi.") }
                    onSuccess()
                    load(1)
                }
                is ApiResult.Error -> _uiState.update { it.copy(isSubmitting = false, errorMessage = res.error.message) }
            }
        }
    }

    fun rejectAndDeleteUser(userId: Int, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true, errorMessage = null, successMessage = null) }
            when (val res = userRepo.deleteUser(userId)) {
                is ApiResult.Success -> {
                    _uiState.update { it.copy(isSubmitting = false, successMessage = "Pendaftaran pengguna ditolak & dihapus.") }
                    onSuccess()
                    load(1)
                }
                is ApiResult.Error -> _uiState.update { it.copy(isSubmitting = false, errorMessage = res.error.message) }
            }
        }
    }

    fun clearMessages() = _uiState.update { it.copy(errorMessage = null, successMessage = null) }
}