package com.example.myapplication.ui.model

import com.example.myapplication.core.common.UserRoles

enum class AppRoute(val section: String, val title: String) {
    Login("Auth", "Sign In"),
    Register("Auth", "Sign Up"),
    Home("Workspace", "Home"),
    Dashboard("Analitik", "Dashboard"),
    Notifications("Komunikasi", "Notifikasi"),
    BusinessUnits("Administrasi", "Unit Bisnis"),
    ProductionLines("Administrasi", "Lini Produksi"),
    Machines("Administrasi", "Mesin"),
    Users("Administrasi", "Manajemen User"),
    VerifyUsers("Administrasi", "Verifikasi Pengguna"),
    ReportDamage("Produksi", "Lapor Kerusakan"),
    RepairSchedules("Produksi", "Mesin Rusak"),
    PendingApprovals("Maintenance", "Jadwal Perbaikan"),
    KytReviews("Maintenance", "Dokumen KYT"),
    CompletedRepairs("Maintenance", "Log Perbaikan")
}

object RolePermissions {
    fun canViewDashboard(role: String?): Boolean =
        !role.isNullOrBlank() && role != UserRoles.SUPER_ADMIN

    fun canManageMasterData(role: String?): Boolean =
        role == UserRoles.SUPER_ADMIN || role == UserRoles.ADMIN

    fun canManageUsers(role: String?): Boolean =
        role == UserRoles.SUPER_ADMIN

    fun canViewTechnicians(role: String?): Boolean =
        role == UserRoles.SUPER_ADMIN ||
                role == UserRoles.ADMIN ||
                role == UserRoles.LEADER_MAINTENANCE ||
                role == UserRoles.MANAGER_MAINTENANCE

    fun canReportDamage(role: String?): Boolean =
        role == UserRoles.LEADER_PRODUCTION

    fun canViewDamageReports(role: String?): Boolean =
        role == UserRoles.LEADER_PRODUCTION ||
                role == UserRoles.MANAGER_PRODUCTION ||
                role == UserRoles.LEADER_MAINTENANCE ||
                role == UserRoles.MANAGER_MAINTENANCE

    fun canManageRepairSchedules(role: String?): Boolean =
        role == UserRoles.MANAGER_PRODUCTION

    fun canApproveRepairSchedules(role: String?): Boolean =
        role == UserRoles.LEADER_MAINTENANCE

    fun canViewKytAndLogs(role: String?): Boolean =
        role == UserRoles.LEADER_MAINTENANCE ||
                role == UserRoles.MANAGER_MAINTENANCE

    fun canCreateOrEditKyt(role: String?): Boolean =
        role == UserRoles.LEADER_MAINTENANCE

    fun canReviewKyt(role: String?): Boolean =
        role == UserRoles.MANAGER_MAINTENANCE

    fun canCompleteRepair(role: String?): Boolean =
        role == UserRoles.LEADER_MAINTENANCE

    fun canExportMaintenanceExcel(role: String?): Boolean =
        role == UserRoles.MANAGER_MAINTENANCE

    fun isRouteAllowed(route: AppRoute, role: String?): Boolean {
        if (role.isNullOrBlank()) return route == AppRoute.Login || route == AppRoute.Register
        return when (route) {
            AppRoute.Login, AppRoute.Register -> false
            AppRoute.Home, AppRoute.Notifications -> true
            AppRoute.Dashboard -> canViewDashboard(role)
            AppRoute.BusinessUnits, AppRoute.ProductionLines, AppRoute.Machines -> canManageMasterData(role)
            AppRoute.Users -> canViewTechnicians(role)
            AppRoute.VerifyUsers -> canManageUsers(role)
            AppRoute.ReportDamage -> canReportDamage(role)
            AppRoute.RepairSchedules -> canViewDamageReports(role)
            AppRoute.PendingApprovals -> canViewDamageReports(role)
            AppRoute.KytReviews, AppRoute.CompletedRepairs -> canViewKytAndLogs(role)
        }
    }
}