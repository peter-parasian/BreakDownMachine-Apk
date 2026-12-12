package com.example.myapplication.feature.workflow.ui.tracking

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Assignment
import androidx.compose.material.icons.filled.AssignmentTurnedIn
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.EventAvailable
import androidx.compose.material.icons.filled.EventBusy
import androidx.compose.material.icons.filled.HourglassEmpty
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.myapplication.app.navigation.AppNavKey
import com.example.myapplication.core.ui.components.Tone
import com.example.myapplication.feature.workflow.data.DamageReportTrackingSummaryResponse

data class TrackingStageMeta(
    val value: String,
    val shortLabel: String,
    val tone: Tone,
    val icon: ImageVector,
    val isRejected: Boolean = false
)

data class TrackingMacroStep(
    val step: Int,
    val label: String
)

data class TrackingActionLink(
    val route: AppNavKey,
    val label: String
)

object TrackingCatalog {
    val stageOptions: List<TrackingStageMeta> = listOf(
        TrackingStageMeta(
            value = "MenungguValidasi",
            shortLabel = "Menunggu Validasi",
            tone = Tone.Warning,
            icon = Icons.Default.HourglassEmpty
        ),
        TrackingStageMeta(
            value = "Ditolak",
            shortLabel = "Laporan Ditolak",
            tone = Tone.Danger,
            icon = Icons.Default.Cancel,
            isRejected = true
        ),
        TrackingStageMeta(
            value = "MenungguPenjadwalanUlang",
            shortLabel = "Jadwalkan Ulang",
            tone = Tone.Warning,
            icon = Icons.Default.EventBusy
        ),
        TrackingStageMeta(
            value = "MenungguPersetujuanJadwal",
            shortLabel = "Persetujuan Jadwal",
            tone = Tone.Primary,
            icon = Icons.Default.EventAvailable
        ),
        TrackingStageMeta(
            value = "MenungguKyt",
            shortLabel = "Pengisian KYT",
            tone = Tone.Primary,
            icon = Icons.Default.Assignment
        ),
        TrackingStageMeta(
            value = "MenungguReviewKyt",
            shortLabel = "Review KYT",
            tone = Tone.Primary,
            icon = Icons.Default.AssignmentTurnedIn
        ),
        TrackingStageMeta(
            value = "KytDitolak",
            shortLabel = "KYT Ditolak",
            tone = Tone.Danger,
            icon = Icons.Default.WarningAmber,
            isRejected = true
        ),
        TrackingStageMeta(
            value = "SedangDiperbaiki",
            shortLabel = "Sedang Diperbaiki",
            tone = Tone.Primary,
            icon = Icons.Default.Build
        ),
        TrackingStageMeta(
            value = "Selesai",
            shortLabel = "Selesai",
            tone = Tone.Success,
            icon = Icons.Default.CheckCircle
        )
    )

    private val stageMap: Map<String, TrackingStageMeta> =
        stageOptions.associateBy { it.value }

    val macroSteps: List<TrackingMacroStep> = listOf(
        TrackingMacroStep(1, "Laporan & Validasi"),
        TrackingMacroStep(2, "Penjadwalan"),
        TrackingMacroStep(3, "Dokumen KYT"),
        TrackingMacroStep(4, "Perbaikan"),
        TrackingMacroStep(5, "Selesai")
    )

    fun getStageMeta(stage: String): TrackingStageMeta =
        stageMap[stage] ?: TrackingStageMeta(
            value = stage,
            shortLabel = stage,
            tone = Tone.Primary,
            icon = Icons.Default.Info
        )

    fun resolveTrackingAction(
        item: DamageReportTrackingSummaryResponse,
        currentUserRole: String?
    ): TrackingActionLink? {
        if (currentUserRole.isNullOrBlank() || item.isClosed || item.waitingForRole != currentUserRole) {
            return null
        }

        return when (item.currentStage) {
            "MenungguValidasi", "MenungguPenjadwalanUlang" ->
                TrackingActionLink(AppNavKey.RepairSchedules, "Jadwalkan")
            "MenungguPersetujuanJadwal", "MenungguKyt", "KytDitolak" ->
                TrackingActionLink(AppNavKey.PendingApprovals, "Proses KYT")
            "MenungguReviewKyt" ->
                TrackingActionLink(AppNavKey.KytReviews, "Review KYT")
            "SedangDiperbaiki" ->
                TrackingActionLink(AppNavKey.CompletedRepairs, "Selesaikan")
            else -> null
        }
    }
}