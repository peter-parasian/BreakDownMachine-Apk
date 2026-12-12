package com.example.myapplication.app.navigation

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

@Serializable
sealed interface AppNavKey : NavKey {
    val section: String
    val title: String

    @Serializable
    data object Login : AppNavKey {
        override val section: String = "Auth"
        override val title: String = "Sign In"
    }

    @Serializable
    data object Register : AppNavKey {
        override val section: String = "Auth"
        override val title: String = "Sign Up"
    }

    @Serializable
    data object Home : AppNavKey {
        override val section: String = "Workspace"
        override val title: String = "Home"
    }

    @Serializable
    data object Dashboard : AppNavKey {
        override val section: String = "Analitik"
        override val title: String = "Dashboard"
    }

    @Serializable
    data object Notifications : AppNavKey {
        override val section: String = "Komunikasi"
        override val title: String = "Notifikasi"
    }

    @Serializable
    data object BusinessUnits : AppNavKey {
        override val section: String = "Administrasi"
        override val title: String = "Unit Bisnis"
    }

    @Serializable
    data object ProductionLines : AppNavKey {
        override val section: String = "Administrasi"
        override val title: String = "Lini Produksi"
    }

    @Serializable
    data object Machines : AppNavKey {
        override val section: String = "Administrasi"
        override val title: String = "Mesin"
    }

    @Serializable
    data object Users : AppNavKey {
        override val section: String = "Administrasi"
        override val title: String = "Manajemen User"
    }

    @Serializable
    data object VerifyUsers : AppNavKey {
        override val section: String = "Administrasi"
        override val title: String = "Verifikasi Pengguna"
    }

    @Serializable
    data object ReportDamage : AppNavKey {
        override val section: String = "Produksi"
        override val title: String = "Lapor Kerusakan"
    }

    @Serializable
    data object RepairSchedules : AppNavKey {
        override val section: String = "Produksi"
        override val title: String = "Mesin Rusak"
    }

    @Serializable
    data object PendingApprovals : AppNavKey {
        override val section: String = "Maintenance"
        override val title: String = "Jadwal Perbaikan"
    }

    @Serializable
    data object KytReviews : AppNavKey {
        override val section: String = "Maintenance"
        override val title: String = "Persetujuan KYT"
    }

    @Serializable
    data object CompletedRepairs : AppNavKey {
        override val section: String = "Maintenance"
        override val title: String = "Perbaikan Selesai"
    }

    @Serializable
    data object Tracking : AppNavKey {
        override val section: String = "Operasional"
        override val title: String = "Pelacakan Kasus"
    }
}