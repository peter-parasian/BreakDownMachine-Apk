package com.example.myapplication.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import com.example.myapplication.core.common.DangerousModeOptions
import com.example.myapplication.core.common.DateTimeUtils
import com.example.myapplication.core.common.MachineStatuses
import com.example.myapplication.core.ui.components.*
import com.example.myapplication.core.ui.theme.LocalExtendedColors
import com.example.myapplication.data.dto.CreateKytReportRequest
import com.example.myapplication.data.dto.KytReportResponse
import com.example.myapplication.data.dto.RepairLogResponse
import com.example.myapplication.data.dto.RepairScheduleResponse
import com.example.myapplication.data.dto.TechnicianResponse
import com.example.myapplication.data.dto.UpdateKytReportRequest
import com.example.myapplication.ui.state.CompletedRepairsViewModel
import com.example.myapplication.ui.state.KytReviewsViewModel
import com.example.myapplication.ui.state.PendingApprovalsViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PendingApprovalsScreen(
    viewModel: PendingApprovalsViewModel,
    canApproveOrReject: Boolean,
    snackbarHostState: SnackbarHostState,
    contentPadding: PaddingValues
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
                        val isActionable = (item.approvalStatus == null && item.machineStatus == MachineStatuses.PENDING) ||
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

private data class KytFormData(
    val technicianIds: List<Int>,
    val dangerousMode: Int,
    val analysis: String,
    val description: String,
    val action: String,
    val prepareProcess: String,
    val preparePrediction: String,
    val prepareControl: String,
    val mainProcess: String,
    val mainPrediction: String,
    val mainControl: String,
    val confirmProcess: String,
    val confirmPrediction: String,
    val confirmControl: String
)

@Composable
private fun KytFormDialog(
    title: String,
    subtitle: String,
    technicians: List<TechnicianResponse>,
    initialKyt: KytReportResponse?,
    isSubmitting: Boolean,
    submitLabel: String,
    onDismiss: () -> Unit,
    onSubmit: (KytFormData) -> Unit
) {
    val ext = LocalExtendedColors.current
    var selectedTechIds by remember(initialKyt?.kytId) {
        mutableStateOf<List<Int>>(initialKyt?.technicians?.map { it.id }.orEmpty())
    }
    var techPickName by remember { mutableStateOf("") }
    var analysis by remember(initialKyt?.kytId) { mutableStateOf(initialKyt?.analysis.orEmpty()) }
    var description by remember(initialKyt?.kytId) { mutableStateOf(initialKyt?.description.orEmpty()) }
    var action by remember(initialKyt?.kytId) { mutableStateOf(initialKyt?.action.orEmpty()) }
    var selectedDangers by remember(initialKyt?.kytId) {
        mutableStateOf<Set<Int>>(
            if (initialKyt == null) emptySet()
            else DangerousModeOptions.options
                .map { it.first }
                .filter { (initialKyt.dangerousMode and it) != 0 }
                .toSet()
        )
    }
    var prepP by remember(initialKyt?.kytId) { mutableStateOf(initialKyt?.prepareProcess.orEmpty()) }
    var prepPred by remember(initialKyt?.kytId) { mutableStateOf(initialKyt?.preparePrediction.orEmpty()) }
    var prepCtrl by remember(initialKyt?.kytId) { mutableStateOf(initialKyt?.prepareControl.orEmpty()) }
    var mainP by remember(initialKyt?.kytId) { mutableStateOf(initialKyt?.mainProcess.orEmpty()) }
    var mainPred by remember(initialKyt?.kytId) { mutableStateOf(initialKyt?.mainPrediction.orEmpty()) }
    var mainCtrl by remember(initialKyt?.kytId) { mutableStateOf(initialKyt?.mainControl.orEmpty()) }
    var confP by remember(initialKyt?.kytId) { mutableStateOf(initialKyt?.confirmProcess.orEmpty()) }
    var confPred by remember(initialKyt?.kytId) { mutableStateOf(initialKyt?.confirmPrediction.orEmpty()) }
    var confCtrl by remember(initialKyt?.kytId) { mutableStateOf(initialKyt?.confirmControl.orEmpty()) }

    val techMap = remember(technicians) { technicians.associateBy { it.name } }
    val techById = remember(technicians) { technicians.associateBy { it.id } }

    AppDialog(
        title = title,
        onDismiss = onDismiss,
        footer = {
            OutlinedButton(
                onClick = onDismiss,
                enabled = !isSubmitting,
                shape = RoundedCornerShape(8.dp)
            ) { Text("Batal") }
            Button(
                onClick = {
                    val mask = selectedDangers.fold(0) { acc, flag -> acc or flag }
                    onSubmit(
                        KytFormData(
                            technicianIds = selectedTechIds,
                            dangerousMode = mask,
                            analysis = analysis,
                            description = description,
                            action = action,
                            prepareProcess = prepP,
                            preparePrediction = prepPred,
                            prepareControl = prepCtrl,
                            mainProcess = mainP,
                            mainPrediction = mainPred,
                            mainControl = mainCtrl,
                            confirmProcess = confP,
                            confirmPrediction = confPred,
                            confirmControl = confCtrl
                        )
                    )
                },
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
                Text(submitLabel)
            }
        }
    ) {
        Column(
            modifier = Modifier.verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            HorizontalDivider(color = ext.borderColor)
            Text("Teknisi Pelaksana (min. 1)", style = MaterialTheme.typography.titleSmall)
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.Bottom
            ) {
                AppDropdownField(
                    selectedValue = techPickName,
                    options = technicians.map { it.name },
                    onSelect = { techPickName = it },
                    placeholder = if (technicians.isEmpty()) "Tidak ada teknisi" else "Pilih teknisi...",
                    enabled = technicians.isNotEmpty() && !isSubmitting,
                    modifier = Modifier.weight(1f)
                )
                OutlinedButton(
                    onClick = {
                        val picked = techMap[techPickName]
                        if (picked != null && picked.id !in selectedTechIds) {
                            selectedTechIds = selectedTechIds + picked.id
                            techPickName = ""
                        }
                    },
                    enabled = techPickName.isNotBlank() && !isSubmitting,
                    shape = RoundedCornerShape(8.dp)
                ) { Text("Tambah") }
            }
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                selectedTechIds.forEach { id ->
                    val label = techById[id]?.name
                        ?: initialKyt?.technicians?.firstOrNull { it.id == id }?.name
                        ?: "Teknisi #$id"
                    RemovableTag(
                        text = label,
                        onRemove = { selectedTechIds = selectedTechIds.filterNot { it == id } }
                    )
                }
            }

            HorizontalDivider(color = ext.borderColor)
            Text("Analisis Masalah *", style = MaterialTheme.typography.labelMedium)
            OutlinedTextField(
                value = analysis,
                onValueChange = { analysis = it },
                minLines = 2,
                modifier = Modifier.fillMaxWidth()
            )
            Text("Tindakan Perbaikan *", style = MaterialTheme.typography.labelMedium)
            OutlinedTextField(
                value = action,
                onValueChange = { action = it },
                minLines = 2,
                modifier = Modifier.fillMaxWidth()
            )
            Text("Catatan Tambahan (Opsional)", style = MaterialTheme.typography.labelMedium)
            OutlinedTextField(
                value = description,
                onValueChange = { description = it },
                minLines = 2,
                modifier = Modifier.fillMaxWidth()
            )

            HorizontalDivider(color = ext.borderColor)
            Text("Potensi Bahaya", style = MaterialTheme.typography.titleSmall)
            DangerousModeOptions.options.forEach { (value, label) ->
                CheckChip(
                    label = label,
                    checked = value in selectedDangers,
                    onToggle = {
                        selectedDangers =
                            if (value in selectedDangers) selectedDangers - value else selectedDangers + value
                    }
                )
            }

            HorizontalDivider(color = ext.borderColor)
            KytStageFields(
                "1. Persiapan *",
                prepP,
                { prepP = it },
                prepPred,
                { prepPred = it },
                prepCtrl,
                { prepCtrl = it }
            )
            KytStageFields(
                "2. Pelaksanaan *",
                mainP,
                { mainP = it },
                mainPred,
                { mainPred = it },
                mainCtrl,
                { mainCtrl = it }
            )
            KytStageFields(
                "3. Konfirmasi *",
                confP,
                { confP = it },
                confPred,
                { confPred = it },
                confCtrl,
                { confCtrl = it }
            )
        }
    }
}

@Composable
private fun KytStageFields(
    stageTitle: String,
    process: String, onProcess: (String) -> Unit,
    prediction: String, onPrediction: (String) -> Unit,
    control: String, onControl: (String) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(stageTitle, style = MaterialTheme.typography.titleSmall)
        OutlinedTextField(
            value = process,
            onValueChange = onProcess,
            label = { Text("Proses") },
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = prediction,
            onValueChange = onPrediction,
            label = { Text("Prediksi Bahaya") },
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = control,
            onValueChange = onControl,
            label = { Text("Tindakan Pengendalian") },
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun KytReviewsScreen(
    viewModel: KytReviewsViewModel,
    canReview: Boolean,
    canEditPending: Boolean,
    snackbarHostState: SnackbarHostState,
    contentPadding: PaddingValues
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CompletedRepairsScreen(
    viewModel: CompletedRepairsViewModel,
    canComplete: Boolean,
    snackbarHostState: SnackbarHostState,
    contentPadding: PaddingValues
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