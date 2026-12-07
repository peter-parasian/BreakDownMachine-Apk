package com.example.myapplication.feature.workflow.ui.approval

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EventAvailable
import androidx.compose.material3.*
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.myapplication.core.common.DateTimeUtils
import com.example.myapplication.core.common.MachineStatuses
import com.example.myapplication.core.ui.components.*
import com.example.myapplication.core.ui.theme.LocalExtendedColors
import com.example.myapplication.feature.workflow.data.CreateKytReportRequest
import com.example.myapplication.feature.workflow.data.RepairScheduleResponse
import com.example.myapplication.feature.workflow.ui.DateRangeFilterRow
import com.example.myapplication.feature.workflow.ui.KytFormDialog
import com.example.myapplication.feature.workflow.ui.RejectReasonDialog

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PendingApprovalsScreen(
    canApproveOrReject: Boolean,
    snackbarHostState: SnackbarHostState,
    contentPadding: PaddingValues,
    viewModel: PendingApprovalsViewModel = hiltViewModel()
) {
    val ext = LocalExtendedColors.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    var kytModalTarget by remember { mutableStateOf<RepairScheduleResponse?>(null) }
    var rejectTarget by remember { mutableStateOf<RepairScheduleResponse?>(null) }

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
        isRefreshing = uiState.isLoading && uiState.schedules.isNotEmpty(),
        onRefresh = { viewModel.loadSchedules(reset = true) },
        modifier = Modifier
            .fillMaxSize()
            .padding(contentPadding)
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item { PageHeader(title = "Jadwal Perbaikan") }

            item {
                AppSegmentedControl(
                    options = listOf("Menunggu Persetujuan", "Semua Jadwal"),
                    selectedIndex = uiState.activeTab,
                    onSelect = viewModel::selectTab
                )
            }

            item {
                SectionCard(contentPadding = PaddingValues(12.dp)) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        AppSearchField(
                            value = uiState.searchQuery,
                            onValueChange = viewModel::onSearchChange,
                            placeholder = "Cari mesin atau rencana perbaikan..."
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
                        onRetry = viewModel::loadInitial,
                        onDismiss = viewModel::clearMessages
                    )
                }
            }

            when {
                uiState.isLoading && uiState.schedules.isEmpty() -> {
                    item { SectionCard { LoadingStateBox("Memuat jadwal perbaikan...") } }
                }
                uiState.schedules.isEmpty() -> {
                    item {
                        SectionCard {
                            EmptyStateBox(
                                icon = Icons.Default.EventAvailable,
                                title = "Tidak ada jadwal perbaikan",
                                subtitle = if (uiState.hasMore) {
                                    "Tidak ada jadwal aktif pada batch terbaru. Muat data lebih lama untuk mencari."
                                } else {
                                    "Jadwal dari Manager Production akan tampil di sini."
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
                                    itemCount = uiState.schedules.size,
                                    itemLabel = "jadwal",
                                    onLoadMore = { viewModel.loadSchedules(reset = false) }
                                )
                            }
                        }
                    }
                }
                else -> {
                    items(uiState.schedules, key = { it.scheduleId }) { item ->
                        val isKytRejected = item.approvalStatus == true &&
                                item.machineStatus == MachineStatuses.PEMERIKSAAN &&
                                !item.hasKytReport
                        val isActionable =
                            (item.approvalStatus == null && item.machineStatus == MachineStatuses.PENDING) ||
                                    isKytRejected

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
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(item.machineName, style = MaterialTheme.typography.titleSmall)
                                        Text(
                                            "${item.lineName} · ${item.departmentName}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    AppTag(text = DateTimeUtils.formatDateWib(item.scheduleDate))
                                }
                                if (isKytRejected) {
                                    StatusBadge("KYT ditolak · ajukan ulang atau tolak jadwal", Tone.Warning)
                                } else if (!isActionable) {
                                    val statusLabel = when (item.approvalStatus) {
                                        false -> "Ditolak" to Tone.Danger
                                        true -> (item.machineStatus ?: "Disetujui") to Tone.Success
                                        null -> "Menunggu" to Tone.Warning
                                    }
                                    StatusBadge(statusLabel.first, statusLabel.second)
                                }
                                Text("Rencana: ${item.description}", style = MaterialTheme.typography.bodySmall)
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        "Penjadwal: ${item.createdByName}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    if (canApproveOrReject && isActionable) {
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Button(
                                                onClick = { kytModalTarget = item },
                                                shape = RoundedCornerShape(8.dp),
                                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                                            ) {
                                                Icon(
                                                    Icons.Default.CheckCircle,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(15.dp)
                                                )
                                                Spacer(modifier = Modifier.width(5.dp))
                                                Text("Buat KYT", style = MaterialTheme.typography.bodySmall)
                                            }
                                            OutlinedButton(
                                                onClick = { rejectTarget = item },
                                                shape = RoundedCornerShape(8.dp),
                                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.error),
                                                colors = ButtonDefaults.outlinedButtonColors(
                                                    contentColor = MaterialTheme.colorScheme.error
                                                ),
                                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                                            ) {
                                                Icon(
                                                    Icons.Default.Close,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(15.dp)
                                                )
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text("Tolak", style = MaterialTheme.typography.bodySmall)
                                            }
                                        }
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
                                    itemCount = uiState.schedules.size,
                                    itemLabel = "jadwal",
                                    onLoadMore = { viewModel.loadSchedules(reset = false) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    kytModalTarget?.let { sched ->
        KytFormDialog(
            title = "Form KYT: ${sched.machineName}",
            subtitle = "Lini: ${sched.lineName} · Jadwal: ${DateTimeUtils.formatDateTimeWib(sched.scheduleDate)}",
            technicians = uiState.technicians,
            initialKyt = null,
            isSubmitting = uiState.isSubmitting,
            submitLabel = "Kirim Laporan KYT",
            onDismiss = { if (!uiState.isSubmitting) kytModalTarget = null },
            onSubmit = { form ->
                val req = CreateKytReportRequest(
                    scheduleId = sched.scheduleId,
                    dangerousMode = form.dangerousMode,
                    prepareProcess = form.prepareProcess,
                    preparePrediction = form.preparePrediction,
                    prepareControl = form.prepareControl,
                    mainProcess = form.mainProcess,
                    mainPrediction = form.mainPrediction,
                    mainControl = form.mainControl,
                    confirmProcess = form.confirmProcess,
                    confirmPrediction = form.confirmPrediction,
                    confirmControl = form.confirmControl,
                    analysis = form.analysis,
                    description = form.description.takeIf { it.isNotBlank() },
                    action = form.action,
                    technicianIds = form.technicianIds
                )
                viewModel.submitKyt(req) { kytModalTarget = null }
            }
        )
    }

    rejectTarget?.let { item ->
        RejectReasonDialog(
            title = "Tolak Jadwal: ${item.machineName}",
            subtitle = "Dijadwalkan oleh ${item.createdByName}",
            submitLabel = "Tolak Jadwal",
            isSubmitting = uiState.isSubmitting,
            onDismiss = { if (!uiState.isSubmitting) rejectTarget = null },
            onSubmit = { reason ->
                viewModel.rejectSchedule(item.scheduleId, reason) { rejectTarget = null }
            }
        )
    }
}