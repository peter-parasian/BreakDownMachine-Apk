package com.example.myapplication.feature.workflow.ui.schedule

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.CheckCircleOutline
import androidx.compose.material.icons.filled.EventAvailable
import androidx.compose.material3.*
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.myapplication.core.common.DateTimeUtils
import com.example.myapplication.core.ui.components.*
import com.example.myapplication.core.ui.theme.LocalExtendedColors
import com.example.myapplication.feature.workflow.data.DamageReportResponse
import com.example.myapplication.feature.workflow.ui.CardActionButtonsRow
import com.example.myapplication.feature.workflow.ui.RejectReasonDialog
import java.time.LocalDate

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RepairSchedulesScreen(
    snackbarHostState: SnackbarHostState,
    contentPadding: PaddingValues,
    viewModel: RepairSchedulesViewModel = hiltViewModel()
) {
    val ext = LocalExtendedColors.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    var scheduleTarget by remember { mutableStateOf<DamageReportResponse?>(null) }
    var rejectTarget by remember { mutableStateOf<DamageReportResponse?>(null) }

    LaunchedEffect(Unit) {
        viewModel.onScreenVisible()
    }

    LaunchedEffect(uiState.successMessage) {
        uiState.successMessage?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearMessages()
        }
    }

    val filteredReports = remember(uiState.pendingReports, uiState.searchQuery) {
        val q = uiState.searchQuery.trim()
        if (q.isEmpty()) uiState.pendingReports
        else uiState.pendingReports.filter {
            "${it.machineName} ${it.lineName} ${it.reportedByName} ${it.description}"
                .contains(q, ignoreCase = true)
        }
    }

    PullToRefreshBox(
        isRefreshing = uiState.isLoading && uiState.pendingReports.isNotEmpty(),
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
            item { PageHeader(title = "Mesin Rusak") }

            item {
                SectionCard(title = "Menunggu Penjadwalan", contentPadding = PaddingValues(12.dp)) {
                    AppSearchField(
                        value = uiState.searchQuery,
                        onValueChange = viewModel::onSearchChange,
                        placeholder = "Cari mesin...",
                        showMinLengthHint = false
                    )
                }
            }

            if (!uiState.errorMessage.isNullOrBlank() &&
                scheduleTarget == null &&
                rejectTarget == null
            ) {
                item {
                    ErrorBanner(
                        message = uiState.errorMessage!!,
                        onRetry = { viewModel.load() },
                        onDismiss = viewModel::clearMessages
                    )
                }
            }

            when {
                uiState.isLoading && uiState.pendingReports.isEmpty() -> {
                    item { SectionCard { LoadingStateBox("Memuat data...") } }
                }
                filteredReports.isEmpty() -> {
                    item {
                        SectionCard {
                            EmptyStateBox(
                                icon = Icons.Default.CheckCircleOutline,
                                title = "Tidak ada laporan yang menunggu penjadwalan."
                            )
                        }
                    }
                }
                else -> {
                    items(filteredReports, key = { it.reportId }) { item ->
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
                                        Text(item.machineName, style = MaterialTheme.typography.titleSmall)
                                        Text(
                                            item.lineName,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text(
                                            DateTimeUtils.formatDateWib(item.reportedAt),
                                            style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                                            fontWeight = FontWeight.Medium
                                        )
                                        Text(
                                            DateTimeUtils.formatTimeWib(item.reportedAt),
                                            style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }

                                if (item.status == true) {
                                    StatusBadge("Jadwal ditolak · jadwalkan ulang", Tone.Warning)
                                }

                                Text(
                                    item.description,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )

                                Text(
                                    "Pelapor: ${item.reportedByName}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )

                                CardActionButtonsRow(
                                    primaryLabel = "Jadwalkan",
                                    primaryIcon = Icons.Default.EventAvailable,
                                    onPrimaryClick = {
                                        viewModel.clearMessages()
                                        scheduleTarget = item
                                    },
                                    rejectLabel = "Tolak",
                                    onRejectClick = {
                                        viewModel.clearMessages()
                                        rejectTarget = item
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    scheduleTarget?.let { report ->
        ScheduleRepairDialog(
            machineName = report.machineName,
            errorMessage = uiState.errorMessage,
            onClearError = viewModel::clearMessages,
            isSubmitting = uiState.isSubmitting,
            onDismiss = {
                if (!uiState.isSubmitting) {
                    viewModel.clearMessages()
                    scheduleTarget = null
                }
            },
            onSubmit = { date, desc ->
                viewModel.createSchedule(report.reportId, date, desc) {
                    scheduleTarget = null
                }
            }
        )
    }

    rejectTarget?.let { report ->
        RejectReasonDialog(
            title = "Tolak Laporan: ${report.machineName}",
            subtitle = "Dilaporkan oleh ${report.reportedByName}",
            placeholder = "Alasan laporan ditolak (minimal 3 karakter)...",
            submitLabel = "Tolak Laporan",
            errorMessage = uiState.errorMessage,
            onClearError = viewModel::clearMessages,
            isSubmitting = uiState.isSubmitting,
            onDismiss = {
                if (!uiState.isSubmitting) {
                    viewModel.clearMessages()
                    rejectTarget = null
                }
            },
            onSubmit = { reason ->
                viewModel.rejectDamageReport(report.reportId, reason) {
                    rejectTarget = null
                }
            }
        )
    }
}

@Composable
private fun ScheduleRepairDialog(
    machineName: String,
    errorMessage: String?,
    onClearError: () -> Unit,
    isSubmitting: Boolean,
    onDismiss: () -> Unit,
    onSubmit: (LocalDate, String) -> Unit
) {
    var schedDate by remember { mutableStateOf(DateTimeUtils.todayWib()) }
    var schedDesc by remember { mutableStateOf("") }
    var pickingDate by remember { mutableStateOf(false) }

    AppDialog(
        title = "Jadwalkan Perbaikan: $machineName",
        onDismiss = onDismiss,
        footer = {
            OutlinedButton(
                onClick = onDismiss,
                enabled = !isSubmitting,
                shape = RoundedCornerShape(8.dp)
            ) { Text("Batal") }
            Button(
                onClick = { onSubmit(schedDate, schedDesc) },
                enabled = !isSubmitting,
                shape = RoundedCornerShape(8.dp)
            ) {
                if (isSubmitting) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(14.dp),
                        strokeWidth = 2.dp,
                        color = Color.White
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                }
                Text(if (isSubmitting) "Menyimpan..." else "Simpan Jadwal")
            }
        }
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if (!errorMessage.isNullOrBlank()) {
                ErrorBanner(
                    message = errorMessage,
                    onDismiss = onClearError
                )
            }
            Text("Tanggal Perbaikan", style = MaterialTheme.typography.labelMedium)
            OutlinedButton(
                onClick = { pickingDate = true },
                enabled = !isSubmitting,
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Default.CalendarToday, contentDescription = null, modifier = Modifier.size(15.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(DateTimeUtils.formatApiDate(schedDate), style = MaterialTheme.typography.bodyMedium)
            }
            Text("Deskripsi Perbaikan", style = MaterialTheme.typography.labelMedium)
            OutlinedTextField(
                value = schedDesc,
                onValueChange = {
                    schedDesc = it
                    if (!errorMessage.isNullOrBlank()) onClearError()
                },
                enabled = !isSubmitting,
                minLines = 4,
                placeholder = { Text("Detail perbaikan yang akan dilakukan (minimal 5 karakter)...") },
                modifier = Modifier.fillMaxWidth()
            )
        }
    }

    if (pickingDate) {
        AppDatePickerDialog(
            initialDate = schedDate,
            onDismiss = { pickingDate = false },
            onDateSelected = {
                schedDate = it
                if (!errorMessage.isNullOrBlank()) onClearError()
            }
        )
    }
}