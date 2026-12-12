package com.example.myapplication.feature.workflow.ui.tracking

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Assignment
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.PendingActions
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Route
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.myapplication.app.navigation.AppNavKey
import com.example.myapplication.core.common.DateTimeUtils
import com.example.myapplication.core.common.UserRoles
import com.example.myapplication.core.storage.UserResponse
import com.example.myapplication.core.ui.components.AppDatePickerDialog
import com.example.myapplication.core.ui.components.AppDropdownField
import com.example.myapplication.core.ui.components.AppIconBox
import com.example.myapplication.core.ui.components.AppSearchField
import com.example.myapplication.core.ui.components.AppTag
import com.example.myapplication.core.ui.components.EmptyStateBox
import com.example.myapplication.core.ui.components.ErrorBanner
import com.example.myapplication.core.ui.components.LoadMoreFooter
import com.example.myapplication.core.ui.components.LoadingStateBox
import com.example.myapplication.core.ui.components.PageHeader
import com.example.myapplication.core.ui.components.SectionCard
import com.example.myapplication.core.ui.components.StatusBadge
import com.example.myapplication.core.ui.components.Tone
import com.example.myapplication.core.ui.theme.LocalExtendedColors
import com.example.myapplication.feature.workflow.data.DamageReportTrackingSummaryResponse

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TrackingScreen(
    user: UserResponse,
    onNavigate: (AppNavKey) -> Unit,
    snackbarHostState: SnackbarHostState,
    contentPadding: PaddingValues,
    viewModel: TrackingViewModel = hiltViewModel()
) {
    val ext = LocalExtendedColors.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    var showDateFromPicker by remember { mutableStateOf(false) }
    var showDateToPicker by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        viewModel.onScreenVisible()
    }

    val isLeaderProduction = user.role == UserRoles.LEADER_PRODUCTION

    // Opsi Lini & Mesin diturunkan dari data yang dimuat (sama seperti website)
    val lineOptions = remember(uiState.items) {
        uiState.items
            .associate { it.lineId to it.lineName }
            .entries
            .sortedBy { it.value.lowercase() }
            .map { it.key to it.value }
    }

    val machineOptions = remember(uiState.items, uiState.selectedLineId) {
        uiState.items
            .filter { uiState.selectedLineId == null || it.lineId == uiState.selectedLineId }
            .associate { it.machineId to it.machineName }
            .entries
            .sortedBy { it.value.lowercase() }
            .map { it.key to it.value }
    }

    val visibleItems = remember(uiState.items, uiState.activeTab, user.role) {
        if (uiState.activeTab == TrackingStatusTab.MINE) {
            uiState.items.filter { !it.isClosed && it.waitingForRole == user.role }
        } else {
            uiState.items
        }
    }

    val stats = remember(uiState.items, user.role) {
        var running = 0
        var myAction = 0
        var completed = 0
        for (item in uiState.items) {
            if (item.currentStage == "Selesai") completed++
            if (!item.isClosed) {
                running++
                if (item.waitingForRole == user.role) {
                    myAction++
                }
            }
        }
        TrackingStats(
            totalLoaded = uiState.items.size,
            running = running,
            myAction = myAction,
            completed = completed
        )
    }

    val availableTabs = remember(isLeaderProduction) {
        if (isLeaderProduction) {
            listOf(TrackingStatusTab.ALL, TrackingStatusTab.ACTIVE, TrackingStatusTab.CLOSED)
        } else {
            listOf(
                TrackingStatusTab.ALL,
                TrackingStatusTab.ACTIVE,
                TrackingStatusTab.MINE,
                TrackingStatusTab.CLOSED
            )
        }
    }

    PullToRefreshBox(
        isRefreshing = uiState.isLoading && uiState.items.isNotEmpty(),
        onRefresh = { viewModel.loadInitial() },
        modifier = Modifier
            .fillMaxSize()
            .padding(contentPadding)
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // 1. Header & Scope Badge
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    PageHeader(
                        title = "Pelacakan Kasus Kerusakan",
                        actions = if (isLeaderProduction) {
                            {
                                Button(
                                    onClick = { onNavigate(AppNavKey.ReportDamage) },
                                    shape = RoundedCornerShape(8.dp),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Add,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Lapor", style = MaterialTheme.typography.labelMedium)
                                }
                            }
                        } else null
                    )

                    val scopeLabel = if (isLeaderProduction) {
                        "Laporan Saya · ${user.departmentName ?: "Unit Bisnis"}"
                    } else {
                        "Semua Mesin · ${user.departmentName ?: "Unit Bisnis"}"
                    }
                    AppTag(text = scopeLabel, primary = true)
                }
            }

            // 2. 4 Kartu KPI (2x2 Grid)
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        TrackingKpiCard(
                            label = "Kasus Ditampilkan",
                            valueText = "${stats.totalLoaded}${if (uiState.hasMore) "+" else ""}",
                            icon = Icons.Default.Assignment,
                            tone = Tone.Primary,
                            modifier = Modifier.weight(1f)
                        )
                        TrackingKpiCard(
                            label = "Sedang Berjalan",
                            valueText = "${stats.running}",
                            icon = Icons.Default.Settings,
                            tone = Tone.Warning,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        TrackingKpiCard(
                            label = if (isLeaderProduction) "Menunggu Proses Tim" else "Butuh Tindakan Saya",
                            valueText = "${if (isLeaderProduction) stats.running else stats.myAction}",
                            icon = Icons.Default.PendingActions,
                            tone = Tone.Danger,
                            modifier = Modifier.weight(1f)
                        )
                        TrackingKpiCard(
                            label = "Perbaikan Selesai",
                            valueText = "${stats.completed}",
                            icon = Icons.Default.CheckCircle,
                            tone = Tone.Success,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // 3. Filter Status Tabs, Search, & Filter Lanjutan
            item {
                SectionCard(contentPadding = PaddingValues(12.dp)) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        // Segmented Tabs dengan badge jumlah tindakan
                        Row(
                            modifier = Modifier
                                .horizontalScroll(rememberScrollState())
                                .clip(RoundedCornerShape(8.dp))
                                .background(MaterialTheme.colorScheme.background)
                                .border(1.dp, ext.borderColor, RoundedCornerShape(8.dp))
                                .padding(2.dp),
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            availableTabs.forEach { tab ->
                                val active = uiState.activeTab == tab && uiState.selectedStage.isEmpty()
                                Surface(
                                    onClick = { viewModel.selectTab(tab) },
                                    shape = RoundedCornerShape(6.dp),
                                    color = if (active) MaterialTheme.colorScheme.surface else Color.Transparent,
                                    shadowElevation = if (active) 1.dp else 0.dp
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                    ) {
                                        Text(
                                            text = tab.label,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                                            color = if (active) MaterialTheme.colorScheme.onSurface
                                            else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        if (tab == TrackingStatusTab.MINE && stats.myAction > 0) {
                                            Box(
                                                modifier = Modifier
                                                    .clip(CircleShape)
                                                    .background(MaterialTheme.colorScheme.error)
                                                    .padding(horizontal = 6.dp, vertical = 1.dp),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(
                                                    text = "${stats.myAction}",
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = Color.White
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // Pencarian + Tombol Refresh
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            AppSearchField(
                                value = uiState.searchInput,
                                onValueChange = viewModel::onSearchInputChange,
                                placeholder = "Cari mesin / kerusakan...",
                                showMinLengthHint = true,
                                modifier = Modifier.weight(1f)
                            )
                            Surface(
                                onClick = { viewModel.loadInitial() },
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(1.dp, ext.borderColor),
                                color = Color.Transparent,
                                modifier = Modifier.size(48.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Default.Refresh,
                                        contentDescription = "Muat ulang data",
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }

                        // Filter Tahap Proses
                        val stageLabelOptions = remember {
                            listOf("Semua Tahap") + TrackingCatalog.stageOptions.map { it.shortLabel }
                        }
                        val selectedStageLabel = remember(uiState.selectedStage) {
                            if (uiState.selectedStage.isEmpty()) ""
                            else TrackingCatalog.getStageMeta(uiState.selectedStage).shortLabel
                        }
                        AppDropdownField(
                            label = "Tahap Proses",
                            selectedValue = selectedStageLabel,
                            options = stageLabelOptions,
                            placeholder = "Semua Tahap",
                            onSelect = { chosen ->
                                if (chosen == "Semua Tahap") {
                                    viewModel.selectStage("")
                                } else {
                                    val found = TrackingCatalog.stageOptions.find { it.shortLabel == chosen }
                                    viewModel.selectStage(found?.value ?: "")
                                }
                            }
                        )

                        // Filter Lini Produksi & Mesin
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            val lineLabels = remember(lineOptions) {
                                listOf("Semua Lini") + lineOptions.map { it.second }
                            }
                            val currentLineLabel = remember(uiState.selectedLineId, lineOptions) {
                                lineOptions.find { it.first == uiState.selectedLineId }?.second ?: ""
                            }
                            AppDropdownField(
                                label = "Lini Produksi",
                                selectedValue = currentLineLabel,
                                options = lineLabels,
                                placeholder = "Semua Lini",
                                onSelect = { chosen ->
                                    if (chosen == "Semua Lini") {
                                        viewModel.selectLine(null)
                                    } else {
                                        val found = lineOptions.find { it.second == chosen }
                                        viewModel.selectLine(found?.first)
                                    }
                                },
                                modifier = Modifier.weight(1f)
                            )

                            val machineLabels = remember(machineOptions) {
                                listOf("Semua Mesin") + machineOptions.map { it.second }
                            }
                            val currentMachineLabel = remember(uiState.selectedMachineId, machineOptions) {
                                machineOptions.find { it.first == uiState.selectedMachineId }?.second ?: ""
                            }
                            AppDropdownField(
                                label = "Mesin",
                                selectedValue = currentMachineLabel,
                                options = machineLabels,
                                placeholder = "Semua Mesin",
                                onSelect = { chosen ->
                                    if (chosen == "Semua Mesin") {
                                        viewModel.selectMachine(null)
                                    } else {
                                        val found = machineOptions.find { it.second == chosen }
                                        viewModel.selectMachine(found?.first)
                                    }
                                },
                                modifier = Modifier.weight(1f)
                            )
                        }

                        // Filter Rentang Tanggal
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            DateSelectorField(
                                label = "Dari Tanggal",
                                dateText = DateTimeUtils.formatDateWib("${uiState.dateFrom}T00:00:00Z"),
                                onClick = { showDateFromPicker = true },
                                modifier = Modifier.weight(1f)
                            )
                            DateSelectorField(
                                label = "Sampai Tanggal",
                                dateText = DateTimeUtils.formatDateWib("${uiState.dateTo}T00:00:00Z"),
                                onClick = { showDateToPicker = true },
                                modifier = Modifier.weight(1f)
                            )
                        }

                        // Rentang Cepat & Tombol Reset
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .horizontalScroll(rememberScrollState()),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = "Rentang:",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                listOf(
                                    7 to "7 Hari",
                                    30 to "30 Hari",
                                    90 to "90 Hari",
                                    365 to "1 Tahun"
                                ).forEach { (days, label) ->
                                    TextButton(
                                        onClick = { viewModel.applyDatePreset(days) },
                                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp),
                                        modifier = Modifier.defaultMinSize(minWidth = 1.dp, minHeight = 32.dp)
                                    ) {
                                        Text(label, style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                            }

                            if (uiState.hasActiveFilters) {
                                Spacer(modifier = Modifier.width(8.dp))
                                OutlinedButton(
                                    onClick = { viewModel.resetAllFilters() },
                                    shape = RoundedCornerShape(8.dp),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                    modifier = Modifier.defaultMinSize(minWidth = 1.dp, minHeight = 32.dp)
                                ) {
                                    Text("Reset", style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                    }
                }
            }

            // 4. Error Banner
            if (!uiState.errorMessage.isNullOrBlank()) {
                item {
                    ErrorBanner(
                        message = uiState.errorMessage!!,
                        onRetry = { viewModel.loadInitial() },
                        onDismiss = { viewModel.clearError() }
                    )
                }
            }

            // 5. Daftar Kasus Pelacakan
            when {
                uiState.isLoading && uiState.items.isEmpty() -> {
                    item {
                        SectionCard {
                            LoadingStateBox("Memuat data pelacakan...")
                        }
                    }
                }
                visibleItems.isEmpty() -> {
                    item {
                        SectionCard {
                            EmptyStateBox(
                                icon = Icons.Default.Route,
                                title = "Tidak ada laporan kerusakan yang sesuai dengan filter saat ini."
                            )
                        }
                    }
                }
                else -> {
                    items(visibleItems, key = { it.reportId }) { item ->
                        TrackingCaseCard(
                            item = item,
                            currentUserId = user.id,
                            currentUserRole = user.role,
                            onActionClick = { route -> onNavigate(route) },
                            onTrackClick = { viewModel.openDetail(item) }
                        )
                    }

                    // Footer Paginasi Cursor & Ukuran Muat
                    item {
                        SectionCard(contentPadding = PaddingValues(0.dp)) {
                            Column {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = buildString {
                                            append("Menampilkan ${visibleItems.size} kasus")
                                            if (uiState.hasMore) append(" (ada berikutnya)")
                                        },
                                        style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = "Per muat",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Box(modifier = Modifier.width(108.dp)) {
                                            AppDropdownField(
                                                selectedValue = "${uiState.pageSize}",
                                                options = listOf("10", "20", "50", "100"),
                                                onSelect = { selected ->
                                                    selected.toIntOrNull()?.let(viewModel::updatePageSize)
                                                }
                                            )
                                        }
                                    }
                                }

                                if (uiState.hasMore) {
                                    LoadMoreFooter(
                                        hasMore = uiState.hasMore,
                                        isLoadingMore = uiState.isLoadingMore,
                                        itemCount = visibleItems.size,
                                        itemLabel = "kasus",
                                        onLoadMore = { viewModel.loadMore() }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Date Pickers
    if (showDateFromPicker) {
        AppDatePickerDialog(
            initialDate = uiState.dateFrom,
            onDismiss = { showDateFromPicker = false },
            onDateSelected = { chosen ->
                viewModel.updateDateRange(chosen, uiState.dateTo)
            }
        )
    }

    if (showDateToPicker) {
        AppDatePickerDialog(
            initialDate = uiState.dateTo,
            onDismiss = { showDateToPicker = false },
            onDateSelected = { chosen ->
                viewModel.updateDateRange(uiState.dateFrom, chosen)
            }
        )
    }

    // Modal Detail Pelacakan & Timeline Audit
    if (uiState.activeReportId != null) {
        TrackingDetailDialog(
            reportId = uiState.activeReportId!!,
            summary = uiState.activeSummary,
            detail = uiState.detailData,
            isLoading = uiState.isLoadingDetail,
            errorMessage = uiState.detailError,
            currentUserId = user.id,
            currentUserRole = user.role,
            onNavigate = onNavigate,
            onRetry = { uiState.activeSummary?.let(viewModel::openDetail) },
            onDismiss = { viewModel.closeDetail() }
        )
    }
}

private data class TrackingStats(
    val totalLoaded: Int,
    val running: Int,
    val myAction: Int,
    val completed: Int
)

@Composable
private fun TrackingKpiCard(
    label: String,
    valueText: String,
    icon: ImageVector,
    tone: Tone,
    modifier: Modifier = Modifier
) {
    val ext = LocalExtendedColors.current
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, ext.borderColor),
        shadowElevation = 1.dp
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = valueText,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.SemiBold,
                    style = MaterialTheme.typography.headlineSmall.copy(fontFeatureSettings = "tnum"),
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            AppIconBox(icon = icon, tone = tone, size = 34.dp)
        }
    }
}

@Composable
private fun DateSelectorField(
    label: String,
    dateText: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ext = LocalExtendedColors.current
    Column(modifier = modifier) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(bottom = 6.dp)
        )
        Surface(
            onClick = onClick,
            shape = RoundedCornerShape(8.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, ext.borderColor),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.CalendarToday,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = dateText,
                    style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun TrackingCaseCard(
    item: DamageReportTrackingSummaryResponse,
    currentUserId: Int,
    currentUserRole: String,
    onActionClick: (AppNavKey) -> Unit,
    onTrackClick: () -> Unit
) {
    val ext = LocalExtendedColors.current
    val stageMeta = remember(item.currentStage) { TrackingCatalog.getStageMeta(item.currentStage) }
    val actionLink = remember(item, currentUserRole) {
        TrackingCatalog.resolveTrackingAction(item, currentUserRole)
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
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Baris 1: ID + Nama Mesin + Status Mesin + Badge Tahap
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "#${item.reportId}",
                            style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = item.machineName,
                            style = MaterialTheme.typography.titleSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                    }
                    Text(
                        text = "${item.lineName} · ${DateTimeUtils.formatDateWib(item.reportedAt)} (${DateTimeUtils.formatTimeWib(item.reportedAt)} · ${DateTimeUtils.formatRelativeTime(item.reportedAt)})",
                        style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Column(
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    StatusBadge(
                        status = stageMeta.shortLabel,
                        toneOverride = stageMeta.tone
                    )
                    if (!item.isClosed && !item.machineStatus.isNullOrBlank()) {
                        StatusBadge(status = item.machineStatus)
                    }
                }
            }

            // Baris 2: Deskripsi Kerusakan (maksimal 2 baris) + Rencana Jadwal
            Text(
                text = item.description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            if (!item.scheduleDate.isNullOrBlank()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.CalendarToday,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(13.dp)
                    )
                    Text(
                        text = "Jadwal: ${DateTimeUtils.formatDateWib(item.scheduleDate)}",
                        style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Baris 3: Pelapor & Tag "Anda"
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = "Pelapor: ${item.reportedByName}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (item.reportedById == currentUserId) {
                    AppTag(text = "Anda", primary = true)
                }
            }

            // Baris 4: Progres 5 Segmen & PIC
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = when {
                            !item.waitingForRole.isNullOrBlank() ->
                                "PIC: ${UserRoles.displayLabel(item.waitingForRole)}"
                            !item.repairCompletionTime.isNullOrBlank() ->
                                "Selesai ${DateTimeUtils.formatDateWib(item.repairCompletionTime)}"
                            else -> item.currentStageLabel
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "${item.stepNumber}/${item.totalSteps}",
                        style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                TrackingProgressBar(
                    currentStage = item.currentStage,
                    stepNumber = item.stepNumber,
                    showLabels = false
                )
            }

            HorizontalDivider(thickness = 1.dp, color = ext.borderColor)

            // Baris 5: Tombol Aksi Kontekstual & Tombol Lacak
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (actionLink != null) {
                    Button(
                        onClick = { onActionClick(actionLink.route) },
                        shape = RoundedCornerShape(8.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Text(actionLink.label, style = MaterialTheme.typography.labelMedium)
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                }
                OutlinedButton(
                    onClick = onTrackClick,
                    shape = RoundedCornerShape(8.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Route,
                        contentDescription = null,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text("Lacak", style = MaterialTheme.typography.labelMedium)
                }
            }
        }
    }
}