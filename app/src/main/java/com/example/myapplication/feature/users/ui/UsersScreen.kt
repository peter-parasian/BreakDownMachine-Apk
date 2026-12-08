package com.example.myapplication.feature.users.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.*
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.myapplication.core.common.UserRoles
import com.example.myapplication.core.ui.components.*
import com.example.myapplication.core.ui.theme.LocalExtendedColors
import com.example.myapplication.feature.users.data.UserDepartmentOption
import com.example.myapplication.feature.users.data.UserLineOption
import com.example.myapplication.feature.users.data.UserResponse

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UsersScreen(
    currentUserId: Int,
    snackbarHostState: SnackbarHostState,
    contentPadding: PaddingValues,
    viewModel: UsersViewModel = hiltViewModel()
) {
    val ext = LocalExtendedColors.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    var showAddModal by remember { mutableStateOf(false) }
    var editingUser by remember { mutableStateOf<UserResponse?>(null) }
    var editingTech by remember { mutableStateOf<UserResponse?>(null) }
    var deletingUser by remember { mutableStateOf<UserResponse?>(null) }

    LaunchedEffect(Unit) {
        viewModel.onScreenVisible()
    }

    LaunchedEffect(uiState.successMessage) {
        uiState.successMessage?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearMessages()
        }
    }

    val filteredUsers = remember(
        uiState.allUsers,
        uiState.filterRole,
        uiState.filterVerified,
        uiState.searchQuery
    ) {
        val q = uiState.searchQuery.trim()
        uiState.allUsers.filter { u ->
            val matchRole = uiState.filterRole == null || u.role == uiState.filterRole
            val matchVerified = uiState.filterVerified == null || u.isVerified == uiState.filterVerified
            val matchSearch = q.isEmpty() ||
                    "${u.name} ${u.userName.orEmpty()} ${u.phone.orEmpty()} ${u.departmentName.orEmpty()} ${u.lineName.orEmpty()}"
                        .contains(q, ignoreCase = true)
            matchRole && matchVerified && matchSearch
        }
    }

    PullToRefreshBox(
        isRefreshing = uiState.isLoading && uiState.allUsers.isNotEmpty(),
        onRefresh = { viewModel.loadInitial() },
        modifier = Modifier
            .fillMaxSize()
            .padding(contentPadding)
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                PageHeader(title = "Manajemen User") {
                    Button(
                        onClick = {
                            viewModel.clearMessages()
                            showAddModal = true
                        },
                        shape = RoundedCornerShape(8.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Tambah User", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }

            item {
                SectionCard(contentPadding = PaddingValues(12.dp)) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        val currentRoleLabel = UserRoles.allManageableRoles
                            .firstOrNull { it.first == uiState.filterRole }?.second ?: "Semua role"
                        AppDropdownField(
                            label = "Role",
                            selectedValue = currentRoleLabel,
                            options = listOf("Semua role") + UserRoles.allManageableRoles.map { it.second },
                            onSelect = { selected ->
                                val code = UserRoles.allManageableRoles
                                    .firstOrNull { it.second == selected }?.first
                                viewModel.setRoleFilter(code)
                            }
                        )

                        val currentVerifiedLabel = when (uiState.filterVerified) {
                            true -> "Terverifikasi"
                            false -> "Belum Verifikasi"
                            null -> "Semua status"
                        }
                        AppDropdownField(
                            label = "Status Verifikasi",
                            selectedValue = currentVerifiedLabel,
                            options = listOf("Semua status", "Terverifikasi", "Belum Verifikasi"),
                            onSelect = { selected ->
                                val status = when (selected) {
                                    "Terverifikasi" -> true
                                    "Belum Verifikasi" -> false
                                    else -> null
                                }
                                viewModel.setVerifiedFilter(status)
                            }
                        )

                        AppSearchField(
                            value = uiState.searchQuery,
                            onValueChange = viewModel::onSearchChange,
                            placeholder = "Cari nama, username, telepon...",
                            showMinLengthHint = false
                        )
                    }
                }
            }

            if (!uiState.errorMessage.isNullOrBlank() &&
                !showAddModal &&
                editingUser == null &&
                editingTech == null
            ) {
                item {
                    ErrorBanner(
                        message = uiState.errorMessage!!,
                        onRetry = { viewModel.loadInitial() },
                        onDismiss = viewModel::clearMessages
                    )
                }
            }

            when {
                uiState.isLoading && uiState.allUsers.isEmpty() -> {
                    item { SectionCard { LoadingStateBox("Memuat pengguna...") } }
                }
                filteredUsers.isEmpty() -> {
                    item {
                        SectionCard {
                            EmptyStateBox(
                                icon = Icons.Default.People,
                                title = "Tidak ada pengguna ditemukan"
                            )
                        }
                    }
                }
                else -> {
                    items(filteredUsers, key = { it.id }) { user ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, ext.borderColor),
                            shadowElevation = 1.dp
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(user.name, style = MaterialTheme.typography.titleSmall)
                                        if (!user.userName.isNullOrBlank() || !user.phone.isNullOrBlank()) {
                                            Text(
                                                text = "${user.userName ?: "-"} · ${user.phone ?: "-"}",
                                                style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.width(8.dp))
                                    StatusBadge(if (user.isVerified) "Terverifikasi" else "Belum Verifikasi")
                                }
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    AppTag(text = UserRoles.displayLabel(user.role), primary = true)
                                    if (!user.departmentName.isNullOrBlank()) AppTag(text = user.departmentName)
                                    if (!user.lineName.isNullOrBlank()) AppTag(text = user.lineName)
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.End
                                ) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        OutlinedButton(
                                            onClick = {
                                                viewModel.clearMessages()
                                                if (user.role == UserRoles.TECHNICIAN) {
                                                    editingTech = user
                                                } else {
                                                    editingUser = user
                                                }
                                            },
                                            shape = RoundedCornerShape(8.dp),
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                                        ) {
                                            Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(14.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("Edit", style = MaterialTheme.typography.bodySmall)
                                        }
                                        if (user.id != currentUserId) {
                                            OutlinedButton(
                                                onClick = {
                                                    viewModel.clearMessages()
                                                    deletingUser = user
                                                },
                                                shape = RoundedCornerShape(8.dp),
                                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.error),
                                                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                                            ) {
                                                Icon(Icons.Default.Delete, contentDescription = null, modifier = Modifier.size(14.dp))
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text("Hapus", style = MaterialTheme.typography.bodySmall)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddModal) {
        AddUserOrTechnicianDialog(
            departments = uiState.departments,
            lines = uiState.lines,
            errorMessage = uiState.errorMessage,
            onClearError = viewModel::clearMessages,
            isSubmitting = uiState.isSubmitting,
            onDismiss = {
                if (!uiState.isSubmitting) {
                    viewModel.clearMessages()
                    showAddModal = false
                }
            },
            onSubmit = { role, name, userName, phone, password, deptId, lineId, verified ->
                viewModel.createUserOrTechnician(
                    roleCode = role,
                    name = name,
                    userName = userName,
                    phone = phone,
                    password = password,
                    departmentId = deptId,
                    lineId = lineId,
                    autoVerify = verified
                ) { showAddModal = false }
            }
        )
    }

    editingUser?.let { u ->
        EditUserDialog(
            user = u,
            isSelf = u.id == currentUserId,
            departments = uiState.departments,
            lines = uiState.lines,
            errorMessage = uiState.errorMessage,
            isSubmitting = uiState.isSubmitting,
            onDismiss = {
                if (!uiState.isSubmitting) {
                    viewModel.clearMessages()
                    editingUser = null
                }
            },
            onSave = { name, phone, avatarUrl, roleCode, deptId, lineId, isVerified ->
                viewModel.updateUser(u, name, phone, avatarUrl, roleCode, deptId, lineId, isVerified) {
                    editingUser = null
                }
            }
        )
    }

    editingTech?.let { tech ->
        var techName by remember(tech.id) { mutableStateOf(tech.name) }
        var techDept by remember(tech.id) {
            mutableStateOf(uiState.departments.firstOrNull { it.id == tech.departmentId })
        }
        AppDialog(
            title = "Edit Teknisi",
            onDismiss = {
                if (!uiState.isSubmitting) {
                    viewModel.clearMessages()
                    editingTech = null
                }
            },
            footer = {
                OutlinedButton(
                    onClick = {
                        viewModel.clearMessages()
                        editingTech = null
                    },
                    enabled = !uiState.isSubmitting,
                    shape = RoundedCornerShape(8.dp)
                ) { Text("Batal") }
                Button(
                    onClick = { viewModel.updateTechnician(tech.id, techName, techDept?.id) { editingTech = null } },
                    enabled = !uiState.isSubmitting,
                    shape = RoundedCornerShape(8.dp)
                ) {
                    if (uiState.isSubmitting) {
                        CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp, color = Color.White)
                        Spacer(modifier = Modifier.width(6.dp))
                    }
                    Text("Simpan Perubahan")
                }
            }
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (!uiState.errorMessage.isNullOrBlank()) {
                    ErrorBanner(message = uiState.errorMessage!!)
                }
                Text("Nama Teknisi", style = MaterialTheme.typography.labelMedium)
                OutlinedTextField(
                    value = techName,
                    onValueChange = { techName = it },
                    singleLine = true,
                    enabled = !uiState.isSubmitting,
                    modifier = Modifier.fillMaxWidth()
                )
                AppDropdownField(
                    label = "Unit Bisnis / Departemen",
                    selectedValue = techDept?.name.orEmpty(),
                    options = uiState.departments.map { it.name },
                    onSelect = { name -> techDept = uiState.departments.firstOrNull { it.name == name } },
                    enabled = !uiState.isSubmitting
                )
            }
        }
    }

    deletingUser?.let { u ->
        val isTech = u.role == UserRoles.TECHNICIAN
        ConfirmActionDialog(
            title = if (isTech) "Hapus Teknisi" else "Hapus Pengguna",
            message = if (isTech) {
                "Apakah Anda yakin ingin menghapus teknisi '${u.name}'?"
            } else {
                "Apakah Anda yakin ingin menghapus akun '${u.name}'?"
            },
            confirmLabel = "Hapus",
            isDestructive = true,
            isLoading = uiState.isSubmitting,
            onDismiss = { deletingUser = null },
            onConfirm = {
                if (isTech) {
                    viewModel.deleteTechnician(u.id) { deletingUser = null }
                } else {
                    viewModel.deleteUser(u.id) { deletingUser = null }
                }
            }
        )
    }
}

@Composable
private fun AddUserOrTechnicianDialog(
    departments: List<UserDepartmentOption>,
    lines: List<UserLineOption>,
    errorMessage: String?,
    onClearError: () -> Unit,
    isSubmitting: Boolean,
    onDismiss: () -> Unit,
    onSubmit: (
        roleCode: String,
        name: String,
        userName: String,
        phone: String,
        password: String,
        deptId: Int?,
        lineId: Int?,
        autoVerify: Boolean
    ) -> Unit
) {
    val creatableRoles = remember {
        UserRoles.selfRegistrableRoles + (UserRoles.TECHNICIAN to "Teknisi")
    }
    var roleCode by remember { mutableStateOf("") }
    var name by remember { mutableStateOf("") }
    var userName by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }
    var selectedDept by remember { mutableStateOf<UserDepartmentOption?>(null) }
    var selectedLine by remember { mutableStateOf<UserLineOption?>(null) }
    var autoVerify by remember { mutableStateOf(true) }

    val isRoleSelected = roleCode.isNotEmpty()
    val isTechnician = roleCode == UserRoles.TECHNICIAN
    val isAdminRole = roleCode == UserRoles.ADMIN
    val isLeaderProduction = roleCode == UserRoles.LEADER_PRODUCTION
    val deptLines = remember(selectedDept, lines) {
        lines.filter { it.departmentId == selectedDept?.id }
    }

    AppDialog(
        title = "Tambah User",
        onDismiss = onDismiss,
        footer = {
            OutlinedButton(
                onClick = onDismiss,
                enabled = !isSubmitting,
                shape = RoundedCornerShape(8.dp)
            ) { Text("Batal") }
            Button(
                onClick = {
                    onSubmit(
                        roleCode,
                        name,
                        userName,
                        phone,
                        password,
                        selectedDept?.id,
                        selectedLine?.id,
                        autoVerify
                    )
                },
                enabled = !isSubmitting && isRoleSelected,
                shape = RoundedCornerShape(8.dp)
            ) {
                if (isSubmitting) {
                    CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp, color = Color.White)
                    Spacer(modifier = Modifier.width(6.dp))
                }
                Text(if (isSubmitting) "Menyimpan..." else "Simpan User")
            }
        }
    ) {
        Column(
            modifier = Modifier.verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (!errorMessage.isNullOrBlank()) {
                ErrorBanner(message = errorMessage, onDismiss = onClearError)
            }
            AppDropdownField(
                label = "Role",
                selectedValue = creatableRoles.firstOrNull { it.first == roleCode }?.second.orEmpty(),
                options = creatableRoles.map { it.second },
                onSelect = { label ->
                    val nextRole = creatableRoles.firstOrNull { it.second == label }?.first.orEmpty()
                    roleCode = nextRole
                    if (nextRole == UserRoles.TECHNICIAN) {
                        userName = ""
                        phone = ""
                        password = ""
                        selectedLine = null
                    } else {
                        if (nextRole == UserRoles.ADMIN) selectedDept = null
                        if (nextRole != UserRoles.LEADER_PRODUCTION) selectedLine = null
                    }
                    if (!errorMessage.isNullOrBlank()) onClearError()
                },
                placeholder = "Pilih role",
                enabled = !isSubmitting
            )

            if (isRoleSelected) {
                Text("Nama", style = MaterialTheme.typography.labelMedium)
                OutlinedTextField(
                    value = name,
                    onValueChange = {
                        name = it
                        if (!errorMessage.isNullOrBlank()) onClearError()
                    },
                    singleLine = true,
                    enabled = !isSubmitting,
                    placeholder = {
                        Text(if (isTechnician) "Contoh: Teknisi Pompa 3" else "Nama lengkap pengguna")
                    },
                    modifier = Modifier.fillMaxWidth()
                )

                if (isTechnician) {
                    AppDropdownField(
                        label = "Unit Bisnis / Departemen",
                        selectedValue = selectedDept?.name.orEmpty(),
                        options = departments.map { it.name },
                        onSelect = { deptName ->
                            selectedDept = departments.firstOrNull { it.name == deptName }
                            if (!errorMessage.isNullOrBlank()) onClearError()
                        },
                        placeholder = "Pilih departemen",
                        enabled = !isSubmitting
                    )
                } else {
                    Text("Username", style = MaterialTheme.typography.labelMedium)
                    OutlinedTextField(
                        value = userName,
                        onValueChange = {
                            userName = it
                            if (!errorMessage.isNullOrBlank()) onClearError()
                        },
                        singleLine = true,
                        enabled = !isSubmitting,
                        placeholder = { Text("Contoh: budi.santoso") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text("Nomor Telepon", style = MaterialTheme.typography.labelMedium)
                    OutlinedTextField(
                        value = phone,
                        onValueChange = {
                            phone = it
                            if (!errorMessage.isNullOrBlank()) onClearError()
                        },
                        singleLine = true,
                        enabled = !isSubmitting,
                        placeholder = { Text("08123456789") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text("Password", style = MaterialTheme.typography.labelMedium)
                    OutlinedTextField(
                        value = password,
                        onValueChange = {
                            password = it
                            if (!errorMessage.isNullOrBlank()) onClearError()
                        },
                        singleLine = true,
                        enabled = !isSubmitting,
                        placeholder = { Text("Min. 8 karakter (huruf besar, kecil & angka)") },
                        visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        trailingIcon = {
                            IconButton(onClick = { showPassword = !showPassword }) {
                                Icon(
                                    imageVector = if (showPassword) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                    contentDescription = if (showPassword) "Sembunyikan password" else "Tampilkan password"
                                )
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    )

                    if (!isAdminRole) {
                        AppDropdownField(
                            label = "Unit Bisnis / Departemen",
                            selectedValue = selectedDept?.name.orEmpty(),
                            options = departments.map { it.name },
                            onSelect = { deptName ->
                                selectedDept = departments.firstOrNull { it.name == deptName }
                                selectedLine = null
                                if (!errorMessage.isNullOrBlank()) onClearError()
                            },
                            placeholder = "Pilih departemen",
                            enabled = !isSubmitting
                        )
                    }
                    if (isLeaderProduction) {
                        AppDropdownField(
                            label = "Lini Produksi",
                            selectedValue = selectedLine?.name.orEmpty(),
                            options = deptLines.map { it.name },
                            onSelect = { lineName ->
                                selectedLine = deptLines.firstOrNull { it.name == lineName }
                                if (!errorMessage.isNullOrBlank()) onClearError()
                            },
                            placeholder = if (selectedDept == null) "Pilih departemen dahulu" else "Pilih lini produksi",
                            enabled = !isSubmitting && selectedDept != null
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(
                            checked = autoVerify,
                            onCheckedChange = { autoVerify = it },
                            enabled = !isSubmitting
                        )
                        Text("Langsung verifikasi dan aktifkan akun", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
    }
}

@Composable
private fun EditUserDialog(
    user: UserResponse,
    isSelf: Boolean,
    departments: List<UserDepartmentOption>,
    lines: List<UserLineOption>,
    errorMessage: String?,
    isSubmitting: Boolean,
    onDismiss: () -> Unit,
    onSave: (
        name: String,
        phone: String,
        avatarUrl: String?,
        roleCode: String,
        deptId: Int?,
        lineId: Int?,
        isVerified: Boolean
    ) -> Unit
) {
    val editableRoles = remember {
        UserRoles.allManageableRoles.filterNot { it.first == UserRoles.TECHNICIAN }
    }
    var editName by remember(user.id) { mutableStateOf(user.name) }
    var editPhone by remember(user.id) { mutableStateOf(user.phone.orEmpty()) }
    var editAvatarUrl by remember(user.id) { mutableStateOf(user.avatarUrl.orEmpty()) }
    var editRole by remember(user.id) { mutableStateOf(user.role) }
    var editDept by remember(user.id) {
        mutableStateOf(departments.firstOrNull { it.id == user.departmentId })
    }
    var editLine by remember(user.id) {
        mutableStateOf(lines.firstOrNull { it.id == user.lineId })
    }
    var editVerified by remember(user.id) { mutableStateOf(user.isVerified) }

    val deptLines = remember(editDept, lines) {
        lines.filter { it.departmentId == editDept?.id }
    }

    AppDialog(
        title = "Edit User: ${user.name}",
        onDismiss = onDismiss,
        footer = {
            OutlinedButton(
                onClick = onDismiss,
                enabled = !isSubmitting,
                shape = RoundedCornerShape(8.dp)
            ) { Text("Batal") }
            Button(
                onClick = {
                    onSave(
                        editName,
                        editPhone,
                        editAvatarUrl.ifBlank { null },
                        editRole,
                        editDept?.id,
                        editLine?.id,
                        editVerified
                    )
                },
                enabled = !isSubmitting,
                shape = RoundedCornerShape(8.dp)
            ) {
                if (isSubmitting) {
                    CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp, color = Color.White)
                    Spacer(modifier = Modifier.width(6.dp))
                }
                Text("Simpan Perubahan")
            }
        }
    ) {
        Column(
            modifier = Modifier.verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (!errorMessage.isNullOrBlank()) {
                ErrorBanner(message = errorMessage)
            }
            Text("Nama", style = MaterialTheme.typography.labelMedium)
            OutlinedTextField(
                value = editName,
                onValueChange = { editName = it },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Text("Nomor Telepon", style = MaterialTheme.typography.labelMedium)
            OutlinedTextField(
                value = editPhone,
                onValueChange = { editPhone = it },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                modifier = Modifier.fillMaxWidth()
            )
            Text("Avatar URL (Opsional)", style = MaterialTheme.typography.labelMedium)
            OutlinedTextField(
                value = editAvatarUrl,
                onValueChange = { editAvatarUrl = it },
                singleLine = true,
                placeholder = { Text("https://...") },
                modifier = Modifier.fillMaxWidth()
            )
            AppDropdownField(
                label = "Role",
                selectedValue = UserRoles.displayLabel(editRole),
                options = editableRoles.map { it.second },
                onSelect = { label ->
                    editRole = editableRoles.firstOrNull { it.second == label }?.first ?: editRole
                    if (editRole == UserRoles.ADMIN || editRole == UserRoles.SUPER_ADMIN) {
                        editDept = null
                        editLine = null
                    } else if (editRole != UserRoles.LEADER_PRODUCTION) {
                        editLine = null
                    }
                }
            )
            if (editRole != UserRoles.ADMIN && editRole != UserRoles.SUPER_ADMIN) {
                AppDropdownField(
                    label = "Departemen",
                    selectedValue = editDept?.name.orEmpty(),
                    options = departments.map { it.name },
                    onSelect = { name ->
                        editDept = departments.firstOrNull { it.name == name }
                        editLine = null
                    }
                )
            }
            if (editRole == UserRoles.LEADER_PRODUCTION) {
                AppDropdownField(
                    label = "Lini Produksi",
                    selectedValue = editLine?.name.orEmpty(),
                    options = deptLines.map { it.name },
                    onSelect = { name -> editLine = deptLines.firstOrNull { it.name == name } },
                    enabled = editDept != null
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(
                    checked = editVerified,
                    onCheckedChange = { if (!isSelf) editVerified = it },
                    enabled = !isSelf
                )
                Text(
                    text = if (isSelf) "Akun sendiri selalu aktif" else "Akun terverifikasi (aktif)",
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }
    }
}