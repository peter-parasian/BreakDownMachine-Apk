package com.example.myapplication

import com.example.myapplication.app.navigation.AppNavKey
import com.example.myapplication.app.navigation.RolePermissions
import com.example.myapplication.core.common.DateTimeUtils
import com.example.myapplication.core.common.UserRoles
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneOffset

class DateTimeAndRolePermissionsTest {

    @Test
    fun `parseInstant handles Z, offset, and SQL datetime2 without suffix as UTC`() {
        val zulu = DateTimeUtils.parseInstant("2026-12-01T08:15:00Z")
        val noSuffix = DateTimeUtils.parseInstant("2026-12-01T08:15:00.1234567")
        val wibOffset = DateTimeUtils.parseInstant("2026-12-01T15:15:00+07:00")

        assertNotNull(zulu)
        assertNotNull(noSuffix)
        assertNotNull(wibOffset)
        assertEquals(zulu, wibOffset)
        assertEquals(8, noSuffix!!.atOffset(ZoneOffset.UTC).hour)
        assertEquals(15, noSuffix.atOffset(ZoneOffset.ofHours(7)).hour)
    }

    @Test
    fun `buildScheduleDateUtcIso converts WIB schedule to UTC ISO`() {
        val iso = DateTimeUtils.buildScheduleDateUtcIso(
            date = LocalDate.of(2026, 12, 2),
            time = LocalTime.of(9, 30)
        )
        assertEquals("2026-12-02T02:30:00Z", iso)
    }

    @Test
    fun `rolePermissions match dotnet authorization policies`() {
        // SuperAdmin & Admin
        assertFalse(RolePermissions.isRouteAllowed(AppNavKey.Dashboard, UserRoles.SUPER_ADMIN))
        assertFalse(RolePermissions.canViewDashboard(UserRoles.SUPER_ADMIN))
        assertTrue(RolePermissions.isRouteAllowed(AppNavKey.Dashboard, UserRoles.ADMIN))
        assertTrue(RolePermissions.isRouteAllowed(AppNavKey.Dashboard, UserRoles.LEADER_PRODUCTION))
        assertTrue(RolePermissions.isRouteAllowed(AppNavKey.VerifyUsers, UserRoles.SUPER_ADMIN))
        assertFalse(RolePermissions.isRouteAllowed(AppNavKey.VerifyUsers, UserRoles.ADMIN))
        assertTrue(RolePermissions.canViewTechnicians(UserRoles.ADMIN))
        assertFalse(RolePermissions.canManageUsers(UserRoles.ADMIN))

        // ManagerMaintenance only for Excel export & KYT approve/reject
        assertTrue(RolePermissions.canExportMaintenanceExcel(UserRoles.MANAGER_MAINTENANCE))
        assertFalse(RolePermissions.canExportMaintenanceExcel(UserRoles.LEADER_MAINTENANCE))
        assertFalse(RolePermissions.canExportMaintenanceExcel(UserRoles.SUPER_ADMIN))

        // LeaderMaintenance can create/edit KYT and complete repair logs, cannot review KYT
        assertTrue(RolePermissions.canCreateOrEditKyt(UserRoles.LEADER_MAINTENANCE))
        assertTrue(RolePermissions.canCompleteRepair(UserRoles.LEADER_MAINTENANCE))
        assertFalse(RolePermissions.canReviewKyt(UserRoles.LEADER_MAINTENANCE))

        // LeaderProduction & ManagerProduction
        assertTrue(RolePermissions.canReportDamage(UserRoles.LEADER_PRODUCTION))
        assertFalse(RolePermissions.canReportDamage(UserRoles.MANAGER_PRODUCTION))
        assertTrue(RolePermissions.canManageRepairSchedules(UserRoles.MANAGER_PRODUCTION))

        // Notification deep-link resolution
        assertEquals(
            AppNavKey.CompletedRepairs,
            RolePermissions.resolveNotificationTarget("RepairCompleted", "DamageReport", UserRoles.LEADER_MAINTENANCE)
        )
        assertEquals(
            AppNavKey.RepairSchedules,
            RolePermissions.resolveNotificationTarget("DamageReportApproved", "DamageReport", UserRoles.MANAGER_PRODUCTION)
        )
        assertEquals(
            AppNavKey.PendingApprovals,
            RolePermissions.resolveNotificationTarget("RepairScheduleApproved", "RepairSchedule", UserRoles.LEADER_MAINTENANCE)
        )
        assertEquals(
            AppNavKey.KytReviews,
            RolePermissions.resolveNotificationTarget("KytReportApproved", "KytReport", UserRoles.MANAGER_MAINTENANCE)
        )
    }
}