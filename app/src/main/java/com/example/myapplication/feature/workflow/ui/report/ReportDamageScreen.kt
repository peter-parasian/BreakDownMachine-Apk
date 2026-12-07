package com.example.myapplication.feature.workflow.ui.report

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.myapplication.core.common.DateTimeUtils
import com.example.myapplication.core.ui.components.*
import com.example.myapplication.core.ui.theme.LocalExtendedColors
import com.example.myapplication.feature.workflow.data.DamageReportResponse
import com.example.myapplication.feature.workflow.data.WorkflowMachineResponse

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReportDamageScreen(
    snackbarHostState: SnackbarHostState,
    contentPadding: PaddingValues,
    viewModel: ReportDamageViewModel = hiltViewModel()
) {
    val ext = LocalExtendedColors.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    var selectedMachine by remember { mutableStateOf<WorkflowMachineResponse?>(null) }
    var description by remember { mutableStateOf("") }

    LaunchedEffect(Unit) {
        viewModel.onScreenVisible()
    }

    LaunchedEffect(uiState.successMessage) {
        uiState.successMessage?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearMessages()
        }
    }

    val machineLabels = remember(uiState.operationalMachines) {
        uiState.operationalMachines.map { m ->
            val lines = m.assignments.joinToString(", ") { it.lineName }
            if (lines.isNotBlank()) "${m.name} ($lines)" else m.name
        }
    }

    PullToRefreshBox(
        isRefreshing = uiState.isLoadingMachines && uiState.isLoadingReports,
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
            item {
                PageHeader(title = "Lapor Kerusakan")
            }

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
                SectionCard(title = "Formulir Pelaporan") {
                    val selectedLabel = selectedMachine?.let { m ->
                        val lines = m.assignments.joinToString(", ") { it.lineName }
                        if (lines.isNotBlank()) "${m.name} ($lines)" else m.name
                    }.orEmpty()

                    AppDropdownField(
                        label = "Mesin (Operasional)",
                        selectedValue = selectedLabel,
                        options = machineLabels,
                        onSelect = { label ->
                            val idx = machineLabels.indexOf(label)
                            if (idx >= 0) selectedMachine = uiState.operationalMachines[idx]
                        },
                        placeholder = when {
                            uiState.isLoadingMachines -> "Memuat mesin operasional..."
                            uiState.operationalMachines.isEmpty() -> "Tidak ada mesin berstatus Operasional"
                            else -> "Pilih mesin"
                        },
                        enabled = !uiState.isSubmitting && uiState.operationalMachines.isNotEmpty()
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        "Deskripsi Kerusakan",
                        style = MaterialTheme.typography.labelMedium,
                        modifier = Modifier.padding(bottom = 6.dp)
                    )
                    OutlinedTextField(
                        value = description,
                        onValueChange = { description = it },
                        enabled = !uiState.isSubmitting,
                        minLines = 3,
                        placeholder = { Text("Jelaskan detail kerusakan yang terjadi (5–1000 karakter)...") },
                        shape = RoundedCornerShape(8.dp),
                        colors = OutlinedTextFieldDefaults.colors(unfocusedBorderColor = ext.borderColor),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                        Button(
                            onClick = {
                                viewModel.submitReport(selectedMachine?.id, description) {
                                    selectedMachine = null
                                    description = ""
                                }
                            },
                            enabled = !uiState.isSubmitting,
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            if (uiState.isSubmitting) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(15.dp),
                                    strokeWidth = 2.dp,
                                    color = Color.White
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                            }
                            Text("Kirim Laporan")
                        }
                    }
                }
            }

            item {
                SectionCard {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            Icons.Default.Warning,
                            contentDescription = null,
                            tint = ext.warningTextEmphasis,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            "Prosedur Keselamatan",
                            style = MaterialTheme.typography.titleMedium,
                            color = ext.warningTextEmphasis
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            "• Tekan tombol Emergency Stop (ON) pada mesin sebelum melapor.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            "• Catat kode error pada panel HMI jika tersedia.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            "• Laporan diteruskan ke Manager Production untuk penjadwalan.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            item {
                SectionCard(
                    title = "Riwayat Laporan Lini",
                    contentPadding = PaddingValues(12.dp)
                ) {
                    AppSearchField(
                        value = uiState.searchQuery,
                        onValueChange = viewModel::onSearchChange,
                        placeholder = "Cari mesin atau deskripsi..."
                    )
                }
            }

            when {
                uiState.isLoadingReports && uiState.recentReports.isEmpty() -> {
                    item { SectionCard { LoadingStateBox("Memuat riwayat laporan...") } }
                }
                uiState.recentReports.isEmpty() -> {
                    item {
                        SectionCard {
                            EmptyStateBox(
                                icon = Icons.Default.Description,
                                title = "Belum ada laporan",
                                subtitle = "Laporan kerusakan pada lini Anda dalam 30 hari terakhir akan muncul di sini."
                            )
                        }
                    }
                }
                else -> {
                    items(uiState.recentReports, key = { it.reportId }) { report ->
                        DamageReportCard(report = report)
                    }
                    if (uiState.hasMore) {
                        item {
                            SectionCard(contentPadding = PaddingValues(0.dp)) {
                                LoadMoreFooter(
                                    hasMore = uiState.hasMore,
                                    isLoadingMore = uiState.isLoadingMore,
                                    itemCount = uiState.recentReports.size,
                                    itemLabel = "laporan",
                                    onLoadMore = { viewModel.loadReports(reset = false) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DamageReportCard(report: DamageReportResponse) {
    val ext = LocalExtendedColors.current
    val (statusLabel, tone) = when (report.status) {
        false -> "Ditolak" to Tone.Danger
        true -> (report.machineStatus ?: "Dijadwalkan") to Tone.Success
        null -> "Menunggu Tinjauan" to Tone.Warning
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
                    Text(report.machineName, style = MaterialTheme.typography.titleSmall)
                    Text(
                        report.lineName,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                StatusBadge(status = statusLabel, toneOverride = tone)
            }
            Text(
                report.description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Pelapor: ${report.reportedByName}", style = MaterialTheme.typography.bodySmall)
                Text(
                    text = DateTimeUtils.formatDateTimeWib(report.reportedAt),
                    style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}