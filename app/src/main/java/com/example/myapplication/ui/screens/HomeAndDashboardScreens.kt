package com.example.myapplication.ui.screens

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.myapplication.core.common.DashboardPeriod
import com.example.myapplication.core.common.DateTimeUtils
import com.example.myapplication.core.common.MachineStatuses
import com.example.myapplication.core.common.UserRoles
import com.example.myapplication.core.ui.components.*
import com.example.myapplication.core.ui.theme.*
import com.example.myapplication.data.dto.UserResponse
import com.example.myapplication.ui.state.DashboardViewModel
import kotlinx.coroutines.delay
import java.time.LocalDate
import java.util.Locale

private data class HeroSlide(
    val title: String,
    val tag: String,
    val desc: String,
    val startColor: Color,
    val endColor: Color,
    val icon: ImageVector
)

@Composable
fun HomeScreen(
    user: UserResponse,
    contentPadding: PaddingValues
) {
    val slides = remember {
        listOf(
            HeroSlide(
                "Fasilitas Produksi Modern",
                "Smart Manufacturing",
                "Teknologi manufaktur terdepan dengan standar kualitas internasional untuk menghasilkan produk berkualitas tinggi.",
                Color(0xFF1E3A8A), Color(0xFF0F172A), Icons.Default.Factory
            ),
            HeroSlide(
                "Tim Maintenance Profesional",
                "24/7 Technical Support",
                "Tim teknisi berpengalaman yang siap melakukan perawatan dan perbaikan mesin dengan respons cepat 24/7.",
                Color(0xFF0F766E), Color(0xFF0F172A), Icons.Default.Engineering
            ),
            HeroSlide(
                "Quality Control",
                "Zero-Defect Standard",
                "Sistem kontrol kualitas yang ketat untuk memastikan setiap produk memenuhi standar kualitas terbaik.",
                Color(0xFF3730A3), Color(0xFF111827), Icons.Default.VerifiedUser
            ),
            HeroSlide(
                "Smart Factory Technology",
                "Industry 4.0",
                "Implementasi teknologi Industry 4.0 dengan sistem monitoring dan reporting otomatis untuk efisiensi maksimal.",
                Color(0xFF1D4ED8), Color(0xFF1E293B), Icons.Default.Memory
            )
        )
    }

    var activeSlide by remember { mutableIntStateOf(0) }

    LaunchedEffect(Unit) {
        while (true) {
            delay(4500L)
            activeSlide = (activeSlide + 1) % slides.size
        }
    }

    val current = slides[activeSlide]
    val ext = LocalExtendedColors.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(contentPadding)
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        PageHeader(
            title = "Selamat datang, ${user.name.substringBefore(" ")}",
            subtitle = buildString {
                append(UserRoles.displayLabel(user.role))
                if (!user.departmentName.isNullOrBlank()) append(" · ${user.departmentName}")
                if (!user.lineName.isNullOrBlank()) append(" · ${user.lineName}")
            }
        ) {
            AppTag(text = UserRoles.displayLabel(user.role), primary = true)
        }

        Surface(
            shape = RoundedCornerShape(10.dp),
            border = BorderStroke(1.dp, ext.borderColor),
            shadowElevation = 1.dp,
            modifier = Modifier
                .fillMaxWidth()
                .height(220.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Brush.linearGradient(listOf(current.startColor, current.endColor)))
            ) {
                Icon(
                    imageVector = current.icon,
                    contentDescription = null,
                    tint = Color.White.copy(alpha = 0.12f),
                    modifier = Modifier
                        .size(160.dp)
                        .align(Alignment.TopEnd)
                        .offset(x = 20.dp, y = (-10).dp)
                )

                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(start = 18.dp, end = 18.dp, bottom = 36.dp)
                ) {
                    Surface(shape = CircleShape, color = MaterialTheme.colorScheme.primary) {
                        Text(
                            text = current.tag,
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(text = current.title, style = MaterialTheme.typography.titleMedium, color = Color.White)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = current.desc,
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.85f),
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Surface(
                    onClick = { activeSlide = (activeSlide - 1 + slides.size) % slides.size },
                    shape = CircleShape,
                    color = Color(0xFF0F172A).copy(alpha = 0.55f),
                    modifier = Modifier.align(Alignment.CenterStart).padding(start = 10.dp).size(30.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Default.ChevronLeft, contentDescription = "Sebelumnya", tint = Color.White, modifier = Modifier.size(18.dp))
                    }
                }
                Surface(
                    onClick = { activeSlide = (activeSlide + 1) % slides.size },
                    shape = CircleShape,
                    color = Color(0xFF0F172A).copy(alpha = 0.55f),
                    modifier = Modifier.align(Alignment.CenterEnd).padding(end = 10.dp).size(30.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Default.ChevronRight, contentDescription = "Selanjutnya", tint = Color.White, modifier = Modifier.size(18.dp))
                    }
                }

                Row(
                    modifier = Modifier.align(Alignment.BottomEnd).padding(end = 16.dp, bottom = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    slides.forEachIndexed { idx, _ ->
                        val isSelected = idx == activeSlide
                        Box(
                            modifier = Modifier
                                .height(7.dp)
                                .width(if (isSelected) 18.dp else 7.dp)
                                .clip(CircleShape)
                                .background(if (isSelected) Color.White else Color.White.copy(alpha = 0.45f))
                                .clickable { activeSlide = idx }
                        )
                    }
                }
            }
        }

        val infoCards = listOf(
            Triple(Icons.Default.PrecisionManufacturing, "Sistem Pelaporan", "Laporkan kerusakan mesin dengan mudah dan cepat melalui sistem digital terintegrasi."),
            Triple(Icons.Default.Schedule, "Respons Cepat", "Tim maintenance siap memberikan respons perbaikan terstruktur sesuai jadwal."),
            Triple(Icons.Default.ShowChart, "Monitoring Real-time", "Pantau status perbaikan, MTTR, dan jadwal maintenance secara real-time.")
        )
        infoCards.forEach { (icon, title, desc) ->
            SectionCard {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    AppIconBox(icon = icon, tone = Tone.Primary, size = 34.dp)
                    Column(modifier = Modifier.weight(1f)) {
                        Text(title, style = MaterialTheme.typography.titleSmall)
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(desc, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    viewModel: DashboardViewModel,
    canExportExcel: Boolean,
    snackbarHostState: SnackbarHostState,
    contentPadding: PaddingValues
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

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AppDropdownField(
                    selectedValue = uiState.selectedPeriod.label,
                    options = DashboardPeriod.entries.map { it.label },
                    onSelect = { label ->
                        DashboardPeriod.entries.firstOrNull { it.label == label }?.let(viewModel::selectPeriod)
                    },
                    modifier = Modifier.weight(1f)
                )
                AppSegmentedControl(
                    options = listOf("Top 5", "Top 10", "Top 20"),
                    selectedIndex = when (uiState.topLimit) {
                        5 -> 0
                        20 -> 2
                        else -> 1
                    },
                    onSelect = { idx ->
                        viewModel.selectTopLimit(
                            when (idx) {
                                0 -> 5
                                2 -> 20
                                else -> 10
                            }
                        )
                    }
                )
            }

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
                        (statusMap[MachineStatuses.PENDING] ?: 0)
                val inspectionOrRepairCount = (statusMap[MachineStatuses.PEMERIKSAAN] ?: 0) +
                        (statusMap[MachineStatuses.PERBAIKAN] ?: 0)

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    KpiCard("Total Mesin", totalMachines, Icons.Default.Storage, Tone.Primary, Modifier.weight(1f))
                    KpiCard("Operasional", operationalCount, Icons.Default.CheckCircle, Tone.Success, Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    KpiCard("Rusak / Pending", brokenOrPendingCount, Icons.Default.Warning, Tone.Danger, Modifier.weight(1f))
                    KpiCard("Periksa / Perbaikan", inspectionOrRepairCount, Icons.Default.Handyman, Tone.Warning, Modifier.weight(1f))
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
                        modifier = Modifier.fillMaxWidth().height(170.dp),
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
                    badgeText = "Total ${bundle.breakdownByLine.total} · Top ${bundle.breakdownByLine.top}",
                    barColor = WarningMain,
                    unitSuffix = "kasus",
                    items = bundle.breakdownByLine.items.map {
                        "${it.lineName} (${it.departmentName})" to it.count.toFloat()
                    }
                )

                HorizontalBarChartCard(
                    title = "Total Waktu Perbaikan (Lapor–Selesai)",
                    badgeText = "Top ${bundle.repairTotal.top}",
                    barColor = BluePrimaryDark,
                    unitSuffix = bundle.repairTotal.unit,
                    items = bundle.repairTotal.items.map {
                        "${it.machineName} (${it.repairCount}x)" to it.durationHours.toFloat()
                    }
                )

                HorizontalBarChartCard(
                    title = "Waktu Pengerjaan Teknisi (KYT–Selesai)",
                    badgeText = "Top ${bundle.repairTechnician.top}",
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
private fun ExportExcelDialog(
    isExporting: Boolean,
    errorMessage: String?,
    onDismiss: () -> Unit,
    onExport: (startDate: String?, endDate: String?) -> Unit
) {
    var startDate by remember { mutableStateOf<LocalDate?>(DateTimeUtils.defaultDateFrom()) }
    var endDate by remember { mutableStateOf<LocalDate?>(DateTimeUtils.todayWib()) }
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
                enabled = !isExporting,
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
                "Pilih rentang tanggal laporan (opsional, maks. 366 hari). Kosongkan untuk mengekspor seluruh data departemen Anda.",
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
                    Text(startDate?.let(DateTimeUtils::formatApiDate) ?: "Mulai: Semua", style = MaterialTheme.typography.bodySmall)
                }
                OutlinedButton(
                    onClick = { pickingEnd = true },
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.CalendarToday, contentDescription = null, modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(endDate?.let(DateTimeUtils::formatApiDate) ?: "Akhir: Semua", style = MaterialTheme.typography.bodySmall)
                }
            }
            if (startDate != null || endDate != null) {
                TextButton(
                    onClick = { startDate = null; endDate = null },
                    contentPadding = PaddingValues(0.dp)
                ) {
                    Text("Reset (Ekspor semua tanggal)", style = MaterialTheme.typography.labelMedium)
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
    badgeText: String,
    barColor: Color,
    unitSuffix: String,
    items: List<Pair<String, Float>>
) {
    val maxVal = maxOf(1f, items.maxOfOrNull { it.second } ?: 1f)

    SectionCard(
        title = title,
        headerAction = { AppTag(text = badgeText) }
    ) {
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