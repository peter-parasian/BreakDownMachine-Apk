package com.example.myapplication.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.myapplication.core.common.DateTimeUtils
import com.example.myapplication.core.common.MachineStatuses
import com.example.myapplication.core.ui.components.*
import com.example.myapplication.core.ui.theme.LocalExtendedColors
import com.example.myapplication.data.dto.DamageReportResponse
import com.example.myapplication.data.dto.MachineResponse
import com.example.myapplication.ui.state.RepairSchedulesViewModel
import com.example.myapplication.ui.state.ReportDamageViewModel
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReportDamageScreen(
    viewModel: ReportDamageViewModel,
    snackbarHostState: SnackbarHostState,
    contentPadding: PaddingValues
) {
    val ext = LocalExtendedColors.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    var selectedMachine by remember { mutableStateOf<MachineResponse?>(null) }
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
                    Text("Deskripsi Kerusakan", style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(bottom = 6.dp))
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
                                CircularProgressIndicator(modifier = Modifier.size(15.dp), strokeWidth = 2.dp, color = Color.White)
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
                        Icon(Icons.Default.Warning, contentDescription = null, tint = ext.warningTextEmphasis, modifier = Modifier.size(18.dp))
                        Text("Prosedur Keselamatan", style = MaterialTheme.typography.titleMedium, color = ext.warningTextEmphasis)
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("• Tekan tombol Emergency Stop (ON) pada mesin sebelum melapor.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("• Catat kode error pada panel HMI jika tersedia.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("• Laporan diteruskan ke Manager Production untuk penjadwalan.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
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
        Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(report.machineName, style = MaterialTheme.typography.titleSmall)
                    Text(report.lineName, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                StatusBadge(status = statusLabel, toneOverride = tone)
            }
            Text(report.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RepairSchedulesScreen(
    viewModel: RepairSchedulesViewModel,
    canManage: Boolean,
    snackbarHostState: SnackbarHostState,
    contentPadding: PaddingValues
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
                                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.Top
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(item.machineName, style = MaterialTheme.typography.titleSmall)
                                            Text(item.lineName, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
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
                                    Text(item.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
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
                                                    Icon(Icons.Default.EventAvailable, contentDescription = null, modifier = Modifier.size(15.dp))
                                                    Spacer(modifier = Modifier.width(5.dp))
                                                    Text("Jadwalkan", style = MaterialTheme.typography.bodySmall)
                                                }
                                                OutlinedButton(
                                                    onClick = { rejectTarget = item },
                                                    shape = RoundedCornerShape(8.dp),
                                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error),
                                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                                                ) {
                                                    Icon(Icons.Default.Close, contentDescription = null, modifier = Modifier.size(15.dp))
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
                                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.Top
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(sched.machineName, style = MaterialTheme.typography.titleSmall)
                                            Text(sched.lineName, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                        StatusBadge(status = statusText, toneOverride = tone)
                                    }
                                    Text("Rencana: ${sched.description}", style = MaterialTheme.typography.bodySmall)
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text("Dibuat: ${sched.createdByName}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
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
            OutlinedButton(onClick = onDismiss, enabled = !isSubmitting, shape = RoundedCornerShape(8.dp)) { Text("Batal") }
            Button(
                onClick = { onSubmit(schedDate, schedTime, schedDesc) },
                enabled = !isSubmitting,
                shape = RoundedCornerShape(8.dp)
            ) {
                if (isSubmitting) {
                    CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp, color = Color.White)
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
                    Text("${schedTime.format(DateTimeFormatter.ofPattern("HH:mm"))} WIB", style = MaterialTheme.typography.bodySmall)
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

@Composable
fun DateRangeFilterRow(
    dateFrom: LocalDate,
    dateTo: LocalDate,
    onRangeChange: (LocalDate, LocalDate) -> Unit
) {
    var pickingFrom by remember { mutableStateOf(false) }
    var pickingTo by remember { mutableStateOf(false) }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        OutlinedButton(
            onClick = { pickingFrom = true },
            shape = RoundedCornerShape(8.dp),
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
            modifier = Modifier.weight(1f)
        ) {
            Icon(Icons.Default.DateRange, contentDescription = null, modifier = Modifier.size(14.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Dari: ${DateTimeUtils.formatApiDate(dateFrom)}", style = MaterialTheme.typography.bodySmall)
        }
        OutlinedButton(
            onClick = { pickingTo = true },
            shape = RoundedCornerShape(8.dp),
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
            modifier = Modifier.weight(1f)
        ) {
            Icon(Icons.Default.DateRange, contentDescription = null, modifier = Modifier.size(14.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Sampai: ${DateTimeUtils.formatApiDate(dateTo)}", style = MaterialTheme.typography.bodySmall)
        }
    }

    if (pickingFrom) {
        AppDatePickerDialog(
            initialDate = dateFrom,
            onDismiss = { pickingFrom = false },
            onDateSelected = { onRangeChange(it, dateTo) }
        )
    }
    if (pickingTo) {
        AppDatePickerDialog(
            initialDate = dateTo,
            onDismiss = { pickingTo = false },
            onDateSelected = { onRangeChange(dateFrom, it) }
        )
    }
}

@Composable
fun RejectReasonDialog(
    title: String,
    subtitle: String,
    submitLabel: String,
    isSubmitting: Boolean = false,
    onDismiss: () -> Unit,
    onSubmit: (String) -> Unit
) {
    var reason by remember { mutableStateOf("") }
    var localError by remember { mutableStateOf<String?>(null) }

    AppDialog(
        title = title,
        onDismiss = onDismiss,
        footer = {
            OutlinedButton(onClick = onDismiss, enabled = !isSubmitting, shape = RoundedCornerShape(8.dp)) { Text("Batal") }
            Button(
                onClick = {
                    val trimmed = reason.trim()
                    if (trimmed.length !in 3..500) {
                        localError = "Alasan penolakan harus antara 3 sampai 500 karakter."
                    } else {
                        localError = null
                        onSubmit(trimmed)
                    }
                },
                enabled = !isSubmitting,
                shape = RoundedCornerShape(8.dp),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
            ) {
                if (isSubmitting) {
                    CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp, color = Color.White)
                    Spacer(modifier = Modifier.width(6.dp))
                }
                Text(submitLabel)
            }
        }
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (!localError.isNullOrBlank()) {
                ErrorBanner(message = localError!!)
            }
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text("Alasan Penolakan", style = MaterialTheme.typography.labelMedium)
            OutlinedTextField(
                value = reason,
                onValueChange = { reason = it; localError = null },
                enabled = !isSubmitting,
                minLines = 3,
                placeholder = { Text("Alasan penolakan (3–500 karakter)...") },
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}