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
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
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
import com.example.myapplication.core.ui.components.*
import com.example.myapplication.core.ui.theme.LocalExtendedColors
import com.example.myapplication.feature.workflow.ui.InfoKvItem
import com.example.myapplication.feature.workflow.ui.RejectReasonDialog

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun KytReviewsScreen(
    snackbarHostState: SnackbarHostState,
    contentPadding: PaddingValues,
    viewModel: KytReviewsViewModel = hiltViewModel()
) {
    val ext = LocalExtendedColors.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    var reviewTarget by remember { mutableStateOf<KytReviewViewItem?>(null) }
    var rejectTarget by remember { mutableStateOf<KytReviewViewItem?>(null) }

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
            "${it.kyt.createdByName} ${it.kyt.machineName} ${it.reporterName}"
                .contains(q, ignoreCase = true)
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
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item { PageHeader(title = "Persetujuan KYT") }

            item {
                SectionCard(title = "Menunggu Persetujuan", contentPadding = PaddingValues(12.dp)) {
                    AppSearchField(
                        value = uiState.searchQuery,
                        onValueChange = viewModel::onSearchChange,
                        placeholder = "Cari pembuat atau mesin...",
                        showMinLengthHint = false
                    )
                }
            }

            if (!uiState.errorMessage.isNullOrBlank() &&
                reviewTarget == null &&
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
                uiState.isLoading && uiState.items.isEmpty() -> {
                    item { SectionCard { LoadingStateBox("Memuat data...") } }
                }
                filteredItems.isEmpty() -> {
                    item {
                        SectionCard {
                            EmptyStateBox(
                                icon = Icons.Default.AssignmentTurnedIn,
                                title = "Tidak ada KYT yang menunggu persetujuan."
                            )
                        }
                    }
                }
                else -> {
                    items(filteredItems, key = { it.kyt.kytId }) { item ->
                        val kyt = item.kyt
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
                                        Text(kyt.machineName, style = MaterialTheme.typography.titleSmall)
                                        Text(
                                            "ID KYT: ${kyt.kytId} · Pembuat: ${kyt.createdByName}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Button(
                                        onClick = {
                                            viewModel.clearMessages()
                                            reviewTarget = item
                                        },
                                        shape = RoundedCornerShape(8.dp),
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                                    ) {
                                        Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(15.dp))
                                        Spacer(modifier = Modifier.width(5.dp))
                                        Text("Lihat", style = MaterialTheme.typography.bodySmall)
                                    }
                                }
                                Text(
                                    "Pelapor: ${item.reporterName}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    DateTimeUtils.formatDateTimeWib(kyt.createdAt),
                                    style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    reviewTarget?.let { target ->
        val kyt = target.kyt
        val reviewScrollState = rememberScrollState()

        LaunchedEffect(uiState.errorMessage) {
            if (!uiState.errorMessage.isNullOrBlank()) {
                reviewScrollState.animateScrollTo(0)
            }
        }

        AppDialog(
            title = "Review KYT: ${kyt.machineName}",
            onDismiss = {
                if (!uiState.isSubmitting) {
                    viewModel.clearMessages()
                    reviewTarget = null
                }
            },
            footer = {
                OutlinedButton(
                    onClick = {
                        viewModel.clearMessages()
                        rejectTarget = target
                        reviewTarget = null
                    },
                    enabled = !uiState.isSubmitting,
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error)
                ) {
                    Icon(Icons.Default.Close, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Tolak")
                }
                Button(
                    onClick = { viewModel.approve(kyt.kytId) { reviewTarget = null } },
                    enabled = !uiState.isSubmitting,
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(if (uiState.isSubmitting) "Memproses..." else "Setuju")
                }
            }
        ) {
            Column(
                modifier = Modifier.verticalScroll(reviewScrollState),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (!uiState.errorMessage.isNullOrBlank()) {
                    ErrorBanner(
                        message = uiState.errorMessage!!,
                        onDismiss = viewModel::clearMessages
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        InfoKvItem("Mesin", kyt.machineName, Modifier.weight(1f))
                        InfoKvItem("Lini Produksi", target.lineName, Modifier.weight(1f))
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        InfoKvItem("Pelapor", target.reporterName, Modifier.weight(1f))
                        InfoKvItem("Pengisi KYT", kyt.createdByName, Modifier.weight(1f))
                    }
                    InfoKvItem("Deskripsi Kerusakan", target.damageDescription, Modifier.fillMaxWidth())
                }

                HorizontalDivider(color = ext.borderColor)
                Text("Teknisi", style = MaterialTheme.typography.titleSmall)
                if (target.technicianNames.isEmpty()) {
                    Text(
                        "Tidak ada teknisi tercatat.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        target.technicianNames.forEach { AppTag(text = it, primary = true) }
                    }
                }

                HorizontalDivider(color = ext.borderColor)
                InfoKvItem("Analisis Masalah", kyt.analysis, Modifier.fillMaxWidth())
                InfoKvItem("Tindakan Perbaikan", kyt.action, Modifier.fillMaxWidth())

                HorizontalDivider(color = ext.borderColor)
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
                InfoKvItem("Proses", kyt.prepareProcess)
                InfoKvItem("Prediksi Bahaya", kyt.preparePrediction)
                InfoKvItem("Tindakan Pengendalian", kyt.prepareControl)

                HorizontalDivider(color = ext.borderColor)
                Text("2. Pelaksanaan", style = MaterialTheme.typography.titleSmall)
                InfoKvItem("Proses", kyt.mainProcess)
                InfoKvItem("Prediksi Bahaya", kyt.mainPrediction)
                InfoKvItem("Tindakan Pengendalian", kyt.mainControl)

                HorizontalDivider(color = ext.borderColor)
                Text("3. Konfirmasi", style = MaterialTheme.typography.titleSmall)
                InfoKvItem("Proses", kyt.confirmProcess)
                InfoKvItem("Prediksi Bahaya", kyt.confirmPrediction)
                InfoKvItem("Tindakan Pengendalian", kyt.confirmControl)
            }
        }
    }

    rejectTarget?.let { target ->
        val kyt = target.kyt
        RejectReasonDialog(
            title = "Tolak KYT: ${kyt.machineName}",
            subtitle = "Dibuat oleh ${kyt.createdByName}",
            placeholder = "Alasan KYT ditolak (minimal 3 karakter)...",
            submitLabel = "Tolak KYT",
            errorMessage = uiState.errorMessage,
            onClearError = viewModel::clearMessages,
            isSubmitting = uiState.isSubmitting,
            onDismiss = {
                if (!uiState.isSubmitting) {
                    viewModel.clearMessages()
                    rejectTarget = null
                }
            },
            onSubmit = { reason -> viewModel.reject(kyt.kytId, reason) { rejectTarget = null } }
        )
    }
}