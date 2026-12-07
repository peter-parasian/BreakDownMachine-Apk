package com.example.myapplication.feature.workflow.ui.schedule

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.CheckCircleOutline
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EventAvailable
import androidx.compose.material.icons.filled.EventNote
import androidx.compose.material.icons.filled.Schedule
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
import com.example.myapplication.core.common.MachineStatuses
import com.example.myapplication.core.ui.components.*
import com.example.myapplication.core.ui.theme.LocalExtendedColors
import com.example.myapplication.feature.workflow.data.DamageReportResponse
import com.example.myapplication.feature.workflow.ui.DateRangeFilterRow
import com.example.myapplication.feature.workflow.ui.RejectReasonDialog
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RepairSchedulesScreen(
    canManage: Boolean,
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

    PullToRefreshBox(
        isRefreshing = uiState.isLoading && (uiState.reports.isNotEmpty() || uiState.schedules.isNotEmpty()),
        onRefresh = { viewModel.loadActiveTab(reset = true) },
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
                PageHeader(title = "Mesin Rusak & Penjadwalan")
            }

            item {
                AppSegmentedControl(
                    options = listOf("Menunggu Penjadwalan", "Riwayat Jadwal"),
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
                            placeholder = "Cari mesin atau deskripsi..."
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
                        onRetry = { viewModel.loadActiveTab(reset = true) },
                        onDismiss = viewModel::clearMessages
                    )
                }
            }

            if (uiState.activeTab == 0) {
                when {
                    uiState.isLoading && uiState.reports.isEmpty() -> {
                        item { SectionCard { LoadingStateBox("Memuat laporan kerusakan...") } }
                    }
                    uiState.reports.isEmpty() -> {
                        item {
                            SectionCard {
                                EmptyStateBox(
                                    icon = Icons.Default.CheckCircleOutline,
                                    title = "Tidak ada mesin rusak menunggu jadwal",
                                    subtitle = if (uiState.reportsHasMore) {
                                        "Tidak ada laporan aktif di batch terbaru. Muat data lebih lama untuk mencari."
                                    } else {
                                        "Semua laporan kerusakan aktif sudah dijadwalkan."
                                    }
                                )
                            }
                        }
                        if (uiState.reportsHasMore) {
                            item {
                                SectionCard(contentPadding = PaddingValues(0.dp)) {
                                    LoadMoreFooter(
                                        hasMore = true,
                                        isLoadingMore = uiState.isLoadingMore,
                                        itemCount = uiState.reports.size,
                                        itemLabel = "laporan",
                                        onLoadMore = { viewModel.loadActiveTab(reset = false) }
                                    )
                                }
                            }
                        }
                    }
                    else -> {
                        items(uiState.reports, key = { it.reportId }) { item ->
                            val isRescheduled = item.status == true && item.machineStatus == MachineStatuses.RUSAK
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
                                                item.lineName,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Column(horizontalAlignment = Alignment.End) {
                                            Text(
                                                DateTimeUtils.formatDateWib(item.reportedAt),
                                                style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                                                fontWeight = FontWeight.Medium
                                            )
                                            Text(
                                                "${DateTimeUtils.formatTimeWib(item.reportedAt)} WIB",
                                                style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                    if (isRescheduled) {
                                        StatusBadge("Jadwal ditolak · jadwalkan ulang", Tone.Warning)
                                    }
                                    Text(
                                        item.description,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text("Pelapor: ${item.reportedByName}", style = MaterialTheme.typography.bodySmall)
                                        if (canManage) {
                                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                Button(
                                                    onClick = { scheduleTarget = item },
                                                    shape = RoundedCornerShape(8.dp),
                                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                                                ) {
                                                    Icon(
                                                        Icons.Default.EventAvailable,
                                                        contentDescription = null,
                                                        modifier = Modifier.size(15.dp)
                                                    )
                                                    Spacer(modifier = Modifier.width(5.dp))
                                                    Text("Jadwalkan", style = MaterialTheme.typography.bodySmall)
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
                        if (uiState.reportsHasMore) {
                            item {
                                SectionCard(contentPadding = PaddingValues(0.dp)) {
                                    LoadMoreFooter(
                                        hasMore = uiState.reportsHasMore,
                                        isLoadingMore = uiState.isLoadingMore,
                                        itemCount = uiState.reports.size,
                                        itemLabel = "laporan",
                                        onLoadMore = { viewModel.loadActiveTab(reset = false) }
                                    )
                                }
                            }
                        }
                    }
                }
            } else {
                when {
                    uiState.isLoading && uiState.schedules.isEmpty() -> {
                        item { SectionCard { LoadingStateBox("Memuat riwayat jadwal...") } }
                    }
                    uiState.schedules.isEmpty() -> {
                        item {
                            SectionCard {
                                EmptyStateBox(
                                    icon = Icons.Default.EventNote,
                                    title = "Belum ada jadwal perbaikan",
                                    subtitle = "Jadwal perbaikan yang dibuat akan muncul di sini."
                                )
                            }
                        }
                    }
                    else -> {
                        items(uiState.schedules, key = { it.scheduleId }) { sched ->
                            val (statusText, tone) = when (sched.approvalStatus) {
                                false -> "Ditolak Maintenance" to Tone.Danger
                                true -> (sched.machineStatus ?: "Disetujui") to Tone.Success
                                null -> "Menunggu Maintenance" to Tone.Warning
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
                                            Text(sched.machineName, style = MaterialTheme.typography.titleSmall)
                                            Text(
                                                sched.lineName,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        StatusBadge(status = statusText, toneOverride = tone)
                                    }
                                    Text("Rencana: ${sched.description}", style = MaterialTheme.typography.bodySmall)
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            "Dibuat: ${sched.createdByName}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            text = "Jadwal: ${DateTimeUtils.formatDateTimeWib(sched.scheduleDate)}",
                                            style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                        if (uiState.schedulesHasMore) {
                            item {
                                SectionCard(contentPadding = PaddingValues(0.dp)) {
                                    LoadMoreFooter(
                                        hasMore = uiState.schedulesHasMore,
                                        isLoadingMore = uiState.isLoadingMore,
                                        itemCount = uiState.schedules.size,
                                        itemLabel = "jadwal",
                                        onLoadMore = { viewModel.loadActiveTab(reset = false) }
                                    )
                                }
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
            isSubmitting = uiState.isSubmitting,
            onDismiss = { if (!uiState.isSubmitting) scheduleTarget = null },
            onSubmit = { date, time, desc ->
                viewModel.createSchedule(report.reportId, date, time, desc) {
                    scheduleTarget = null
                }
            }
        )
    }

    rejectTarget?.let { report ->
        RejectReasonDialog(
            title = "Tolak Laporan: ${report.machineName}",
            subtitle = "Dilaporkan oleh ${report.reportedByName}",
            submitLabel = "Tolak Laporan",
            isSubmitting = uiState.isSubmitting,
            onDismiss = { if (!uiState.isSubmitting) rejectTarget = null },
            onSubmit = { reason ->
                viewModel.rejectDamageReport(report.reportId, reason) {
                    rejectTarget = null
                }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ScheduleRepairDialog(
    machineName: String,
    isSubmitting: Boolean,
    onDismiss: () -> Unit,
    onSubmit: (LocalDate, LocalTime, String) -> Unit
) {
    var schedDate by remember { mutableStateOf(DateTimeUtils.todayWib()) }
    var schedTime by remember { mutableStateOf(LocalTime.of(9, 0)) }
    var schedDesc by remember { mutableStateOf("") }
    var pickingDate by remember { mutableStateOf(false) }
    var pickingTime by remember { mutableStateOf(false) }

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
                onClick = { onSubmit(schedDate, schedTime, schedDesc) },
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
                Text("Simpan Jadwal")
            }
        }
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Tanggal & Jam Perbaikan (WIB)", style = MaterialTheme.typography.labelMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = { pickingDate = true },
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.CalendarToday, contentDescription = null, modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(DateTimeUtils.formatApiDate(schedDate), style = MaterialTheme.typography.bodySmall)
                }
                OutlinedButton(
                    onClick = { pickingTime = true },
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.Schedule, contentDescription = null, modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        "${schedTime.format(DateTimeFormatter.ofPattern("HH:mm"))} WIB",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
            Text("Deskripsi Perbaikan", style = MaterialTheme.typography.labelMedium)
            OutlinedTextField(
                value = schedDesc,
                onValueChange = { schedDesc = it },
                enabled = !isSubmitting,
                minLines = 3,
                placeholder = { Text("Detail rencana perbaikan (5–1000 karakter)...") },
                modifier = Modifier.fillMaxWidth()
            )
        }
    }

    if (pickingDate) {
        AppDatePickerDialog(
            initialDate = schedDate,
            onDismiss = { pickingDate = false },
            onDateSelected = { schedDate = it }
        )
    }

    if (pickingTime) {
        val timeState = rememberTimePickerState(
            initialHour = schedTime.hour,
            initialMinute = schedTime.minute,
            is24Hour = true
        )
        AlertDialog(
            onDismissRequest = { pickingTime = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        schedTime = LocalTime.of(timeState.hour, timeState.minute)
                        pickingTime = false
                    }
                ) { Text("Pilih") }
            },
            dismissButton = {
                TextButton(onClick = { pickingTime = false }) { Text("Batal") }
            },
            text = { TimePicker(state = timeState) }
        )
    }
}