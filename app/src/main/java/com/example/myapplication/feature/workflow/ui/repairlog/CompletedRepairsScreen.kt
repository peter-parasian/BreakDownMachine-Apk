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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.myapplication.core.common.DateTimeUtils
import com.example.myapplication.core.ui.components.*
import com.example.myapplication.core.ui.theme.LocalExtendedColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CompletedRepairsScreen(
    snackbarHostState: SnackbarHostState,
    contentPadding: PaddingValues,
    viewModel: CompletedRepairsViewModel = hiltViewModel()
) {
    val ext = LocalExtendedColors.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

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
            "${it.log.machineName} ${it.log.lineName} ${it.reporterName}"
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
            item { PageHeader(title = "Perbaikan Selesai") }

            item {
                SectionCard(title = "Menunggu Penyelesaian", contentPadding = PaddingValues(12.dp)) {
                    AppSearchField(
                        value = uiState.searchQuery,
                        onValueChange = viewModel::onSearchChange,
                        placeholder = "Cari mesin atau pelapor...",
                        showMinLengthHint = false
                    )
                }
            }

            if (!uiState.errorMessage.isNullOrBlank()) {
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
                                icon = Icons.Default.Handyman,
                                title = "Tidak ada perbaikan yang menunggu penyelesaian."
                            )
                        }
                    }
                }
                else -> {
                    items(filteredItems, key = { it.log.logId }) { item ->
                        val log = item.log
                        val isBusy = uiState.completingId == log.logId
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
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(log.machineName, style = MaterialTheme.typography.titleSmall)
                                        Text(
                                            log.lineName,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Button(
                                        onClick = { viewModel.completeRepair(log) },
                                        enabled = uiState.completingId == null,
                                        shape = RoundedCornerShape(8.dp),
                                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                                    ) {
                                        if (isBusy) {
                                            CircularProgressIndicator(
                                                modifier = Modifier.size(14.dp),
                                                strokeWidth = 2.dp,
                                                color = Color.White
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                        }
                                        Text(if (isBusy) "Memproses..." else "Selesai", style = MaterialTheme.typography.bodySmall)
                                    }
                                }
                                Text(
                                    "Pelapor: ${item.reporterName}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        "Persetujuan KYT:",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    if (log.kytApprovalTime != null) {
                                        Text(
                                            text = DateTimeUtils.formatDateTimeWib(log.kytApprovalTime),
                                            style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                                            fontWeight = FontWeight.Medium
                                        )
                                    } else {
                                        StatusBadge("Belum Disetujui")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}