package com.example.myapplication.feature.workflow.ui.tracking

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.myapplication.app.navigation.AppNavKey
import com.example.myapplication.core.common.DateTimeUtils
import com.example.myapplication.core.common.UserRoles
import com.example.myapplication.core.ui.components.AppDialog
import com.example.myapplication.core.ui.components.AppTag
import com.example.myapplication.core.ui.components.ErrorBanner
import com.example.myapplication.core.ui.components.LoadingStateBox
import com.example.myapplication.core.ui.components.StatusBadge
import com.example.myapplication.core.ui.theme.LocalExtendedColors
import com.example.myapplication.feature.workflow.data.DamageReportTrackingDetailResponse
import com.example.myapplication.feature.workflow.data.DamageReportTrackingSummaryResponse
import com.example.myapplication.feature.workflow.data.TrackingEventResponse

@Composable
fun TrackingDetailDialog(
    reportId: Int,
    summary: DamageReportTrackingSummaryResponse?,
    detail: DamageReportTrackingDetailResponse?,
    isLoading: Boolean,
    errorMessage: String?,
    currentUserId: Int,
    currentUserRole: String,
    onNavigate: (AppNavKey) -> Unit,
    onRetry: (() -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val ext = LocalExtendedColors.current
    val report = detail?.report ?: summary
    val timeline = detail?.timeline.orEmpty()
    val stageMeta = remember(report?.currentStage) {
        TrackingCatalog.getStageMeta(report?.currentStage ?: "MenungguValidasi")
    }
    val actionLink = remember(report, currentUserRole) {
        report?.let { TrackingCatalog.resolveTrackingAction(it, currentUserRole) }
    }

    AppDialog(
        title = "#$reportId · ${report?.machineName ?: "Detail Pelacakan Kasus"}",
        onDismiss = onDismiss,
        footer = {
            if (actionLink != null) {
                Button(
                    onClick = {
                        onDismiss()
                        onNavigate(actionLink.route)
                    },
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("${actionLink.label} Sekarang")
                }
            }
            OutlinedButton(
                onClick = onDismiss,
                shape = RoundedCornerShape(8.dp)
            ) {
                Text("Tutup")
            }
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (!errorMessage.isNullOrBlank() && report == null) {
                ErrorBanner(message = errorMessage, onRetry = onRetry)
            } else if (report != null) {
                // Bagian 1: Status Saat Ini & Stepper 5 Tahap
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Status Saat Ini",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = report.currentStageLabel,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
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
                            if (!report.isClosed && !report.machineStatus.isNullOrBlank()) {
                                StatusBadge(status = report.machineStatus)
                            }
                        }
                    }

                    TrackingProgressBar(
                        currentStage = report.currentStage,
                        stepNumber = report.stepNumber,
                        showLabels = true
                    )

                    if (!report.waitingForRole.isNullOrBlank()) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.background,
                            border = BorderStroke(1.dp, ext.borderColor),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Schedule,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "Menunggu tindakan dari:",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = UserRoles.displayLabel(report.waitingForRole),
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }

                HorizontalDivider(thickness = 1.dp, color = ext.borderColor)

                // Bagian 2: Informasi Kasus
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Informasi Kasus",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        KeyValueBlock(
                            label = "Unit Bisnis / Lini",
                            value = "${report.departmentName} · ${report.lineName}",
                            modifier = Modifier.weight(1f)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Pelapor",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = report.reportedByName,
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Medium
                                )
                                if (report.reportedById == currentUserId) {
                                    AppTag(text = "Anda", primary = true)
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        KeyValueBlock(
                            label = "Waktu Laporan",
                            value = DateTimeUtils.formatDateTimeWib(report.reportedAt),
                            tabularNums = true,
                            modifier = Modifier.weight(1f)
                        )
                        KeyValueBlock(
                            label = "Rencana Jadwal",
                            value = report.scheduleDate?.let { DateTimeUtils.formatDateWib(it) }
                                ?: "Belum dijadwalkan",
                            tabularNums = true,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        KeyValueBlock(
                            label = "Waktu Selesai",
                            value = report.repairCompletionTime?.let { DateTimeUtils.formatDateTimeWib(it) }
                                ?: "-",
                            tabularNums = true,
                            modifier = Modifier.weight(1f)
                        )
                        KeyValueBlock(
                            label = "Progres Tahapan",
                            value = "Tahap ${report.stepNumber} dari ${report.totalSteps}",
                            tabularNums = true,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    KeyValueBlock(
                        label = "Deskripsi Kerusakan",
                        value = report.description,
                        secondaryColor = true
                    )
                }

                HorizontalDivider(thickness = 1.dp, color = ext.borderColor)

                // Bagian 3: Riwayat & Jejak Proses (Audit Timeline)
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Riwayat & Jejak Proses",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold
                        )
                        if (isLoading && detail != null) {
                            CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp)
                        }
                    }

                    when {
                        isLoading && detail == null -> {
                            LoadingStateBox("Memuat riwayat pelacakan...")
                        }
                        !errorMessage.isNullOrBlank() && detail == null -> {
                            ErrorBanner(message = errorMessage, onRetry = onRetry)
                        }
                        timeline.isEmpty() -> {
                            Text(
                                text = "Belum ada riwayat kejadian tercatat.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        else -> {
                            Column {
                                timeline.forEachIndexed { index, event ->
                                    TimelineAuditItem(
                                        event = event,
                                        isLast = index == timeline.lastIndex
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun KeyValueBlock(
    label: String,
    value: String,
    tabularNums: Boolean = false,
    secondaryColor: Boolean = false,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = value,
            style = if (tabularNums) {
                MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum")
            } else {
                MaterialTheme.typography.bodySmall
            },
            color = if (secondaryColor) MaterialTheme.colorScheme.onSurfaceVariant
            else MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun TimelineAuditItem(
    event: TrackingEventResponse,
    isLast: Boolean
) {
    val ext = LocalExtendedColors.current
    val (dotBg, dotBorder, dotIconColor, dotIcon) = when (event.state) {
        "Done" -> Quadruple(
            ext.successBgSubtle,
            ext.successTextEmphasis,
            ext.successTextEmphasis,
            Icons.Default.Check
        )
        "Rejected" -> Quadruple(
            ext.dangerBgSubtle,
            MaterialTheme.colorScheme.error,
            ext.dangerTextEmphasis,
            Icons.Default.Close
        )
        else -> Quadruple(
            ext.warningBgSubtle,
            ext.warningTextEmphasis,
            ext.warningTextEmphasis,
            Icons.Default.Schedule
        )
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.fillMaxHeight()
        ) {
            Box(
                modifier = Modifier
                    .size(22.dp)
                    .clip(CircleShape)
                    .background(dotBg)
                    .border(1.5.dp, dotBorder, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = dotIcon,
                    contentDescription = null,
                    tint = dotIconColor,
                    modifier = Modifier.size(12.dp)
                )
            }
            if (!isLast) {
                Box(
                    modifier = Modifier
                        .width(2.dp)
                        .weight(1f)
                        .background(ext.borderColor)
                )
            }
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .padding(bottom = if (isLast) 0.dp else 14.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Text(
                text = event.title,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )

            Text(
                text = when {
                    !event.occurredAt.isNullOrBlank() -> DateTimeUtils.formatDateTimeWib(event.occurredAt)
                    event.state == "Waiting" -> "Sedang berlangsung"
                    else -> "Waktu tidak tercatat"
                },
                fontSize = 11.sp,
                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (!event.actorName.isNullOrBlank() || !event.actorRole.isNullOrBlank()) {
                val actorText = buildString {
                    if (!event.actorName.isNullOrBlank()) {
                        append(event.actorName)
                    }
                    if (!event.actorRole.isNullOrBlank()) {
                        append(if (isNotEmpty()) " · " else "PIC: ")
                        append(UserRoles.displayLabel(event.actorRole))
                    }
                }
                Text(
                    text = actorText,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (!event.notes.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.background,
                    border = BorderStroke(1.dp, ext.borderColor),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 3.dp)
                ) {
                    Text(
                        text = event.notes,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                    )
                }
            }
        }
    }
}

private data class Quadruple<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)