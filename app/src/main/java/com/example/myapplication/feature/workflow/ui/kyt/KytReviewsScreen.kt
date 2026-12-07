package com.example.myapplication.feature.workflow.ui.kyt

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AssignmentTurnedIn
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.myapplication.core.common.DangerousModeOptions
import com.example.myapplication.core.common.DateTimeUtils
import com.example.myapplication.core.common.MachineStatuses
import com.example.myapplication.core.ui.components.*
import com.example.myapplication.core.ui.theme.LocalExtendedColors
import com.example.myapplication.feature.workflow.data.KytReportResponse
import com.example.myapplication.feature.workflow.data.UpdateKytReportRequest
import com.example.myapplication.feature.workflow.ui.DateRangeFilterRow
import com.example.myapplication.feature.workflow.ui.KytFormDialog
import com.example.myapplication.feature.workflow.ui.RejectReasonDialog

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun KytReviewsScreen(
    canReview: Boolean,
    canEditPending: Boolean,
    snackbarHostState: SnackbarHostState,
    contentPadding: PaddingValues,
    viewModel: KytReviewsViewModel = hiltViewModel()
) {
    val ext = LocalExtendedColors.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    var reviewTarget by remember { mutableStateOf<KytReportResponse?>(null) }
    var editTarget by remember { mutableStateOf<KytReportResponse?>(null) }
    var deleteTarget by remember { mutableStateOf<KytReportResponse?>(null) }
    var rejectTarget by remember { mutableStateOf<KytReportResponse?>(null) }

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
            item { PageHeader(title = if (canReview) "Persetujuan KYT" else "Dokumen KYT") }

            item {
                AppSegmentedControl(
                    options = listOf("Menunggu", "Disetujui", "Ditolak", "Semua"),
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
                            placeholder = "Cari mesin, teknisi, atau analisis..."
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
                uiState.isLoading && uiState.items.isEmpty() -> {
                    item { SectionCard { LoadingStateBox("Memuat dokumen KYT...") } }
                }
                uiState.items.isEmpty() -> {
                    item {
                        SectionCard {
                            EmptyStateBox(
                                icon = Icons.Default.AssignmentTurnedIn,
                                title = "Tidak ada dokumen KYT",
                                subtitle = if (uiState.hasMore) {
                                    "Tidak ada KYT sesuai filter di batch terbaru. Muat data lebih lama untuk mencari."
                                } else {
                                    "Dokumen KYT akan muncul di sini sesuai filter status."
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
                                    itemLabel = "dokumen KYT",
                                    onLoadMore = { viewModel.load(reset = false) }
                                )
                            }
                        }
                    }
                }
                else -> {
                    items(uiState.items, key = { it.kytId }) { item ->
                        val (statusLabel, tone) = when (item.approvalStatus) {
                            true -> "Disetujui" to Tone.Success
                            false -> "Ditolak" to Tone.Danger
                            null -> "Menunggu" to Tone.Warning
                        }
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
                                            "KYT #${item.kytId} · Pembuat: ${item.createdByName}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    StatusBadge(statusLabel, tone)
                                }
                                Text(
                                    item.analysis,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        DateTimeUtils.formatDateTimeWib(item.createdAt),
                                        style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Button(
                                        onClick = { reviewTarget = item },
                                        shape = RoundedCornerShape(8.dp),
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                                    ) {
                                        Icon(
                                            Icons.Default.Search,
                                            contentDescription = null,
                                            modifier = Modifier.size(15.dp)
                                        )
                                        Spacer(modifier = Modifier.width(5.dp))
                                        Text("Lihat", style = MaterialTheme.typography.bodySmall)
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
                                    itemLabel = "dokumen KYT",
                                    onLoadMore = { viewModel.load(reset = false) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    reviewTarget?.let { kyt ->
        val isPending = kyt.approvalStatus == null
        val canLeaderModify =
            canEditPending && isPending && kyt.machineStatus == MachineStatuses.PEMERIKSAAN

        AppDialog(
            title = "Detail KYT: ${kyt.machineName}",
            onDismiss = { if (!uiState.isSubmitting) reviewTarget = null },
            footer = {
                if (canReview && isPending) {
                    OutlinedButton(
                        onClick = {
                            rejectTarget = kyt
                            reviewTarget = null
                        },
                        enabled = !uiState.isSubmitting,
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = MaterialTheme.colorScheme.error
                        )
                    ) { Text("Tolak") }
                    Button(
                        onClick = { viewModel.approve(kyt.kytId) { reviewTarget = null } },
                        enabled = !uiState.isSubmitting,
                        shape = RoundedCornerShape(8.dp)
                    ) { Text("Setuju") }
                } else if (canLeaderModify) {
                    OutlinedButton(
                        onClick = {
                            deleteTarget = kyt
                            reviewTarget = null
                        },
                        enabled = !uiState.isSubmitting,
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = MaterialTheme.colorScheme.error
                        )
                    ) { Text("Hapus") }
                    Button(
                        onClick = {
                            editTarget = kyt
                            reviewTarget = null
                        },
                        enabled = !uiState.isSubmitting,
                        shape = RoundedCornerShape(8.dp)
                    ) { Text("Edit KYT") }
                } else {
                    OutlinedButton(
                        onClick = { reviewTarget = null },
                        shape = RoundedCornerShape(8.dp)
                    ) { Text("Tutup") }
                }
            }
        ) {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    "Dept: ${kyt.departmentName} · Pengisi: ${kyt.createdByName}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (!kyt.reviewedByName.isNullOrBlank()) {
                    Text(
                        "Peninjau: ${kyt.reviewedByName}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Text("Teknisi Pelaksana", style = MaterialTheme.typography.titleSmall)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    kyt.technicians.forEach { AppTag(text = it.name, primary = true) }
                }

                Text(
                    "Analisis Masalah",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(kyt.analysis, style = MaterialTheme.typography.bodySmall)
                Text(
                    "Tindakan Perbaikan",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(kyt.action, style = MaterialTheme.typography.bodySmall)
                if (kyt.description.isNotBlank()) {
                    Text(
                        "Catatan Tambahan",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(kyt.description, style = MaterialTheme.typography.bodySmall)
                }

                Text("Potensi Bahaya", style = MaterialTheme.typography.titleSmall)
                DangerousModeOptions.options.forEach { (value, label) ->
                    CheckChip(
                        label = label,
                        checked = (kyt.dangerousMode and value) != 0,
                        readOnly = true
                    )
                }

                HorizontalDivider(color = ext.borderColor)
                Text("1. Persiapan", style = MaterialTheme.typography.titleSmall)
                Text(
                    "• Proses: ${kyt.prepareProcess}\n• Prediksi: ${kyt.preparePrediction}\n• Pengendalian: ${kyt.prepareControl}",
                    style = MaterialTheme.typography.bodySmall
                )

                Text("2. Pelaksanaan", style = MaterialTheme.typography.titleSmall)
                Text(
                    "• Proses: ${kyt.mainProcess}\n• Prediksi: ${kyt.mainPrediction}\n• Pengendalian: ${kyt.mainControl}",
                    style = MaterialTheme.typography.bodySmall
                )

                Text("3. Konfirmasi", style = MaterialTheme.typography.titleSmall)
                Text(
                    "• Proses: ${kyt.confirmProcess}\n• Prediksi: ${kyt.confirmPrediction}\n• Pengendalian: ${kyt.confirmControl}",
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }
    }

    editTarget?.let { kyt ->
        KytFormDialog(
            title = "Edit KYT #${kyt.kytId}: ${kyt.machineName}",
            subtitle = "Perbarui dokumen KYT sebelum ditinjau Manager Maintenance.",
            technicians = uiState.technicians,
            initialKyt = kyt,
            isSubmitting = uiState.isSubmitting,
            submitLabel = "Simpan Perubahan",
            onDismiss = { if (!uiState.isSubmitting) editTarget = null },
            onSubmit = { form ->
                val req = UpdateKytReportRequest(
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
                viewModel.updatePendingKyt(kyt.kytId, req) { editTarget = null }
            }
        )
    }

    deleteTarget?.let { kyt ->
        ConfirmActionDialog(
            title = "Hapus Form KYT",
            message = "Form KYT #${kyt.kytId} untuk '${kyt.machineName}' akan dihapus dan jadwal kembali berstatus Pending. Lanjutkan?",
            confirmLabel = "Hapus KYT",
            isDestructive = true,
            isLoading = uiState.isSubmitting,
            onDismiss = { deleteTarget = null },
            onConfirm = { viewModel.deletePendingKyt(kyt.kytId) { deleteTarget = null } }
        )
    }

    rejectTarget?.let { kyt ->
        RejectReasonDialog(
            title = "Tolak KYT: ${kyt.machineName}",
            subtitle = "Dibuat oleh ${kyt.createdByName}",
            submitLabel = "Tolak KYT",
            isSubmitting = uiState.isSubmitting,
            onDismiss = { if (!uiState.isSubmitting) rejectTarget = null },
            onSubmit = { reason -> viewModel.reject(kyt.kytId, reason) { rejectTarget = null } }
        )
    }
}