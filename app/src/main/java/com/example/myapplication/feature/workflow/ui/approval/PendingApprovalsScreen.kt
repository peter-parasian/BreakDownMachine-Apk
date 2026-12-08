package com.example.myapplication.feature.workflow.ui.approval

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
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
import com.example.myapplication.core.ui.components.*
import com.example.myapplication.core.ui.theme.LocalExtendedColors
import com.example.myapplication.feature.workflow.data.CreateKytReportRequest
import com.example.myapplication.feature.workflow.ui.CardActionButtonsRow
import com.example.myapplication.feature.workflow.ui.KytFormDialog
import com.example.myapplication.feature.workflow.ui.RejectReasonDialog

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PendingApprovalsScreen(
    currentUserName: String,
    snackbarHostState: SnackbarHostState,
    contentPadding: PaddingValues,
    viewModel: PendingApprovalsViewModel = hiltViewModel()
) {
    val ext = LocalExtendedColors.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    var kytModalTarget by remember { mutableStateOf<ScheduleViewItem?>(null) }
    var rejectTarget by remember { mutableStateOf<ScheduleViewItem?>(null) }

    LaunchedEffect(Unit) {
        viewModel.onScreenVisible()
    }

    LaunchedEffect(uiState.successMessage) {
        uiState.successMessage?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearMessages()
        }
    }

    val filteredSchedules = remember(uiState.schedules, uiState.searchQuery) {
        val q = uiState.searchQuery.trim()
        if (q.isEmpty()) uiState.schedules
        else uiState.schedules.filter { item ->
            val s = item.schedule
            "${s.machineName} ${s.lineName} ${item.reporterName} ${s.description}"
                .contains(q, ignoreCase = true)
        }
    }

    PullToRefreshBox(
        isRefreshing = uiState.isLoading && uiState.schedules.isNotEmpty(),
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
            item { PageHeader(title = "Jadwal Perbaikan") }

            item {
                SectionCard(title = "Menunggu Persetujuan", contentPadding = PaddingValues(12.dp)) {
                    AppSearchField(
                        value = uiState.searchQuery,
                        onValueChange = viewModel::onSearchChange,
                        placeholder = "Cari mesin atau pelapor...",
                        showMinLengthHint = false
                    )
                }
            }

            if (!uiState.errorMessage.isNullOrBlank() &&
                kytModalTarget == null &&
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
                uiState.isLoading && uiState.schedules.isEmpty() -> {
                    item { SectionCard { LoadingStateBox("Memuat data...") } }
                }
                filteredSchedules.isEmpty() -> {
                    item {
                        SectionCard {
                            EmptyStateBox(
                                icon = Icons.Default.EventAvailable,
                                title = "Tidak ada jadwal yang menunggu persetujuan."
                            )
                        }
                    }
                }
                else -> {
                    items(filteredSchedules, key = { it.schedule.scheduleId }) { item ->
                        val s = item.schedule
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
                                        Text(s.machineName, style = MaterialTheme.typography.titleSmall)
                                        Text(
                                            s.lineName,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(8.dp))
                                    AppTag(text = DateTimeUtils.formatDateWib(s.scheduleDate))
                                }

                                if (s.approvalStatus == true) {
                                    StatusBadge("KYT ditolak · ajukan ulang atau tolak jadwal", Tone.Warning)
                                }

                                Text(
                                    "Kerusakan: ${item.damageDescription}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    "Rencana Perbaikan: ${s.description}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    "Pelapor: ${item.reporterName}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )

                                CardActionButtonsRow(
                                    primaryLabel = "Setuju",
                                    primaryIcon = Icons.Default.CheckCircle,
                                    onPrimaryClick = {
                                        viewModel.clearMessages()
                                        viewModel.loadTechniciansForDepartment(s.departmentId)
                                        kytModalTarget = item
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

    kytModalTarget?.let { target ->
        val sched = target.schedule
        KytFormDialog(
            machineName = sched.machineName,
            lineName = sched.lineName,
            departmentName = sched.departmentName,
            reporterName = target.reporterName,
            fillerName = currentUserName,
            damageDescription = target.damageDescription,
            technicians = uiState.technicians,
            isLoadingTechnicians = uiState.isLoadingTechnicians,
            errorMessage = uiState.errorMessage,
            onClearError = viewModel::clearMessages,
            isSubmitting = uiState.isSubmitting,
            onDismiss = {
                if (!uiState.isSubmitting) {
                    viewModel.clearMessages()
                    kytModalTarget = null
                }
            },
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
                    description = sched.description,
                    action = form.action,
                    technicianIds = form.technicianIds
                )
                viewModel.submitKyt(req) { kytModalTarget = null }
            }
        )
    }

    rejectTarget?.let { target ->
        val sched = target.schedule
        RejectReasonDialog(
            title = "Tolak Jadwal: ${sched.machineName}",
            subtitle = "Dijadwalkan oleh ${sched.createdByName.ifBlank { target.reporterName }}",
            placeholder = "Alasan jadwal ditolak (minimal 3 karakter)...",
            submitLabel = "Tolak Jadwal",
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
                viewModel.rejectSchedule(sched.scheduleId, reason) { rejectTarget = null }
            }
        )
    }
}