package com.example.myapplication.app.navigation

import com.example.myapplication.core.common.UserRoles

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

    fun isRouteAllowed(route: AppNavKey, role: String?): Boolean {
        if (role.isNullOrBlank()) return route == AppNavKey.Login || route == AppNavKey.Register
        return when (route) {
            AppNavKey.Login, AppNavKey.Register -> false
            AppNavKey.Home, AppNavKey.Notifications -> true
            AppNavKey.Dashboard -> canViewDashboard(role)
            AppNavKey.BusinessUnits, AppNavKey.ProductionLines, AppNavKey.Machines -> canManageMasterData(role)
            AppNavKey.Users -> canViewTechnicians(role)
            AppNavKey.VerifyUsers -> canManageUsers(role)
            AppNavKey.ReportDamage -> canReportDamage(role)
            AppNavKey.RepairSchedules -> canViewDamageReports(role)
            AppNavKey.PendingApprovals -> canViewDamageReports(role)
            AppNavKey.KytReviews, AppNavKey.CompletedRepairs -> canViewKytAndLogs(role)
        }
    }

    fun resolveNotificationTarget(
        type: String,
        referenceType: String,
        userRole: String
    ): AppNavKey? {
        val candidates = when {
            type.equals("RepairCompleted", ignoreCase = true) ->
                listOf(AppNavKey.CompletedRepairs, AppNavKey.RepairSchedules)
            referenceType.equals("DamageReport", ignoreCase = true) ->
                listOf(AppNavKey.RepairSchedules, AppNavKey.ReportDamage)
            referenceType.equals("RepairSchedule", ignoreCase = true) ->
                listOf(AppNavKey.PendingApprovals, AppNavKey.RepairSchedules)
            referenceType.equals("KytReport", ignoreCase = true) ->
                listOf(AppNavKey.KytReviews, AppNavKey.PendingApprovals)
            else -> emptyList()
        }
        return candidates.firstOrNull { isRouteAllowed(it, userRole) }
    }
}