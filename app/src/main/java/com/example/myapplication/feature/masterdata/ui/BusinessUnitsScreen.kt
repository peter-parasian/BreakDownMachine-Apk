package com.example.myapplication.feature.masterdata.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Business
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.*
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.myapplication.core.ui.components.*
import com.example.myapplication.core.ui.theme.LocalExtendedColors
import com.example.myapplication.feature.masterdata.data.DepartmentResponse

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BusinessUnitsScreen(
    snackbarHostState: SnackbarHostState,
    contentPadding: PaddingValues,
    viewModel: BusinessUnitsViewModel = hiltViewModel()
) {
    val ext = LocalExtendedColors.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    var newName by remember { mutableStateOf("") }
    var editingUnit by remember { mutableStateOf<DepartmentResponse?>(null) }
    var deletingUnit by remember { mutableStateOf<DepartmentResponse?>(null) }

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
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item { PageHeader(title = "Unit Bisnis") }

            if (!uiState.errorMessage.isNullOrBlank()) {
                item {
                    ErrorBanner(
                        message = uiState.errorMessage!!,
                        onRetry = { viewModel.load() },
                        onDismiss = viewModel::clearMessages
                    )
                }
            }

            item {
                SectionCard(title = "Tambah Baru") {
                    Text(
                        "Nama Unit Bisnis",
                        style = MaterialTheme.typography.labelMedium,
                        modifier = Modifier.padding(bottom = 6.dp)
                    )
                    OutlinedTextField(
                        value = newName,
                        onValueChange = { newName = it },
                        singleLine = true,
                        enabled = !uiState.isSubmitting,
                        placeholder = { Text("Contoh: Departemen Elektronik") },
                        shape = RoundedCornerShape(8.dp),
                        colors = OutlinedTextFieldDefaults.colors(unfocusedBorderColor = ext.borderColor),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                        Button(
                            onClick = { viewModel.create(newName) { newName = "" } },
                            enabled = !uiState.isSubmitting,
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            if (uiState.isSubmitting) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(14.dp),
                                    strokeWidth = 2.dp,
                                    color = Color.White
                                )
                            } else {
                                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            }
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Tambah")
                        }
                    }
                }
            }

            item {
                SectionCard(title = "Daftar Unit Bisnis", contentPadding = PaddingValues(12.dp)) {
                    AppSearchField(
                        value = uiState.searchQuery,
                        onValueChange = viewModel::onSearchChange,
                        placeholder = "Cari unit bisnis..."
                    )
                }
            }

            when {
                uiState.isLoading && uiState.items.isEmpty() -> {
                    item { SectionCard { LoadingStateBox("Memuat unit bisnis...") } }
                }
                uiState.items.isEmpty() -> {
                    item {
                        SectionCard {
                            EmptyStateBox(
                                icon = Icons.Default.Business,
                                title = "Belum ada unit bisnis",
                                subtitle = "Tambahkan unit bisnis baru atau ubah kata kunci pencarian."
                            )
                        }
                    }
                }
                else -> {
                    items(uiState.items, key = { it.id }) { bu ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, ext.borderColor),
                            shadowElevation = 1.dp
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(bu.name, style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        "#${bu.id}",
                                        style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    OutlinedButton(
                                        onClick = { editingUnit = bu },
                                        shape = RoundedCornerShape(8.dp),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                                    ) {
                                        Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(14.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Edit", style = MaterialTheme.typography.bodySmall)
                                    }
                                    OutlinedButton(
                                        onClick = { deletingUnit = bu },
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
                    item {
                        SectionCard(contentPadding = PaddingValues(0.dp)) {
                            PaginationFooter(
                                totalItems = uiState.totalItems,
                                itemLabel = "unit bisnis",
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

    editingUnit?.let { unit ->
        var editName by remember(unit.id) { mutableStateOf(unit.name) }
        AppDialog(
            title = "Edit Unit Bisnis",
            onDismiss = { if (!uiState.isSubmitting) editingUnit = null },
            footer = {
                OutlinedButton(
                    onClick = { editingUnit = null },
                    enabled = !uiState.isSubmitting,
                    shape = RoundedCornerShape(8.dp)
                ) { Text("Batal") }
                Button(
                    onClick = { viewModel.update(unit.id, editName) { editingUnit = null } },
                    enabled = !uiState.isSubmitting,
                    shape = RoundedCornerShape(8.dp)
                ) { Text("Simpan Perubahan") }
            }
        ) {
            Text("Nama Unit Bisnis", style = MaterialTheme.typography.labelMedium)
            Spacer(modifier = Modifier.height(6.dp))
            OutlinedTextField(
                value = editName,
                onValueChange = { editName = it },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }

    deletingUnit?.let { unit ->
        ConfirmActionDialog(
            title = "Hapus Unit Bisnis",
            message = "Apakah Anda yakin ingin menghapus '${unit.name}'?",
            confirmLabel = "Hapus",
            isDestructive = true,
            isLoading = uiState.isSubmitting,
            onDismiss = { deletingUnit = null },
            onConfirm = { viewModel.delete(unit.id) { deletingUnit = null } }
        )
    }
}