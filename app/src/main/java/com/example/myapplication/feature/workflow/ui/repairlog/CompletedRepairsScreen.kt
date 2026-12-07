package com.example.myapplication.feature.workflow.ui.repairlog

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Handyman
import androidx.compose.material3.*
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.myapplication.core.common.DateTimeUtils
import com.example.myapplication.core.common.MachineStatuses
import com.example.myapplication.core.ui.components.*
import com.example.myapplication.core.ui.theme.LocalExtendedColors
import com.example.myapplication.feature.workflow.data.RepairLogResponse
import com.example.myapplication.feature.workflow.ui.DateRangeFilterRow

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CompletedRepairsScreen(
    canComplete: Boolean,
    snackbarHostState: SnackbarHostState,
    contentPadding: PaddingValues,
    viewModel: CompletedRepairsViewModel = hiltViewModel()
) {
    val ext = LocalExtendedColors.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    var completeTarget by remember { mutableStateOf<RepairLogResponse?>(null) }

    LaunchedEffect(Unit) {
        viewModel.onScreenVisible()
    }

    LaunchedEffect(uiState.successMessage) {
        uiState.successMessage?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearMessages()
        }
    }

    val filteredItems = remember(uiState.items, uiState.searchQuery) {
        val q = uiState.searchQuery.trim()
        if (q.isEmpty()) uiState.items
        else uiState.items.filter {
            it.machineName.contains(q, ignoreCase = true) ||
                    it.lineName.contains(q, ignoreCase = true) ||
                    it.departmentName.contains(q, ignoreCase = true)
        }
    }

    PullToRefreshBox(
        isRefreshing = uiState.isLoading && uiState.items.isNotEmpty(),
        onRefresh = { viewModel.load(reset = true) },
        modifier = Modifier
            .fillMaxSize()
            .padding(contentPadding)
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item { PageHeader(title = if (canComplete) "Perbaikan Selesai" else "Log Perbaikan") }

            item {
                AppSegmentedControl(
                    options = listOf("Dalam Perbaikan", "Selesai", "Semua"),
                    selectedIndex = uiState.filterTab,
                    onSelect = viewModel::selectTab
                )
            }

            item {
                SectionCard(contentPadding = PaddingValues(12.dp)) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        AppSearchField(
                            value = uiState.searchQuery,
                            onValueChange = viewModel::onSearchChange,
                            placeholder = "Filter mesin atau lini..."
                        )
                        DateRangeFilterRow(
                            dateFrom = uiState.dateFrom,
                            dateTo = uiState.dateTo,
                            onRangeChange = viewModel::setDateRange
                        )
                    }
                }
            }

            if (!uiState.errorMessage.isNullOrBlank()) {
                item {
                    ErrorBanner(
                        message = uiState.errorMessage!!,
                        onRetry = { viewModel.load(reset = true) },
                        onDismiss = viewModel::clearMessages
                    )
                }
            }

            when {
                uiState.isLoading && uiState.items.isEmpty() -> {
                    item { SectionCard { LoadingStateBox("Memuat log perbaikan...") } }
                }
                filteredItems.isEmpty() -> {
                    item {
                        SectionCard {
                            EmptyStateBox(
                                icon = Icons.Default.Handyman,
                                title = "Tidak ada log perbaikan",
                                subtitle = if (uiState.hasMore) {
                                    "Tidak ada data cocok pada batch termuat. Muat data lebih lama untuk mencari."
                                } else {
                                    "Log perbaikan aktif atau selesai dalam rentang tanggal akan muncul di sini."
                                }
                            )
                        }
                    }
                    if (uiState.hasMore) {
                        item {
                            SectionCard(contentPadding = PaddingValues(0.dp)) {
                                LoadMoreFooter(
                                    hasMore = true,
                                    isLoadingMore = uiState.isLoadingMore,
                                    itemCount = uiState.items.size,
                                    itemLabel = "perbaikan",
                                    onLoadMore = { viewModel.load(reset = false) }
                                )
                            }
                        }
                    }
                }
                else -> {
                    items(filteredItems, key = { it.logId }) { item ->
                        val isCompleted = item.repairCompletionTime != null
                        val canClickComplete = canComplete &&
                                !isCompleted &&
                                item.kytApprovalTime != null &&
                                item.machineStatus == MachineStatuses.PERBAIKAN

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
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(item.machineName, style = MaterialTheme.typography.titleSmall)
                                        Text(
                                            "${item.lineName} · ${item.departmentName}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    if (canClickComplete) {
                                        Button(
                                            onClick = { completeTarget = item },
                                            shape = RoundedCornerShape(8.dp),
                                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                                        ) {
                                            Text("Selesai", style = MaterialTheme.typography.bodySmall)
                                        }
                                    } else {
                                        StatusBadge(
                                            status = if (isCompleted) "Selesai" else (item.machineStatus ?: "Aktif"),
                                            toneOverride = if (isCompleted) Tone.Success else Tone.Warning
                                        )
                                    }
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        "Persetujuan KYT:",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    if (item.kytApprovalTime != null) {
                                        Text(
                                            text = DateTimeUtils.formatDateTimeWib(item.kytApprovalTime),
                                            style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                                            fontWeight = FontWeight.Medium
                                        )
                                    } else {
                                        StatusBadge("Belum Disetujui")
                                    }
                                }
                                if (item.repairCompletionTime != null) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            "Selesai Perbaikan:",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            text = DateTimeUtils.formatDateTimeWib(item.repairCompletionTime),
                                            style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                                            fontWeight = FontWeight.Medium
                                        )
                                    }
                                }
                            }
                        }
                    }
                    if (uiState.hasMore) {
                        item {
                            SectionCard(contentPadding = PaddingValues(0.dp)) {
                                LoadMoreFooter(
                                    hasMore = uiState.hasMore,
                                    isLoadingMore = uiState.isLoadingMore,
                                    itemCount = uiState.items.size,
                                    itemLabel = "perbaikan",
                                    onLoadMore = { viewModel.load(reset = false) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    completeTarget?.let { log ->
        ConfirmActionDialog(
            title = "Konfirmasi Selesai Perbaikan",
            message = "Apakah perbaikan mesin '${log.machineName}' sudah tuntas dan aman dioperasikan kembali?",
            confirmLabel = "Ya, Selesai",
            isLoading = uiState.isSubmitting,
            onDismiss = { completeTarget = null },
            onConfirm = { viewModel.completeRepair(log.logId) { completeTarget = null } }
        )
    }
}