package com.example.myapplication.feature.dashboard.ui

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.myapplication.core.common.DashboardPeriod
import com.example.myapplication.core.common.DateTimeUtils
import com.example.myapplication.core.common.MachineStatuses
import com.example.myapplication.core.ui.components.*
import com.example.myapplication.core.ui.theme.*
import java.time.LocalDate
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    canExportExcel: Boolean,
    snackbarHostState: SnackbarHostState,
    contentPadding: PaddingValues,
    viewModel: DashboardViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var showExportModal by remember { mutableStateOf(false) }

    LaunchedEffect(uiState.exportedFile) {
        val exported = uiState.exportedFile ?: return@LaunchedEffect
        showExportModal = false
        val result = snackbarHostState.showSnackbar(
            message = "File disimpan: ${exported.fileName}",
            actionLabel = "Buka",
            duration = SnackbarDuration.Long
        )
        if (result == SnackbarResult.ActionPerformed) {
            val viewIntent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(exported.uri, exported.mimeType)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            runCatching {
                context.startActivity(Intent.createChooser(viewIntent, "Buka Laporan Excel"))
            }.onFailure {
                snackbarHostState.showSnackbar("Tidak ada aplikasi pembuka file .xlsx di perangkat.")
            }
        }
        viewModel.clearExportFeedback()
    }

    PullToRefreshBox(
        isRefreshing = uiState.isRefreshing,
        onRefresh = { viewModel.load(isRefresh = true) },
        modifier = Modifier
            .fillMaxSize()
            .padding(contentPadding)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            PageHeader(title = "Dashboard") {
                if (canExportExcel) {
                    OutlinedButton(
                        onClick = {
                            viewModel.clearExportFeedback()
                            showExportModal = true
                        },
                        shape = RoundedCornerShape(8.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Export", style = MaterialTheme.typography.bodySmall)
                    }
                }
                Button(
                    onClick = { viewModel.load(isRefresh = true) },
                    enabled = !uiState.isLoading && !uiState.isRefreshing,
                    shape = RoundedCornerShape(8.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Refresh", style = MaterialTheme.typography.bodySmall)
                }
            }

            AppDropdownField(
                selectedValue = uiState.selectedPeriod.label,
                options = DashboardPeriod.entries.map { it.label },
                onSelect = { label ->
                    DashboardPeriod.entries.firstOrNull { it.label == label }?.let(viewModel::selectPeriod)
                },
                modifier = Modifier.fillMaxWidth()
            )

            if (!uiState.errorMessage.isNullOrBlank()) {
                ErrorBanner(
                    message = uiState.errorMessage!!,
                    onRetry = { viewModel.load(isRefresh = true) }
                )
            }

            val bundle = uiState.bundle
            if (uiState.isLoading && bundle == null) {
                LoadingStateBox("Memuat analitik dashboard...")
            } else if (bundle != null) {
                val statusMap = bundle.machineStatus.items.associate { it.status to it.count }
                val totalMachines = bundle.machineStatus.total
                val operationalCount = statusMap[MachineStatuses.OPERASIONAL] ?: 0
                val brokenOrPendingCount = (statusMap[MachineStatuses.RUSAK] ?: 0) +
                        (statusMap[MachineStatuses.PENDING] ?: 0) +
                        (statusMap[MachineStatuses.PEMERIKSAAN] ?: 0)
                val inRepairCount = statusMap[MachineStatuses.PERBAIKAN] ?: 0

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    KpiCard("Total Mesin", totalMachines, Icons.Default.Storage, Tone.Primary, Modifier.weight(1f))
                    KpiCard("Operasional", operationalCount, Icons.Default.CheckCircle, Tone.Success, Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    KpiCard("Rusak / Pending", brokenOrPendingCount, Icons.Default.Warning, Tone.Danger, Modifier.weight(1f))
                    KpiCard("Dalam Perbaikan", inRepairCount, Icons.Default.Handyman, Tone.Warning, Modifier.weight(1f))
                }

                SectionCard(
                    title = "Status Mesin",
                    headerAction = {
                        Text(
                            text = "${DateTimeUtils.formatTimeWib(bundle.machineStatus.asOf)} WIB",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                ) {
                    val slices = listOf(
                        Triple(MachineStatuses.OPERASIONAL, operationalCount.toFloat(), SuccessMain),
                        Triple(MachineStatuses.RUSAK, (statusMap[MachineStatuses.RUSAK] ?: 0).toFloat(), DangerMain),
                        Triple(MachineStatuses.PEMERIKSAAN, (statusMap[MachineStatuses.PEMERIKSAAN] ?: 0).toFloat(), PurpleInspection),
                        Triple(MachineStatuses.PERBAIKAN, (statusMap[MachineStatuses.PERBAIKAN] ?: 0).toFloat(), WarningMain),
                        Triple(MachineStatuses.PENDING, (statusMap[MachineStatuses.PENDING] ?: 0).toFloat(), BluePrimaryDark)
                    )
                    val totalF = totalMachines.toFloat()
                    val surfaceBg = MaterialTheme.colorScheme.surface
                    val emptyRingColor = LocalExtendedColors.current.borderColor

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(170.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Canvas(modifier = Modifier.size(150.dp)) {
                            if (totalF <= 0f) {
                                drawCircle(color = emptyRingColor)
                            } else {
                                var startAngle = -90f
                                slices.forEach { (_, value, color) ->
                                    if (value > 0f) {
                                        val sweep = (value / totalF) * 360f
                                        drawArc(
                                            color = color,
                                            startAngle = startAngle,
                                            sweepAngle = sweep,
                                            useCenter = true
                                        )
                                        startAngle += sweep
                                    }
                                }
                            }
                            drawCircle(color = surfaceBg, radius = size.minDimension * 0.35f)
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("$totalMachines", fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
                            Text("Unit", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        slices.forEach { (name, count, color) ->
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(color))
                                Text("$name (${count.toInt()})", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }

                SectionCard(
                    title = "Tren Kerusakan · ${uiState.selectedPeriod.label}",
                    headerAction = { AppTag(text = "Total ${bundle.breakdownTrend.total}") }
                ) {
                    val trendItems = bundle.breakdownTrend.items
                    if (trendItems.isEmpty()) {
                        EmptyStateBox(
                            icon = Icons.Default.Timeline,
                            title = "Belum ada data tren",
                            subtitle = "Tidak ada kerusakan tercatat pada periode ini."
                        )
                    } else {
                        val points = trendItems.map { it.count.toFloat() }
                        val maxVal = maxOf(1f, points.maxOrNull() ?: 1f)
                        val gridColor = LocalExtendedColors.current.borderColor

                        Canvas(modifier = Modifier.fillMaxWidth().height(160.dp)) {
                            for (i in 0..3) {
                                val y = size.height * (i / 3f)
                                drawLine(gridColor, Offset(0f, y), Offset(size.width, y), strokeWidth = 1.dp.toPx())
                            }
                            if (points.size == 1) {
                                val x = size.width / 2f
                                val y = size.height - (points[0] / maxVal) * size.height
                                drawCircle(DangerMain, radius = 4.dp.toPx(), center = Offset(x, y))
                            } else {
                                val stepX = size.width / (points.size - 1)
                                val linePath = Path()
                                val fillPath = Path()
                                points.forEachIndexed { idx, v ->
                                    val x = idx * stepX
                                    val y = size.height - (v / maxVal) * size.height
                                    if (idx == 0) {
                                        linePath.moveTo(x, y)
                                        fillPath.moveTo(x, size.height)
                                        fillPath.lineTo(x, y)
                                    } else {
                                        linePath.lineTo(x, y)
                                        fillPath.lineTo(x, y)
                                    }
                                }
                                fillPath.lineTo(size.width, size.height)
                                fillPath.close()

                                drawPath(fillPath, color = DangerMain.copy(alpha = 0.14f))
                                drawPath(linePath, color = DangerMain, style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round))
                                points.forEachIndexed { idx, v ->
                                    val x = idx * stepX
                                    val y = size.height - (v / maxVal) * size.height
                                    drawCircle(DangerMain, radius = 3.dp.toPx(), center = Offset(x, y))
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        val stepLabel = maxOf(1, (trendItems.size + 4) / 5)
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            trendItems.forEachIndexed { idx, item ->
                                if (idx == 0 || idx == trendItems.lastIndex || idx % stepLabel == 0) {
                                    Text(
                                        text = DateTimeUtils.formatTrendBucketLabel(item.bucketStart, bundle.breakdownTrend.granularity),
                                        fontSize = 10.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }

                HorizontalBarChartCard(
                    title = "Kerusakan per Lini",
                    selectedTop = uiState.byLineTop,
                    isLoadingTop = uiState.isLoadingByLine,
                    onSelectTop = viewModel::selectByLineTop,
                    subtitleTag = "Total ${bundle.breakdownByLine.total} kasus",
                    barColor = WarningMain,
                    unitSuffix = "kasus",
                    items = bundle.breakdownByLine.items.map {
                        "${it.lineName} (${it.departmentName})" to it.count.toFloat()
                    }
                )

                HorizontalBarChartCard(
                    title = "Total Waktu Perbaikan (Lapor–Selesai)",
                    selectedTop = uiState.repairTotalTop,
                    isLoadingTop = uiState.isLoadingRepairTotal,
                    onSelectTop = viewModel::selectRepairTotalTop,
                    barColor = BluePrimaryDark,
                    unitSuffix = bundle.repairTotal.unit,
                    items = bundle.repairTotal.items.map {
                        "${it.machineName} (${it.repairCount}x)" to it.durationHours.toFloat()
                    }
                )

                HorizontalBarChartCard(
                    title = "Waktu Pengerjaan Teknisi (KYT–Selesai)",
                    selectedTop = uiState.repairTechTop,
                    isLoadingTop = uiState.isLoadingRepairTech,
                    onSelectTop = viewModel::selectRepairTechTop,
                    barColor = SuccessMain,
                    unitSuffix = bundle.repairTechnician.unit,
                    items = bundle.repairTechnician.items.map {
                        "${it.machineName} (${it.repairCount}x)" to it.durationHours.toFloat()
                    }
                )
            }
        }
    }

    if (showExportModal) {
        ExportExcelDialog(
            isExporting = uiState.isExporting,
            errorMessage = uiState.exportError,
            onDismiss = {
                if (!uiState.isExporting) {
                    viewModel.clearExportFeedback()
                    showExportModal = false
                }
            },
            onExport = { start, end ->
                viewModel.exportExcel(start, end)
            }
        )
    }
}

@Composable
private fun TopLimitSelector(
    selectedTop: Int,
    isLoading: Boolean,
    onSelectTop: (Int) -> Unit
) {
    val ext = LocalExtendedColors.current
    var expanded by remember { mutableStateOf(false) }

    Box {
        Surface(
            onClick = { if (!isLoading) expanded = true },
            shape = RoundedCornerShape(8.dp),
            color = MaterialTheme.colorScheme.background,
            border = BorderStroke(1.dp, ext.borderColor)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
            ) {
                if (isLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(12.dp),
                        strokeWidth = 1.5.dp
                    )
                }
                Text(
                    text = "Top $selectedTop",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Icon(
                    imageVector = Icons.Default.ArrowDropDown,
                    contentDescription = "Pilih jumlah Top",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(16.dp)
                )
            }
        }

        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            listOf(5, 10, 20).forEach { limit ->
                DropdownMenuItem(
                    text = {
                        Text(
                            text = "Top $limit",
                            fontWeight = if (limit == selectedTop) FontWeight.SemiBold else FontWeight.Normal,
                            color = if (limit == selectedTop) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.onSurface
                        )
                    },
                    onClick = {
                        expanded = false
                        onSelectTop(limit)
                    }
                )
            }
        }
    }
}

@Composable
private fun ExportExcelDialog(
    isExporting: Boolean,
    errorMessage: String?,
    onDismiss: () -> Unit,
    onExport: (startDate: String?, endDate: String?) -> Unit
) {
    var startDate by remember { mutableStateOf<LocalDate?>(null) }
    var endDate by remember { mutableStateOf<LocalDate?>(null) }
    var pickingStart by remember { mutableStateOf(false) }
    var pickingEnd by remember { mutableStateOf(false) }

    AppDialog(
        title = "Export Laporan Maintenance (.xlsx)",
        onDismiss = onDismiss,
        footer = {
            OutlinedButton(onClick = onDismiss, enabled = !isExporting, shape = RoundedCornerShape(8.dp)) {
                Text("Batal")
            }
            Button(
                onClick = {
                    onExport(
                        startDate?.let(DateTimeUtils::formatApiDate),
                        endDate?.let(DateTimeUtils::formatApiDate)
                    )
                },
                enabled = !isExporting && startDate != null && endDate != null,
                shape = RoundedCornerShape(8.dp)
            ) {
                if (isExporting) {
                    CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp, color = Color.White)
                } else {
                    Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                }
                Spacer(modifier = Modifier.width(6.dp))
                Text("Download Excel")
            }
        }
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if (!errorMessage.isNullOrBlank()) {
                ErrorBanner(message = errorMessage)
            }
            Text(
                "Pilih tanggal mulai dan tanggal akhir laporan (wajib diisi, maks. 366 hari).",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = { pickingStart = true },
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.CalendarToday, contentDescription = null, modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(startDate?.let(DateTimeUtils::formatApiDate) ?: "Tanggal Mulai", style = MaterialTheme.typography.bodySmall)
                }
                OutlinedButton(
                    onClick = { pickingEnd = true },
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.CalendarToday, contentDescription = null, modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(endDate?.let(DateTimeUtils::formatApiDate) ?: "Tanggal Akhir", style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }

    if (pickingStart) {
        AppDatePickerDialog(
            initialDate = startDate ?: DateTimeUtils.defaultDateFrom(),
            onDismiss = { pickingStart = false },
            onDateSelected = { startDate = it }
        )
    }
    if (pickingEnd) {
        AppDatePickerDialog(
            initialDate = endDate ?: DateTimeUtils.todayWib(),
            onDismiss = { pickingEnd = false },
            onDateSelected = { endDate = it }
        )
    }
}

@Composable
private fun HorizontalBarChartCard(
    title: String,
    selectedTop: Int,
    isLoadingTop: Boolean,
    onSelectTop: (Int) -> Unit,
    barColor: Color,
    unitSuffix: String,
    items: List<Pair<String, Float>>,
    subtitleTag: String? = null
) {
    val maxVal = maxOf(1f, items.maxOfOrNull { it.second } ?: 1f)

    SectionCard(
        title = title,
        headerAction = {
            TopLimitSelector(
                selectedTop = selectedTop,
                isLoading = isLoadingTop,
                onSelectTop = onSelectTop
            )
        }
    ) {
        if (!subtitleTag.isNullOrBlank()) {
            Box(modifier = Modifier.padding(bottom = 10.dp)) {
                AppTag(text = subtitleTag)
            }
        }
        if (items.isEmpty()) {
            EmptyStateBox(
                icon = Icons.Default.BarChart,
                title = "Belum ada data",
                subtitle = "Tidak ada data pada periode terpilih."
            )
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                items.forEach { (label, value) ->
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier.weight(1f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            val formattedValue = if (value % 1f == 0f) {
                                value.toInt().toString()
                            } else {
                                String.format(Locale.US, "%.2f", value)
                            }
                            Text(
                                text = "$formattedValue $unitSuffix",
                                style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Canvas(modifier = Modifier.fillMaxWidth().height(12.dp)) {
                            drawRoundRect(
                                color = barColor.copy(alpha = 0.14f),
                                size = size,
                                cornerRadius = CornerRadius(4.dp.toPx())
                            )
                            val ratio = (value / maxVal).coerceIn(0f, 1f)
                            drawRoundRect(
                                color = barColor,
                                size = Size(size.width * ratio, size.height),
                                cornerRadius = CornerRadius(4.dp.toPx())
                            )
                        }
                    }
                }
            }
        }
    }
}