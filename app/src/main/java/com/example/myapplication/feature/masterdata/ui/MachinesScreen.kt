package com.example.myapplication.feature.masterdata.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.PrecisionManufacturing
import androidx.compose.material3.*
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.myapplication.core.common.MachineStatuses
import com.example.myapplication.core.ui.components.*
import com.example.myapplication.core.ui.theme.LocalExtendedColors
import com.example.myapplication.feature.masterdata.data.LineResponse
import com.example.myapplication.feature.masterdata.data.MachineAssignmentRequest
import com.example.myapplication.feature.masterdata.data.MachineResponse

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MachinesScreen(
    snackbarHostState: SnackbarHostState,
    contentPadding: PaddingValues,
    viewModel: MachinesViewModel = hiltViewModel()
) {
    val ext = LocalExtendedColors.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    var newName by remember { mutableStateOf("") }
    var newStatus by remember { mutableStateOf(MachineStatuses.OPERASIONAL) }
    var selectedLines by remember { mutableStateOf<List<LineResponse>>(emptyList()) }
    var linePickLabel by remember { mutableStateOf("") }
    var editingMachine by remember { mutableStateOf<MachineResponse?>(null) }
    var deletingMachine by remember { mutableStateOf<MachineResponse?>(null) }

    LaunchedEffect(Unit) {
        viewModel.onScreenVisible()
    }

    LaunchedEffect(uiState.successMessage) {
        uiState.successMessage?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearMessages()
        }
    }

    val lineOptionsMap = remember(uiState.lines) {
        uiState.lines.associateBy { "${it.name} (${it.departmentName})" }
    }

    PullToRefreshBox(
        isRefreshing = uiState.isLoading && uiState.items.isNotEmpty(),
        onRefresh = { viewModel.refreshAll() },
        modifier = Modifier
            .fillMaxSize()
            .padding(contentPadding)
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item { PageHeader(title = "Mesin") }

            if (!uiState.errorMessage.isNullOrBlank()) {
                item {
                    ErrorBanner(
                        message = uiState.errorMessage!!,
                        onRetry = { viewModel.refreshAll() },
                        onDismiss = viewModel::clearMessages
                    )
                }
            }

            item {
                SectionCard(title = "Tambah Baru") {
                    Text(
                        "Nama Mesin",
                        style = MaterialTheme.typography.labelMedium,
                        modifier = Modifier.padding(bottom = 6.dp)
                    )
                    OutlinedTextField(
                        value = newName,
                        onValueChange = { newName = it },
                        singleLine = true,
                        enabled = !uiState.isSubmitting,
                        placeholder = { Text("Contoh: Laser Marking Machine") },
                        shape = RoundedCornerShape(8.dp),
                        colors = OutlinedTextFieldDefaults.colors(unfocusedBorderColor = ext.borderColor),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    AppDropdownField(
                        label = "Status Awal",
                        selectedValue = newStatus,
                        options = MachineStatuses.allStatuses,
                        onSelect = { newStatus = it },
                        enabled = !uiState.isSubmitting
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        "Penempatan Lini Produksi",
                        style = MaterialTheme.typography.labelMedium,
                        modifier = Modifier.padding(bottom = 6.dp)
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.Bottom) {
                        AppDropdownField(
                            selectedValue = linePickLabel,
                            options = lineOptionsMap.keys.toList(),
                            onSelect = { linePickLabel = it },
                            placeholder = "Pilih lini...",
                            enabled = !uiState.isSubmitting,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedButton(
                            onClick = {
                                val line = lineOptionsMap[linePickLabel]
                                if (line != null && selectedLines.none { it.id == line.id }) {
                                    selectedLines = selectedLines + line
                                    linePickLabel = ""
                                }
                            },
                            enabled = !uiState.isSubmitting && linePickLabel.isNotBlank(),
                            shape = RoundedCornerShape(8.dp)
                        ) { Text("Tambah") }
                    }
                    if (selectedLines.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(8.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            selectedLines.forEach { ln ->
                                RemovableTag(
                                    text = "${ln.name} (${ln.departmentName})",
                                    onRemove = { selectedLines = selectedLines.filterNot { it.id == ln.id } }
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                        Button(
                            onClick = {
                                viewModel.create(newName, newStatus, selectedLines) {
                                    newName = ""
                                    newStatus = MachineStatuses.OPERASIONAL
                                    selectedLines = emptyList()
                                    linePickLabel = ""
                                }
                            },
                            enabled = !uiState.isSubmitting,
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Tambah")
                        }
                    }
                }
            }

            item {
                SectionCard(title = "Daftar Mesin", contentPadding = PaddingValues(12.dp)) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        AppDropdownField(
                            selectedValue = uiState.filterStatus ?: "Semua status",
                            options = listOf("Semua status") + MachineStatuses.allStatuses,
                            onSelect = { selected ->
                                viewModel.setStatusFilter(if (selected == "Semua status") null else selected)
                            }
                        )
                        AppSearchField(
                            value = uiState.searchQuery,
                            onValueChange = viewModel::onSearchChange,
                            placeholder = "Cari nama mesin..."
                        )
                    }
                }
            }

            when {
                uiState.isLoading && uiState.items.isEmpty() -> {
                    item { SectionCard { LoadingStateBox("Memuat data mesin...") } }
                }
                uiState.items.isEmpty() -> {
                    item {
                        SectionCard {
                            EmptyStateBox(
                                icon = Icons.Default.PrecisionManufacturing,
                                title = "Belum ada mesin",
                                subtitle = "Tambahkan mesin atau ubah filter status."
                            )
                        }
                    }
                }
                else -> {
                    items(uiState.items, key = { it.id }) { m ->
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
                                        Text(m.name, style = MaterialTheme.typography.titleSmall)
                                        Text(
                                            text = m.assignments.joinToString(", ") {
                                                "${it.lineName} (${it.departmentName})"
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(8.dp))
                                    StatusBadge(m.status ?: MachineStatuses.OPERASIONAL)
                                }
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        OutlinedButton(
                                            onClick = { editingMachine = m },
                                            shape = RoundedCornerShape(8.dp),
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                                        ) {
                                            Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(14.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("Edit", style = MaterialTheme.typography.bodySmall)
                                        }
                                        OutlinedButton(
                                            onClick = { deletingMachine = m },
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
                    item {
                        SectionCard(contentPadding = PaddingValues(0.dp)) {
                            PaginationFooter(
                                totalItems = uiState.totalItems,
                                itemLabel = "mesin",
                                currentPage = uiState.page,
                                pageSize = uiState.pageSize,
                                totalPages = uiState.totalPages,
                                onPageChange = { viewModel.load(it) }
                            )
                        }
                    }
                }
            }
        }
    }

    editingMachine?.let { m ->
        var editName by remember(m.id) { mutableStateOf(m.name) }
        var editStatus by remember(m.id) { mutableStateOf(m.status ?: MachineStatuses.OPERASIONAL) }
        var assigned by remember(m.id) {
            mutableStateOf(m.assignments.map {
                Triple(it.departmentId, it.lineId, "${it.lineName} (${it.departmentName})")
            })
        }
        var lineToAddLabel by remember { mutableStateOf("") }

        AppDialog(
            title = "Edit Mesin",
            onDismiss = { if (!uiState.isSubmitting) editingMachine = null },
            footer = {
                OutlinedButton(
                    onClick = { editingMachine = null },
                    enabled = !uiState.isSubmitting,
                    shape = RoundedCornerShape(8.dp)
                ) { Text("Batal") }
                Button(
                    onClick = {
                        viewModel.update(
                            m.id,
                            editName,
                            editStatus,
                            assigned.map { MachineAssignmentRequest(it.first, it.second) }
                        ) { editingMachine = null }
                    },
                    enabled = !uiState.isSubmitting,
                    shape = RoundedCornerShape(8.dp)
                ) { Text("Simpan Perubahan") }
            }
        ) {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Nama Mesin", style = MaterialTheme.typography.labelMedium)
                OutlinedTextField(
                    value = editName,
                    onValueChange = { editName = it },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                AppDropdownField(
                    label = "Status Mesin",
                    selectedValue = editStatus,
                    options = MachineStatuses.allStatuses,
                    onSelect = { editStatus = it }
                )

                Text("Penempatan Lini Produksi", style = MaterialTheme.typography.labelMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.Bottom) {
                    AppDropdownField(
                        selectedValue = lineToAddLabel,
                        options = lineOptionsMap.keys.toList(),
                        onSelect = { lineToAddLabel = it },
                        placeholder = "Pilih lini...",
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedButton(
                        onClick = {
                            val line = lineOptionsMap[lineToAddLabel]
                            if (line != null && assigned.none { it.second == line.id }) {
                                assigned = assigned + Triple(line.departmentId, line.id, lineToAddLabel)
                                lineToAddLabel = ""
                            }
                        },
                        enabled = lineToAddLabel.isNotBlank(),
                        shape = RoundedCornerShape(8.dp)
                    ) { Text("Tambah") }
                }
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    assigned.forEach { entry ->
                        RemovableTag(
                            text = entry.third,
                            onRemove = {
                                if (assigned.size > 1) {
                                    assigned = assigned.filterNot { it.second == entry.second }
                                }
                            }
                        )
                    }
                }
            }
        }
    }

    deletingMachine?.let { m ->
        ConfirmActionDialog(
            title = "Hapus Mesin",
            message = "Apakah Anda yakin ingin menghapus mesin '${m.name}'?",
            confirmLabel = "Hapus",
            isDestructive = true,
            isLoading = uiState.isSubmitting,
            onDismiss = { deletingMachine = null },
            onConfirm = { viewModel.delete(m.id) { deletingMachine = null } }
        )
    }
}