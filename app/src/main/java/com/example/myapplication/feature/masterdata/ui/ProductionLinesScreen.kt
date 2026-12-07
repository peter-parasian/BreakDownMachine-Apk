package com.example.myapplication.feature.masterdata.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Factory
import androidx.compose.material3.*
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.myapplication.core.ui.components.*
import com.example.myapplication.core.ui.theme.LocalExtendedColors
import com.example.myapplication.feature.masterdata.data.DepartmentResponse
import com.example.myapplication.feature.masterdata.data.LineResponse

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProductionLinesScreen(
    snackbarHostState: SnackbarHostState,
    contentPadding: PaddingValues,
    viewModel: ProductionLinesViewModel = hiltViewModel()
) {
    val ext = LocalExtendedColors.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    var newName by remember { mutableStateOf("") }
    var selectedDept by remember { mutableStateOf<DepartmentResponse?>(null) }
    var editingLine by remember { mutableStateOf<LineResponse?>(null) }
    var deletingLine by remember { mutableStateOf<LineResponse?>(null) }

    LaunchedEffect(Unit) {
        viewModel.onScreenVisible()
    }

    LaunchedEffect(uiState.departments) {
        selectedDept = selectedDept?.let { current ->
            uiState.departments.firstOrNull { it.id == current.id }
        }
    }

    LaunchedEffect(uiState.successMessage) {
        uiState.successMessage?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearMessages()
        }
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
            item { PageHeader(title = "Lini Produksi") }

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
                        "Nama Lini Produksi",
                        style = MaterialTheme.typography.labelMedium,
                        modifier = Modifier.padding(bottom = 6.dp)
                    )
                    OutlinedTextField(
                        value = newName,
                        onValueChange = { newName = it },
                        singleLine = true,
                        enabled = !uiState.isSubmitting,
                        placeholder = { Text("Contoh: Lini Pompa 3") },
                        shape = RoundedCornerShape(8.dp),
                        colors = OutlinedTextFieldDefaults.colors(unfocusedBorderColor = ext.borderColor),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    AppDropdownField(
                        label = "Unit Bisnis",
                        selectedValue = selectedDept?.name.orEmpty(),
                        options = uiState.departments.map { it.name },
                        onSelect = { name -> selectedDept = uiState.departments.firstOrNull { it.name == name } },
                        placeholder = "Pilih unit bisnis",
                        enabled = !uiState.isSubmitting
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                        Button(
                            onClick = {
                                viewModel.create(selectedDept?.id, newName) {
                                    newName = ""
                                    selectedDept = null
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
                SectionCard(title = "Daftar Lini Produksi", contentPadding = PaddingValues(12.dp)) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        val filterLabel = uiState.departments
                            .firstOrNull { it.id == uiState.filterDepartmentId }?.name
                            ?: "Semua unit bisnis"
                        AppDropdownField(
                            selectedValue = filterLabel,
                            options = listOf("Semua unit bisnis") + uiState.departments.map { it.name },
                            onSelect = { selected ->
                                val id = if (selected == "Semua unit bisnis") null
                                else uiState.departments.firstOrNull { it.name == selected }?.id
                                viewModel.setDepartmentFilter(id)
                            }
                        )
                        AppSearchField(
                            value = uiState.searchQuery,
                            onValueChange = viewModel::onSearchChange,
                            placeholder = "Cari lini atau unit bisnis..."
                        )
                    }
                }
            }

            when {
                uiState.isLoading && uiState.items.isEmpty() -> {
                    item { SectionCard { LoadingStateBox("Memuat lini produksi...") } }
                }
                uiState.items.isEmpty() -> {
                    item {
                        SectionCard {
                            EmptyStateBox(
                                icon = Icons.Default.Factory,
                                title = "Belum ada lini produksi",
                                subtitle = "Tambahkan lini produksi atau ubah filter."
                            )
                        }
                    }
                }
                else -> {
                    items(uiState.items, key = { it.id }) { pl ->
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
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(pl.name, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    AppTag(text = pl.departmentName)
                                }
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        OutlinedButton(
                                            onClick = { editingLine = pl },
                                            shape = RoundedCornerShape(8.dp),
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                                        ) {
                                            Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(14.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("Edit", style = MaterialTheme.typography.bodySmall)
                                        }
                                        OutlinedButton(
                                            onClick = { deletingLine = pl },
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
                                itemLabel = "lini produksi",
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

    editingLine?.let { pl ->
        var editName by remember(pl.id) { mutableStateOf(pl.name) }
        var editDept by remember(pl.id) {
            mutableStateOf(uiState.departments.firstOrNull { it.id == pl.departmentId })
        }
        AppDialog(
            title = "Edit Lini Produksi",
            onDismiss = { if (!uiState.isSubmitting) editingLine = null },
            footer = {
                OutlinedButton(
                    onClick = { editingLine = null },
                    enabled = !uiState.isSubmitting,
                    shape = RoundedCornerShape(8.dp)
                ) { Text("Batal") }
                Button(
                    onClick = { viewModel.update(pl.id, editDept?.id, editName) { editingLine = null } },
                    enabled = !uiState.isSubmitting,
                    shape = RoundedCornerShape(8.dp)
                ) { Text("Simpan Perubahan") }
            }
        ) {
            Text("Nama Lini Produksi", style = MaterialTheme.typography.labelMedium)
            Spacer(modifier = Modifier.height(6.dp))
            OutlinedTextField(
                value = editName,
                onValueChange = { editName = it },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(12.dp))
            AppDropdownField(
                label = "Unit Bisnis",
                selectedValue = editDept?.name.orEmpty(),
                options = uiState.departments.map { it.name },
                onSelect = { name -> editDept = uiState.departments.firstOrNull { it.name == name } }
            )
        }
    }

    deletingLine?.let { pl ->
        ConfirmActionDialog(
            title = "Hapus Lini Produksi",
            message = "Apakah Anda yakin ingin menghapus lini '${pl.name}'?",
            confirmLabel = "Hapus",
            isDestructive = true,
            isLoading = uiState.isSubmitting,
            onDismiss = { deletingLine = null },
            onConfirm = { viewModel.delete(pl.id) { deletingLine = null } }
        )
    }
}