package com.example.myapplication.feature.users.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.*
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.myapplication.core.common.UserRoles
import com.example.myapplication.core.ui.components.*
import com.example.myapplication.core.ui.theme.LocalExtendedColors
import com.example.myapplication.feature.users.data.UserResponse

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VerifyUsersScreen(
    snackbarHostState: SnackbarHostState,
    contentPadding: PaddingValues,
    viewModel: VerifyUsersViewModel = hiltViewModel()
) {
    val ext = LocalExtendedColors.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    var verifyTarget by remember { mutableStateOf<UserResponse?>(null) }
    var deleteTarget by remember { mutableStateOf<UserResponse?>(null) }

    LaunchedEffect(Unit) {
        viewModel.onScreenVisible()
    }

    LaunchedEffect(uiState.successMessage) {
        uiState.successMessage?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearMessages()
        }
    }

    PullToRefreshBox(
        isRefreshing = uiState.isLoading && uiState.items.isNotEmpty(),
        onRefresh = { viewModel.load() },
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
                PageHeader(title = "Verifikasi Pengguna") {
                    if (uiState.totalItems > 0) {
                        StatusBadge("${uiState.totalItems} menunggu", Tone.Warning)
                    }
                }
            }

            if (!uiState.errorMessage.isNullOrBlank()) {
                item {
                    ErrorBanner(
                        message = uiState.errorMessage!!,
                        onRetry = { viewModel.loadInitial() },
                        onDismiss = viewModel::clearMessages
                    )
                }
            }

            when {
                uiState.isLoading && uiState.items.isEmpty() -> {
                    item { SectionCard { LoadingStateBox("Memuat daftar tunggu verifikasi...") } }
                }
                uiState.items.isEmpty() -> {
                    item {
                        SectionCard {
                            EmptyStateBox(
                                icon = Icons.Default.VerifiedUser,
                                title = "Semua pengguna sudah terverifikasi",
                                subtitle = "Pendaftaran akun baru yang menunggu persetujuan akan tampil di sini."
                            )
                        }
                    }
                }
                else -> {
                    items(uiState.items, key = { it.id }) { user ->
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
                                        Text(
                                            text = buildString {
                                                append(user.userName ?: "-")
                                                if (!user.departmentName.isNullOrBlank()) append(" · ${user.departmentName}")
                                                if (!user.lineName.isNullOrBlank()) append(" · ${user.lineName}")
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    AppTag(text = UserRoles.displayLabel(user.role), primary = true)
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = user.phone ?: "-",
                                        style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        OutlinedButton(
                                            onClick = { deleteTarget = user },
                                            shape = RoundedCornerShape(8.dp),
                                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.error),
                                            colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                                        ) {
                                            Icon(Icons.Default.Close, contentDescription = null, modifier = Modifier.size(14.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("Tolak", style = MaterialTheme.typography.bodySmall)
                                        }
                                        Button(
                                            onClick = { verifyTarget = user },
                                            shape = RoundedCornerShape(8.dp),
                                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                                        ) {
                                            Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(15.dp))
                                            Spacer(modifier = Modifier.width(5.dp))
                                            Text("Verifikasi", style = MaterialTheme.typography.bodySmall)
                                        }
                                    }
                                }
                            }
                        }
                    }
                    item {
                        SectionCard(contentPadding = PaddingValues(0.dp)) {
                            PaginationFooter(
                                totalItems = uiState.totalItems,
                                itemLabel = "pengguna",
                                currentPage = uiState.page,
                                totalPages = uiState.totalPages,
                                onPageChange = { viewModel.load(it) }
                            )
                        }
                    }
                }
            }
        }
    }

    verifyTarget?.let { u ->
        var roleCode by remember(u.id) { mutableStateOf(u.role) }
        var dept by remember(u.id) { mutableStateOf(uiState.departments.firstOrNull { it.id == u.departmentId }) }
        var line by remember(u.id) { mutableStateOf(uiState.lines.firstOrNull { it.id == u.lineId }) }
        val deptLines = remember(dept, uiState.lines) { uiState.lines.filter { it.departmentId == dept?.id } }

        AppDialog(
            title = "Verifikasi Akun: ${u.name}",
            onDismiss = { if (!uiState.isSubmitting) verifyTarget = null },
            footer = {
                OutlinedButton(
                    onClick = { verifyTarget = null },
                    enabled = !uiState.isSubmitting,
                    shape = RoundedCornerShape(8.dp)
                ) { Text("Batal") }
                Button(
                    onClick = {
                        viewModel.verifyUser(u.id, roleCode, dept?.id, line?.id) { verifyTarget = null }
                    },
                    enabled = !uiState.isSubmitting,
                    shape = RoundedCornerShape(8.dp)
                ) {
                    if (uiState.isSubmitting) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(14.dp),
                            strokeWidth = 2.dp,
                            color = Color.White
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                    }
                    Text("Aktifkan Akun")
                }
            }
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "Pastikan role dan unit kerja pengguna sesuai sebelum mengaktifkan akun.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                AppDropdownField(
                    label = "Role",
                    selectedValue = UserRoles.displayLabel(roleCode),
                    options = UserRoles.selfRegistrableRoles.map { it.second },
                    onSelect = { label ->
                        roleCode = UserRoles.selfRegistrableRoles.firstOrNull { it.second == label }?.first ?: roleCode
                        if (roleCode == UserRoles.ADMIN) {
                            dept = null
                            line = null
                        } else if (roleCode != UserRoles.LEADER_PRODUCTION) {
                            line = null
                        }
                    }
                )
                if (roleCode != UserRoles.ADMIN) {
                    AppDropdownField(
                        label = "Departemen",
                        selectedValue = dept?.name.orEmpty(),
                        options = uiState.departments.map { it.name },
                        onSelect = { name ->
                            dept = uiState.departments.firstOrNull { it.name == name }
                            line = null
                        }
                    )
                }
                if (roleCode == UserRoles.LEADER_PRODUCTION) {
                    AppDropdownField(
                        label = "Lini Produksi",
                        selectedValue = line?.name.orEmpty(),
                        options = deptLines.map { it.name },
                        onSelect = { name -> line = deptLines.firstOrNull { it.name == name } },
                        enabled = dept != null
                    )
                }
            }
        }
    }

    deleteTarget?.let { u ->
        ConfirmActionDialog(
            title = "Tolak Pendaftaran",
            message = "Akun '${u.name}' (${u.userName}) akan dihapus permanen. Lanjutkan?",
            confirmLabel = "Hapus Akun",
            isDestructive = true,
            isLoading = uiState.isSubmitting,
            onDismiss = { deleteTarget = null },
            onConfirm = { viewModel.rejectAndDeleteUser(u.id) { deleteTarget = null } }
        )
    }
}