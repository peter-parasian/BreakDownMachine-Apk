package com.example.myapplication.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.myapplication.core.common.DateTimeUtils
import com.example.myapplication.core.ui.components.*
import com.example.myapplication.core.ui.theme.LocalExtendedColors
import com.example.myapplication.data.dto.NotificationResponse
import com.example.myapplication.ui.model.AppRoute
import com.example.myapplication.ui.model.RolePermissions
import com.example.myapplication.ui.state.NotificationsViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotificationsScreen(
    viewModel: NotificationsViewModel,
    userRole: String,
    sessionUnreadCount: Int,
    onNavigate: (AppRoute) -> Unit,
    snackbarHostState: SnackbarHostState,
    contentPadding: PaddingValues
) {
    val ext = LocalExtendedColors.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    var selectedNotif by remember { mutableStateOf<NotificationResponse?>(null) }
    var pickingFrom by remember { mutableStateOf(false) }
    var pickingTo by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        viewModel.onScreenVisible()
    }

    LaunchedEffect(sessionUnreadCount) {
        if (sessionUnreadCount > uiState.unreadCount) {
            viewModel.onScreenVisible()
        }
    }

    LaunchedEffect(uiState.actionMessage) {
        uiState.actionMessage?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearMessages()
        }
    }

    PullToRefreshBox(
        isRefreshing = uiState.isRefreshing,
        onRefresh = { viewModel.load(reset = true, isRefresh = true) },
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
                PageHeader(title = "Notifikasi") {
                    if (uiState.unreadCount > 0) {
                        OutlinedButton(
                            onClick = viewModel::markAllAsRead,
                            enabled = !uiState.isMarkingAll,
                            shape = RoundedCornerShape(8.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            if (uiState.isMarkingAll) {
                                CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp)
                            } else {
                                Icon(Icons.Default.DoneAll, contentDescription = null, modifier = Modifier.size(16.dp))
                            }
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Tandai semua dibaca", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }

            item {
                AppSegmentedControl(
                    options = listOf(
                        "Semua",
                        "Belum dibaca (${uiState.unreadCount})",
                        "Dibaca"
                    ),
                    selectedIndex = uiState.filterTab,
                    onSelect = viewModel::selectFilterTab
                )
            }

            item {
                SectionCard(contentPadding = PaddingValues(12.dp)) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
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
                                Text(
                                    text = uiState.dateFrom?.let { "Dari: ${DateTimeUtils.formatApiDate(it)}" } ?: "Dari: Semua",
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                            OutlinedButton(
                                onClick = { pickingTo = true },
                                shape = RoundedCornerShape(8.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Default.DateRange, contentDescription = null, modifier = Modifier.size(14.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = uiState.dateTo?.let { "Sampai: ${DateTimeUtils.formatApiDate(it)}" } ?: "Sampai: Semua",
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        }
                        if (uiState.dateFrom != null || uiState.dateTo != null) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End
                            ) {
                                TextButton(
                                    onClick = viewModel::clearDateRange,
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                                ) {
                                    Icon(Icons.Default.Close, contentDescription = null, modifier = Modifier.size(14.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Reset filter tanggal", style = MaterialTheme.typography.labelMedium)
                                }
                            }
                        }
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
                    item {
                        SectionCard { LoadingStateBox("Memuat notifikasi...") }
                    }
                }
                uiState.items.isEmpty() -> {
                    item {
                        SectionCard {
                            EmptyStateBox(
                                icon = Icons.Default.NotificationsNone,
                                title = "Tidak ada notifikasi",
                                subtitle = when (uiState.filterTab) {
                                    1 -> "Semua notifikasi sudah dibaca."
                                    2 -> "Belum ada notifikasi yang dibaca."
                                    else -> "Notifikasi status laporan dan perbaikan akan muncul di sini."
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
                                    itemLabel = "notifikasi",
                                    onLoadMore = { viewModel.load(reset = false) }
                                )
                            }
                        }
                    }
                }
                else -> {
                    items(
                        items = uiState.items,
                        key = { it.id }
                    ) { notif ->
                        val tone = notificationTone(notif.type)
                        val icon = when (tone) {
                            Tone.Danger -> Icons.Default.Warning
                            Tone.Success -> Icons.Default.CheckCircle
                            else -> Icons.Default.Info
                        }
                        val primaryColor = MaterialTheme.colorScheme.primary
                        val isMarking = notif.id in uiState.markingIds

                        Surface(
                            onClick = {
                                selectedNotif = notif
                                if (!notif.isRead) {
                                    viewModel.markAsRead(notif.id)
                                }
                            },
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, ext.borderColor),
                            shadowElevation = 1.dp
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(if (!notif.isRead) primaryColor.copy(alpha = 0.04f) else Color.Transparent)
                                    .drawBehind {
                                        if (!notif.isRead) {
                                            drawRect(
                                                color = primaryColor,
                                                topLeft = Offset.Zero,
                                                size = Size(3.dp.toPx(), size.height)
                                            )
                                        }
                                    }
                                    .padding(14.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                AppIconBox(icon = icon, tone = tone, size = 32.dp)
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = notif.title.ifBlank { notificationTypeLabel(notif.type) },
                                            style = MaterialTheme.typography.titleSmall,
                                            modifier = Modifier.weight(1f, fill = false)
                                        )
                                        if (!notif.isRead) {
                                            Box(modifier = Modifier.size(7.dp).clip(CircleShape).background(primaryColor))
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(3.dp))
                                    Text(
                                        text = notif.message,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = DateTimeUtils.formatRelativeTime(notif.createdAt),
                                            style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        if (!notif.isRead) {
                                            Surface(
                                                onClick = { if (!isMarking) viewModel.markAsRead(notif.id) },
                                                enabled = !isMarking,
                                                shape = RoundedCornerShape(6.dp),
                                                border = BorderStroke(1.dp, ext.borderColor),
                                                color = Color.Transparent,
                                                modifier = Modifier.height(32.dp)
                                            ) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                                    modifier = Modifier.padding(horizontal = 8.dp)
                                                ) {
                                                    if (isMarking) {
                                                        CircularProgressIndicator(modifier = Modifier.size(12.dp), strokeWidth = 1.5.dp)
                                                    } else {
                                                        Icon(Icons.Default.Check, contentDescription = "Tandai dibaca", modifier = Modifier.size(14.dp))
                                                    }
                                                    Text("Dibaca", style = MaterialTheme.typography.labelSmall)
                                                }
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
                                    itemCount = uiState.items.size,
                                    itemLabel = "notifikasi",
                                    onLoadMore = { viewModel.load(reset = false) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    selectedNotif?.let { notif ->
        val latest = uiState.items.firstOrNull { it.id == notif.id } ?: notif
        val targetRoute = targetRouteForNotification(latest, userRole)
        val tone = notificationTone(latest.type)

        AppDialog(
            title = "Detail Notifikasi",
            onDismiss = { selectedNotif = null },
            footer = {
                OutlinedButton(
                    onClick = { selectedNotif = null },
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text("Tutup")
                }
                if (targetRoute != null) {
                    Button(
                        onClick = {
                            selectedNotif = null
                            onNavigate(targetRoute)
                        },
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text("Buka Halaman")
                    }
                }
            }
        ) {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Text(
                        text = latest.title.ifBlank { notificationTypeLabel(latest.type) },
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    StatusBadge(
                        status = if (latest.isRead) "Sudah dibaca" else "Belum dibaca",
                        toneOverride = if (latest.isRead) Tone.Success else Tone.Warning
                    )
                }

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    AppTag(text = notificationTypeLabel(latest.type), primary = tone == Tone.Primary)
                    if (latest.referenceType.isNotBlank() && latest.referenceId > 0) {
                        AppTag(text = "${latest.referenceType} #${latest.referenceId}")
                    }
                }

                Text(
                    text = latest.message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )

                HorizontalDivider(color = ext.borderColor)

                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "Diterima: ${DateTimeUtils.formatDateTimeWib(latest.createdAt)}",
                        style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (!latest.readAt.isNullOrBlank()) {
                        Text(
                            text = "Dibaca: ${DateTimeUtils.formatDateTimeWib(latest.readAt)}",
                            style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }

    if (pickingFrom) {
        AppDatePickerDialog(
            initialDate = uiState.dateFrom ?: DateTimeUtils.defaultDateFrom(),
            onDismiss = { pickingFrom = false },
            onDateSelected = { selected ->
                viewModel.setDateRange(selected, uiState.dateTo)
            }
        )
    }

    if (pickingTo) {
        AppDatePickerDialog(
            initialDate = uiState.dateTo ?: DateTimeUtils.todayWib(),
            onDismiss = { pickingTo = false },
            onDateSelected = { selected ->
                viewModel.setDateRange(uiState.dateFrom, selected)
            }
        )
    }
}

private fun notificationTone(type: String): Tone = when {
    type.endsWith("Rejected", ignoreCase = true) -> Tone.Danger
    type.endsWith("Approved", ignoreCase = true) ||
            type.equals("RepairCompleted", ignoreCase = true) -> Tone.Success
    else -> Tone.Primary
}

private fun notificationTypeLabel(type: String): String = when (type) {
    "DamageReportApproved" -> "Laporan Kerusakan Disetujui"
    "DamageReportRejected" -> "Laporan Kerusakan Ditolak"
    "RepairScheduleApproved" -> "Jadwal Perbaikan Disetujui"
    "RepairScheduleRejected" -> "Jadwal Perbaikan Ditolak"
    "KytReportApproved" -> "Form KYT Disetujui"
    "KytReportRejected" -> "Form KYT Ditolak"
    "RepairCompleted" -> "Perbaikan Selesai"
    else -> type
}

private fun targetRouteForNotification(notif: NotificationResponse, userRole: String): AppRoute? {
    val candidates = when {
        notif.type.equals("RepairCompleted", ignoreCase = true) ->
            listOf(AppRoute.CompletedRepairs, AppRoute.RepairSchedules)
        notif.referenceType.equals("DamageReport", ignoreCase = true) ->
            listOf(AppRoute.RepairSchedules, AppRoute.ReportDamage)
        notif.referenceType.equals("RepairSchedule", ignoreCase = true) ->
            listOf(AppRoute.PendingApprovals, AppRoute.RepairSchedules)
        notif.referenceType.equals("KytReport", ignoreCase = true) ->
            listOf(AppRoute.KytReviews, AppRoute.PendingApprovals)
        else -> emptyList()
    }
    return candidates.firstOrNull { RolePermissions.isRouteAllowed(it, userRole) }
}