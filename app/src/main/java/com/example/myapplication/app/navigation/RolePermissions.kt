package com.example.myapplication.app.navigation

import com.example.myapplication.core.common.UserRoles

object RolePermissions {
    fun isAdminRole(role: String?): Boolean =
        role == UserRoles.SUPER_ADMIN || role == UserRoles.ADMIN

    fun canViewDashboard(role: String?): Boolean =
        !role.isNullOrBlank() && !isAdminRole(role)

    fun canViewNotifications(role: String?): Boolean =
        !role.isNullOrBlank() && !isAdminRole(role)

    fun canManageMasterData(role: String?): Boolean =
        isAdminRole(role)

    fun canManageUsers(role: String?): Boolean =
        role == UserRoles.SUPER_ADMIN

    fun canReportDamage(role: String?): Boolean =
        role == UserRoles.LEADER_PRODUCTION

    fun canManageRepairSchedules(role: String?): Boolean =
        role == UserRoles.MANAGER_PRODUCTION

    fun canApproveRepairSchedules(role: String?): Boolean =
        role == UserRoles.LEADER_MAINTENANCE

    fun canCompleteRepair(role: String?): Boolean =
        role == UserRoles.LEADER_MAINTENANCE

    fun canReviewKyt(role: String?): Boolean =
        role == UserRoles.MANAGER_MAINTENANCE

    fun canViewTracking(role: String?): Boolean =
        role == UserRoles.LEADER_PRODUCTION ||
                role == UserRoles.MANAGER_PRODUCTION ||
                role == UserRoles.LEADER_MAINTENANCE ||
                role == UserRoles.MANAGER_MAINTENANCE

    fun canExportMaintenanceExcel(role: String?): Boolean =
        role == UserRoles.MANAGER_MAINTENANCE

    fun isRouteAllowed(route: AppNavKey, role: String?): Boolean {
        if (role.isNullOrBlank()) return route == AppNavKey.Login || route == AppNavKey.Register
        return when (route) {
            AppNavKey.Login, AppNavKey.Register -> false
            AppNavKey.Home -> true
            AppNavKey.Dashboard -> canViewDashboard(role)
            AppNavKey.Notifications -> canViewNotifications(role)
            AppNavKey.BusinessUnits, AppNavKey.ProductionLines, AppNavKey.Machines ->
                canManageMasterData(role)
            AppNavKey.Users, AppNavKey.VerifyUsers -> canManageUsers(role)
            AppNavKey.ReportDamage -> canReportDamage(role)
            AppNavKey.RepairSchedules -> canManageRepairSchedules(role)
            AppNavKey.PendingApprovals -> canApproveRepairSchedules(role)
            AppNavKey.CompletedRepairs -> canCompleteRepair(role)
            AppNavKey.KytReviews -> canReviewKyt(role)
            AppNavKey.Tracking -> canViewTracking(role)
        }
    }

    fun resolveNotificationTarget(
        type: String,
        referenceType: String,
        userRole: String
    ): AppNavKey? {
        if (type.equals("RepairCompleted", ignoreCase = true)) return null

        val target = when {
            referenceType.equals("DamageReport", ignoreCase = true) -> when (userRole) {
                UserRoles.MANAGER_PRODUCTION -> AppNavKey.RepairSchedules
                UserRoles.LEADER_PRODUCTION -> AppNavKey.ReportDamage
                UserRoles.LEADER_MAINTENANCE -> AppNavKey.CompletedRepairs
                else -> null
            }
            referenceType.equals("RepairSchedule", ignoreCase = true) -> when (userRole) {
                UserRoles.LEADER_MAINTENANCE -> AppNavKey.PendingApprovals
                UserRoles.MANAGER_PRODUCTION -> AppNavKey.RepairSchedules
                else -> null
            }
            referenceType.equals("KytReport", ignoreCase = true) -> when (userRole) {
                UserRoles.MANAGER_MAINTENANCE -> AppNavKey.KytReviews
                UserRoles.LEADER_MAINTENANCE ->
                    if (type.equals("KytReportApproved", ignoreCase = true)) {
                        AppNavKey.CompletedRepairs
                    } else {
                        AppNavKey.PendingApprovals
                    }
                else -> null
            }
            else -> null
        }

        return target?.takeIf { isRouteAllowed(it, userRole) }
    }
}